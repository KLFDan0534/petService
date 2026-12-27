import { onBeforeUnmount, onMounted, ref } from 'vue'
import { createUiTools } from './uiTools'
import { isAbortSpeech, isConfirmSpeech, isRejectSpeech } from './policy'
import { redactDigits } from './dom'
import { createVoiceTrace } from './voiceTrace'
import { VoiceAudio } from './audio'

/**
 * 语音操作助手的连接与调度（通用，不认识任何业务）。
 *
 * - 点「开始对话」：连后端 /api/voice/ws（JWT 走 query）→ 后端连 Deepgram → 收到 ready 后开麦上传 16k PCM；
 * - 也可以在浮窗输入框打字：{type:'user_text'} 经 Deepgram InjectUserMessage 注入同一条对话；
 * - 收到二进制帧就播放（24k 播报）；收到 ui_command 就在当前页面执行通用界面原语并回 ui_result；
 * - 语义快照 + 用户手动操作事件持续同步给模型，模型基于快照自行规划连贯操作。
 *
 * 生命周期要点：
 * - 每次 start/stop 都递增 sessionSeq，旧连接的消息、旧指令链、旧麦克风回调一律作废；
 * - turn 记录话轮，taskEpoch 记录任务代数：只有明确打断或上游取消才推进 taskEpoch 作废在跑任务；
 * - uiChain 串行执行界面指令且尾部 catch，任何一条抛错都不会让后续指令永久卡死。
 */
const SOUND_PEAK_THRESHOLD = 0.02
const SILENCE_WARN_MS = 8000

export function useVoiceAgent(router) {
  const status = ref('idle')
  /** 'voice' 麦克风会话；'text' 没开麦克风的纯文字会话 */
  const mode = ref('voice')
  const lines = ref([])
  const error = ref('')
  const micInfo = ref({ label: '', sampleRate: 0 })
  const micHeard = ref(false)
  const latency = ref(null)

  const tools = createUiTools(router)
  let ws = null
  const trace = createVoiceTrace(() => ws)
  let notice = null
  let audio = null
  let sessionSeq = 0
  let lastSoundAt = 0
  let levelWatchdog = 0
  let restartingCapture = false
  let silenceWarned = false
  let withMic = true
  let pendingText = []
  let uiChain = Promise.resolve()
  let turn = 0
  /** 任务代数：与话轮 turn 正交，只有明确打断才推进，作废在跑任务。 */
  let taskEpoch = 0
  let guard = {}
  /** 用户真实操作事件队列，作为 <ui_event> 注入模型上下文。 */
  let userEvents = []
  let lastContextText = ''
  let contextTimer = 0
  let settleTimer = 0
  let observerTimer = 0
  let observer = null
  let removeRouteHook = null

  /** 把语义快照与用户动作事件推给后端（去重）。 */
  function pushContext() {
    const socket = ws
    if (!socket || socket.readyState !== 1 || status.value === 'connecting') return
    let text
    try {
      text = tools.snapshot.context(userEvents)
    } catch {
      return
    }
    userEvents = []
    if (text === lastContextText) return
    lastContextText = text
    socket.send(JSON.stringify({ type: 'context', text }))
  }

  function scheduleContext(delay) {
    clearTimeout(contextTimer)
    contextTimer = setTimeout(pushContext, delay)
  }

  /** 记录用户真实操作（isTrusted），不含用户输入内容。 */
  function observeUserAction(event) {
    if (ws?.readyState !== 1 || !event?.isTrusted) return
    const target = event.target
    if (!target || target.closest?.('[data-ai-ignore]')) return
    const label = redactDigits((target.getAttribute?.('aria-label') || target.getAttribute?.('placeholder') || target.tagName || '').slice(0, 40))
    userEvents.push({ name: event.type, payload: label })
    if (userEvents.length > 8) userEvents.shift()
  }

  function observeChange(event) {
    if (ws?.readyState !== 1 || observerTimer || event?.target?.closest?.('[data-ai-ignore]')) return
    observerTimer = setTimeout(() => {
      observerTimer = 0
      pushContext()
    }, 120)
  }

  function clearContextTimers() {
    clearTimeout(contextTimer)
    clearTimeout(settleTimer)
    clearTimeout(observerTimer)
    observerTimer = 0
  }

  function refreshMicInfo() {
    const info = audio?.captureInfo
    if (!info) return
    micInfo.value = { label: info.label || '', sampleRate: info.sampleRate || 0 }
  }

  function stopMicWatchdog() {
    clearTimeout(levelWatchdog)
    levelWatchdog = 0
  }

  function startMicWatchdog() {
    stopMicWatchdog()
    silenceWarned = false
    levelWatchdog = setTimeout(() => {
      if (!withMic || lastSoundAt) return
      silenceWarned = true
      const label = micInfo.value.label
      error.value = label
        ? `没有从「${label}」采到声音：请确认耳机麦克风没有被静音，或在系统声音设置里把输入设备切换为可用的麦克风。`
        : '没有从麦克风采到声音：请检查系统输入设备与麦克风权限。'
    }, SILENCE_WARN_MS)
  }

  function pushLine(role, text) {
    lines.value.push({ role, text })
    if (lines.value.length > 40) lines.value.shift()
  }

  function stopNotice() {
    if (notice) window.speechSynthesis?.cancel()
    notice = null
  }

  function speakNotice(text) {
    if (!withMic || !window.speechSynthesis || !window.SpeechSynthesisUtterance) return
    try {
      const item = new SpeechSynthesisUtterance(text)
      item.lang = 'zh-CN'
      item.onend = item.onerror = () => { if (notice === item) notice = null }
      notice = item
      window.speechSynthesis.speak(item)
    } catch { notice = null }
  }

  function beginTurn(speaking = false) {
    stopNotice()
    turn += 1
    guard = { speaking, soundAt: guard.soundAt }
    trace.record(turn, 'turn')
    latency.value = null
  }

  /** 用户新转写到达：判定通用打断词、通用确认闸门，其余交给模型规划。 */
  function onUserTranscript(text) {
    beginTurn(true)
    guard.speaking = false
    guard.transcribedAt = performance.now()
    trace.record(turn, 'transcript', '', guard.soundAt == null ? 0 : guard.transcribedAt - guard.soundAt)
    pushLine('user', text)
    const trimmed = text.trim()
    if (isAbortSpeech(trimmed)) {
      taskEpoch += 1
      tools.clearPending()
      trace.record(turn, 'interrupted')
      return
    }
    if (tools.hasPending()) {
      runUi({ name: 'ui_confirm', arguments: { speech: trimmed } }, { confirm: true })
    }
  }

  /** 在当前连接上把文字发给后端，由后端注入 Deepgram 对话。 */
  function sendUserText(socket, text) {
    if (!socket || socket.readyState !== 1) return false
    beginTurn()
    socket.send(JSON.stringify({ type: 'user_text', text }))
    return true
  }

  function handle(socket, msg) {
    if (socket !== ws) return
    switch (msg.type) {
      case 'ready':
        status.value = 'listening'
        if (withMic) {
          audio
            ?.startCapture()
            .then(() => {
              if (socket !== ws) return
              refreshMicInfo()
              startMicWatchdog()
            })
            .catch((e) => {
              if (socket !== ws) return
              error.value = '无法使用麦克风：' + (e?.message || '权限被拒绝')
              stop()
            })
        }
        pushContext()
        for (const text of pendingText.splice(0)) sendUserText(socket, text)
        scheduleContext(1300)
        break
      case 'user_speaking':
        // 用户开口只停播；不作废在跑任务，让它把真实结果回给模型。
        audio?.bargeIn()
        guard.speaking = true
        status.value = 'listening'
        break
      case 'transcript':
        if (msg.role === 'user' && msg.content) onUserTranscript(msg.content)
        else if (msg.content) pushLine('assistant', msg.content)
        break
      case 'agent_thinking':
        trace.record(turn, 'interpreting')
        if (status.value !== 'acting') status.value = 'thinking'
        break
      case 'agent_audio_done':
        if (guard.transcribedAt != null && !guard.started && !guard.noAction) {
          guard.noAction = true
          trace.record(turn, 'no_action', '', performance.now() - guard.transcribedAt)
        }
        audio?.markStreamEnd()
        if (status.value !== 'acting') status.value = 'listening'
        break
      case 'ui_command':
        runUi(msg)
        break
      case 'ui_cancel':
        trace.record(turn, 'interrupted')
        if (msg.id) (guard.cancelledIds ??= new Set()).add(msg.id)
        else guard.cancelAll = true
        break
      case 'error':
        trace.record(turn, 'error')
        error.value = msg.message || '语音服务出错'
        break
    }
  }

  function runUi(msg, local = null) {
    const seq = sessionSeq
    const commandEpoch = taskEpoch
    const commandGuard = guard
    const queuedAt = performance.now()
    const expires = queuedAt + 9000
    const interrupted = commandGuard.speaking && !['ui_snapshot', 'ui_find', 'ui_navigate_pages'].includes(msg.name)
    const active = () => !interrupted && !commandGuard.cancelledIds?.has(msg.id) && !commandGuard.cancelAll
      && seq === sessionSeq && commandEpoch === taskEpoch && ws?.readyState === 1 && performance.now() < expires
    uiChain = uiChain.then(async () => {
      if (seq !== sessionSeq) return
      status.value = 'acting'
      let content
      const startedAt = performance.now()
      commandGuard.started = true
      const record = (event, count = 0) => {
        if (seq === sessionSeq) trace.record(turn, event, msg.name, performance.now() - startedAt, count)
      }
      commandGuard.trace = record
      trace.record(turn, local ? 'local_start' : 'model_start', msg.name, startedAt - queuedAt)
      const measure = active() && !latency.value && !['ui_snapshot', 'ui_find', 'ui_navigate_pages'].includes(msg.name)
      if (measure) {
        const sound = commandGuard.soundAt
        latency.value = {
          start: sound == null ? null : Math.round(startedAt - sound),
          transcript: commandGuard.transcribedAt == null ? null : Math.round(startedAt - commandGuard.transcribedAt),
          queue: Math.round(startedAt - queuedAt), duration: null,
        }
      }
      try {
        content = active()
          ? await tools.execute(msg.name, msg.arguments, active, commandGuard)
          : '已取消过期指令，未执行。'
      } catch (e) {
        if (msg.name === 'ui_type') commandGuard.failedWrite = true
        content = '界面操作执行失败：' + (e?.message || '未知错误')
      }
      if (seq !== sessionSeq) return
      if (!active()) record('interrupted')
      else if (/^(不能|没有|无法|操作已取消|控件被遮挡|控件状态已变化|涉及资金|已暂停)/.test(content)) record('blocked')
      else if (/失败|执行出错/.test(content)) record('error')
      else record('returned')
      if (measure && guard === commandGuard && latency.value) latency.value.duration = Math.round(performance.now() - startedAt)
      commandGuard.feedback = content.split('\n')[0].slice(0, 150)
      if (local?.confirm && (isConfirmSpeech(msg.arguments?.speech) || isRejectSpeech(msg.arguments?.speech))) {
        pushLine('ui', content.split('\n')[0])
        if (active()) speakNotice(content.split('\n')[0])
      }
      if (!local && ws?.readyState === 1) ws.send(JSON.stringify({ type: 'ui_result', id: msg.id, content }))
      pushContext()
      if (status.value === 'acting') status.value = 'listening'
      scheduleContext(800)
    }).catch(() => {
      // 兜一层防止链永久变 rejected
    })
  }

  /** 开始会话。mic=false 表示纯文字会话（不申请麦克风）。 */
  function start(options) {
    if (ws && (ws.readyState === 0 || ws.readyState === 1)) return
    const token = localStorage.getItem('token')
    if (!token) {
      pendingText = []
      error.value = '请先登录后再使用语音操作'
      return
    }
    error.value = ''
    lines.value = []
    status.value = 'connecting'
    clearContextTimers()
    lastContextText = ''
    userEvents = []
    uiChain = Promise.resolve()
    guard = {}
    tools.clearPending()
    latency.value = null
    withMic = !options || options.mic !== false
    mode.value = withMic ? 'voice' : 'text'
    micHeard.value = false
    micInfo.value = { label: '', sampleRate: 0 }
    lastSoundAt = 0
    sessionSeq += 1
    taskEpoch += 1
    const seq = sessionSeq

    audio = new VoiceAudio({
      onChunk: (pcm) => {
        if (withMic && ws?.readyState === 1) ws.send(pcm)
      },
      onLevel: (peak) => {
        if (typeof peak !== 'number' || peak < SOUND_PEAK_THRESHOLD) return
        lastSoundAt = Date.now()
        if (guard.speaking) guard.soundAt = performance.now()
        micHeard.value = true
        stopMicWatchdog()
        if (silenceWarned) {
          silenceWarned = false
          error.value = ''
        }
      },
      onDeviceChange: () => {
        if (!withMic || restartingCapture) return
        restartingCapture = true
        audio
          ?.restartCapture()
          .then(() => {
            refreshMicInfo()
            startMicWatchdog()
          })
          .catch(() => {})
          .finally(() => { restartingCapture = false })
      },
    })
    audio.initPlayback()

    const scheme = location.protocol === 'https:' ? 'wss' : 'ws'
    const socket = new WebSocket(`${scheme}://${location.host}/api/voice/ws?token=${encodeURIComponent(token)}`)
    ws = socket
    socket.binaryType = 'arraybuffer'
    socket.onmessage = (event) => {
      if (socket !== ws || seq !== sessionSeq) return
      if (event.data instanceof ArrayBuffer) {
        audio?.play(event.data)
        return
      }
      let msg
      try { msg = JSON.parse(event.data) } catch { return }
      handle(socket, msg)
    }
    socket.onerror = () => {
      if (socket !== ws || seq !== sessionSeq) return
      pendingText = []
      error.value = '语音连接失败，请确认后端已启动并配置了 Deepgram Key'
      status.value = 'error'
      try { socket.close() } catch { /* 已断开 */ }
    }
    socket.onclose = () => {
      if (socket !== ws) return
      stopNotice()
      sessionSeq += 1
      taskEpoch += 1
      audio?.stop()
      audio = null
      ws = null
      pendingText = []
      tools.clearPending()
      clearContextTimers()
      stopMicWatchdog()
      if (status.value !== 'error') status.value = 'idle'
    }
  }

  /** 打字发送：会话已连接就直接注入；否则排队并在 ready 后发。 */
  function sendText(raw) {
    const text = String(raw ?? '').trim()
    if (!text) return false
    error.value = ''
    const socket = ws
    if (socket && socket.readyState === 1 && status.value !== 'connecting') {
      return sendUserText(socket, text)
    }
    pendingText.push(text)
    if (socket && socket.readyState === 0) return true
    start({ mic: false })
    return true
  }

  function stop() {
    stopNotice()
    sessionSeq += 1
    taskEpoch += 1
    const socket = ws
    ws = null
    pendingText = []
    tools.clearPending()
    clearContextTimers()
    stopMicWatchdog()
    try { socket?.close() } catch { /* 已断开 */ }
    audio?.stop()
    audio = null
    status.value = 'idle'
  }

  onMounted(() => {
    if (import.meta.env.DEV) window.__uiAgent = tools
    if (typeof router?.afterEach === 'function') {
      removeRouteHook = router.afterEach(() => {
        if (!ws || ws.readyState !== 1) return
        scheduleContext(250)
        clearTimeout(settleTimer)
        settleTimer = setTimeout(pushContext, 1300)
      })
    }
    document.addEventListener('click', observeUserAction, true)
    document.addEventListener('change', observeUserAction, true)
    document.addEventListener('input', observeUserAction, true)
    document.addEventListener('change', observeChange, true)
    document.addEventListener('input', observeChange, true)
    if (typeof MutationObserver !== 'undefined' && document.body) {
      observer = new MutationObserver(records => {
        if (records.some(record => !(record.target.parentElement?.closest('[data-ai-ignore]') || record.target.closest?.('[data-ai-ignore]')))) observeChange()
      })
      observer.observe(document.body, {
        childList: true, subtree: true, characterData: true,
        attributeFilter: ['disabled', 'readonly', 'required', 'aria-disabled', 'aria-busy', 'aria-hidden', 'hidden', 'value', 'href'],
      })
    }
  })
  onBeforeUnmount(() => {
    stop()
    document.removeEventListener('click', observeUserAction, true)
    document.removeEventListener('change', observeUserAction, true)
    document.removeEventListener('input', observeUserAction, true)
    document.removeEventListener('change', observeChange, true)
    document.removeEventListener('input', observeChange, true)
    clearContextTimers()
    if (observer) observer.disconnect()
    if (removeRouteHook) removeRouteHook()
    observer = null
    removeRouteHook = null
    if (window.__uiAgent === tools) delete window.__uiAgent
  })

  return { status, mode, lines, error, micInfo, micHeard, latency, start, stop, sendText, downloadTrace: trace.download, clearTrace: trace.clear }
}
