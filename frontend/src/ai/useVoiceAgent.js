import { onBeforeUnmount, onMounted, ref } from 'vue'
import { createUiTools } from './uiTools'
import { VoiceAudio } from './audio'

/**
 * 语音操作助手的连接与调度：
 * - 点「开始对话」：连后端 /api/voice/ws（JWT 走 query）→ 后端连 Deepgram → 收到 ready 后开麦上传 16k PCM；
 * - 也可以在浮窗输入框直接打字（sendText）：文字通过 {type:'user_text'} 发给后端，由后端用 Deepgram 的
 *   InjectUserMessage 注入对话，Deepgram 会像听到这句话一样走完 识别→思考→调用函数→播报 全流程；
 * - 语音会话开着时打字：直接发在当前连接上（不打断会话，Deepgram 会先触发 user_speaking 停掉当前播报再处理）；
 * - 还没开始会话时打字：自动发起一个不开麦克风的纯文字会话（mode='text'），ready 后把文字发出去；
 * - 收到二进制帧就播放（24k 播报）；收到 ui_command 就在当前页面执行界面函数并回 ui_result。
 *
 * 生命周期要点：
 * - 每次 start/stop 都递增 sessionSeq，旧连接的消息、旧指令链、旧麦克风回调一律作废（防"停止后立刻重开"串台）；
 * - 所有 socket 回调先判断自己还是不是当前连接（socket !== ws 就忽略）；
 * - uiChain 串行执行 ui_command，且尾部 catch，任何一条指令抛错都不会让后续指令永久卡死。
 */
/** 判定"确实收到人声"的峰值阈值：正常说话远高于它，底噪低于它。 */
const SOUND_PEAK_THRESHOLD = 0.02
/** 开麦后多久没收到任何声音就提示一次（毫秒）。 */
const SILENCE_WARN_MS = 8000

export function useVoiceAgent(router) {
  const status = ref('idle')
  /** 'voice' 麦克风会话；'text' 没开麦克风的纯文字会话 */
  const mode = ref('voice')
  const lines = ref([])
  const error = ref('')
  /** 当前麦克风信息（设备名 / 原生采样率），用于"戴耳机没识别到"的排障展示。 */
  const micInfo = ref({ label: '', sampleRate: 0 })
  /** 这次会话是否已经收到过声音（用于静音告警与界面提示）。 */
  const micHeard = ref(false)

  const tools = createUiTools(router)
  let ws = null
  let audio = null
  let sessionSeq = 0
  /** 最后一次收到声音的时间戳与定时器（判断"完全没采到声音"）。 */
  let lastSoundAt = 0
  let levelWatchdog = 0
  let restartingCapture = false
  /** 是否已经提示过"没收到声音"，收到声音后要把它撤掉。 */
  let silenceWarned = false
  /** 本次会话是否开麦克风（「开始对话」= true；打字自动发起的会话 = false）。 */
  let withMic = true
  /** 连接还没就绪时先记下要发的文字，ready 后立刻发；连接失败/停止会清空。 */
  let pendingText = ''
  /** 界面指令串行执行，避免两帧同时点击。 */
  let uiChain = Promise.resolve()
  /** 最近一次已推送给后端的界面上下文（文本与结构摘要），用于去重。 */
  let lastContextText = ''
  let lastContextDigest = ''
  let lastContextPushAt = 0
  let contextTimer = 0
  let settleTimer = 0
  let observerTimer = 0
  let observer = null
  let removeRouteHook = null

  /**
   * 把当前界面上下文（路径/标题/弹窗/页面文字）同步给后端，后端用 Deepgram 的 UpdateThink
   * 替换 Think 提示词，模型下一轮回答就能"看到"当前页面与弹窗。
   * - force=true：文本有变化就推，忽略频率限制（ready / 路由切换 / 动作执行后的补推都用它，避免被限频吞掉）；
   * - digestOnly=true：只有路径/标题/弹窗变化才推（MutationObserver 触发时用，页面文字流式变化不触发）。
   */
  function pushContext({ force = false, digestOnly = false } = {}) {
    const socket = ws
    if (!socket || socket.readyState !== 1 || status.value === 'connecting') return
    let ctx
    try {
      ctx = tools.context()
    } catch {
      return
    }
    const digestChanged = ctx.digest !== lastContextDigest
    const textChanged = ctx.text !== lastContextText
    if (digestOnly && !digestChanged) return
    // 文本完全没变就绝不重发：一次 UpdateThink 后端要重建约 12KB 的提示词+函数清单，
    // Deepgram 回 ThinkUpdated 要 1 秒以上，还和麦克风音频共用同一条上行，重复发就是卡顿。
    if (!textChanged) return
    // 未强制且只是文字摘要变化（结构没变）：至少间隔 1 秒，避免频繁 UpdateThink
    if (!force && !digestChanged && Date.now() - lastContextPushAt < 1000) return
    lastContextText = ctx.text
    lastContextDigest = ctx.digest
    lastContextPushAt = Date.now()
    socket.send(JSON.stringify({ type: 'context', text: ctx.text }))
  }

  function scheduleContext(delay = 300, options = { digestOnly: true }) {
    clearTimeout(contextTimer)
    contextTimer = setTimeout(() => pushContext(options), delay)
  }

  /** 清除所有上下文推送定时器（停止/重连/卸载时调用，防止旧定时器把上下文推给新会话）。 */
  function clearContextTimers() {
    clearTimeout(contextTimer)
    clearTimeout(settleTimer)
    clearTimeout(observerTimer)
  }

  /** 记录当前麦克风名称与原生采样率（戴耳机排障时要确认是否切到了耳机麦克风）。 */
  function refreshMicInfo() {
    const info = audio?.captureInfo
    if (!info) return
    micInfo.value = { label: info.label || '', sampleRate: info.sampleRate || 0 }
  }

  /** 停止静音看门狗。 */
  function stopMicWatchdog() {
    clearTimeout(levelWatchdog)
    levelWatchdog = 0
  }

  /**
   * 静音看门狗：开麦后 SILENCE_WARN_MS 内一帧超过底噪的声音都没收到，就明确告诉用户"没采到声音"，
   * 而不是静默地一直等（戴耳机最常见的原因就是输入设备静音或切到了蓝牙 HFP 麦克风）。
   * 一旦 onLevel 收到真实声音会自动停掉，并撤掉提示。
   */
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

  /** 在当前连接上把文字发给后端，由后端注入 Deepgram 对话。 */
  function sendUserText(socket, text) {
    if (!socket || socket.readyState !== 1) return false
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
              // 记下实际用的麦克风和原生采样率（戴耳机排障的关键信息），并启动静音看门狗
              refreshMicInfo()
              startMicWatchdog()
            })
            .catch((e) => {
              if (socket !== ws) return
              error.value = '无法使用麦克风：' + (e?.message || '权限被拒绝')
              stop()
            })
        }
        // 顺序很重要：先把当前界面上下文推给模型，再发用户的话（否则第一轮回答用的是旧上下文）
        pushContext({ force: true })
        if (pendingText) {
          const text = pendingText
          pendingText = ''
          sendUserText(socket, text)
        }
        // 页面数据可能稍后才加载完：1.3 秒后强制补推一次（文本有变化才真正发送）
        scheduleContext(1300, { force: true })
        break
      case 'user_speaking':
        // 用户插话（或打了字）：立刻停播，转回聆听
        audio?.bargeIn()
        status.value = 'listening'
        break
      case 'transcript':
        if (msg.content) pushLine(msg.role === 'user' ? 'user' : 'assistant', msg.content)
        break
      case 'agent_thinking':
        status.value = 'thinking'
        break
      case 'agent_audio_done':
        // 这一句的音频已经全部到达：让播放器把不足起播阈值的尾巴也放完
        audio?.markStreamEnd()
        status.value = 'listening'
        break
      case 'ui_command':
        runUi(msg)
        break
      case 'error':
        error.value = msg.message || '语音服务出错'
        break
    }
  }

  function runUi(msg) {
    const seq = sessionSeq
    uiChain = uiChain.then(async () => {
      if (seq !== sessionSeq) return // 会话已重启/停止：丢弃旧指令
      status.value = 'acting'
      let content
      try {
        content = await tools.execute(msg.name, msg.arguments)
      } catch (e) {
        content = '界面操作执行失败：' + (e?.message || '未知错误')
      }
      if (seq !== sessionSeq) return
      pushLine('ui', content)
      // 顺序很重要：先把动作后的新界面上下文推给模型，再回执 ui_result，
      // 这样后端按 FIFO 入链时 UpdateThink 先于 FunctionCallResponse 到达 Deepgram，模型下一轮就用新上下文
      pushContext({ force: true })
      if (ws?.readyState === 1) ws.send(JSON.stringify({ type: 'ui_result', id: msg.id, content }))
      if (status.value === 'acting') status.value = 'listening'
      // 界面动作可能改变了页面/弹窗：等页面稳定后强制补推一次（异步加载的数据/表单值变化）
      scheduleContext(800, { force: true })
    }).catch(() => {
      // 理论上不会到这里（execute 内部已兜住），兜一层防止链永久变 rejected
    })
  }

  /**
   * 开始会话。
   * @param {{ mic?: boolean }} options mic=false 表示纯文字会话（不申请麦克风）
   */
  function start(options) {
    // 连接中/已连接不重复建连；已关闭的旧连接允许重连
    if (ws && (ws.readyState === 0 || ws.readyState === 1)) return
    const token = localStorage.getItem('token')
    if (!token) {
      error.value = '请先登录后再使用语音操作'
      return
    }
    error.value = ''
    lines.value = []
    status.value = 'connecting'
    clearContextTimers()
    lastContextText = ''
    lastContextDigest = ''
    lastContextPushAt = 0
    withMic = !options || options.mic !== false
    mode.value = withMic ? 'voice' : 'text'
    micHeard.value = false
    micInfo.value = { label: '', sampleRate: 0 }
    lastSoundAt = 0
    sessionSeq += 1
    const seq = sessionSeq

    audio = new VoiceAudio({
      onChunk: (pcm) => {
        if (withMic && ws?.readyState === 1) ws.send(pcm)
      },
      onLevel: (peak) => {
        // 只有超过底噪阈值才算"真的收到了声音"，用来判断耳机麦克风是否在出静音
        if (typeof peak !== 'number' || peak < SOUND_PEAK_THRESHOLD) return
        lastSoundAt = Date.now()
        micHeard.value = true
        stopMicWatchdog()
        // 之前提示过"没采到声音"，现在采到了：把提示撤掉，避免误导用户
        if (silenceWarned) {
          silenceWarned = false
          error.value = ''
        }
      },
      // 耳机插拔会切换系统默认输入设备：必须重开采集，否则还在读已经拔掉的那个设备（等于静音）
      onDeviceChange: () => {
        if (!withMic || restartingCapture) return
        restartingCapture = true
        audio
          ?.restartCapture()
          .then(() => {
            refreshMicInfo()
            startMicWatchdog()
          })
          .catch(() => {
            // 重开失败不清空旧提示，由 watchdog 继续提示用户手动换设备
          })
          .finally(() => {
            restartingCapture = false
          })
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
      try {
        msg = JSON.parse(event.data)
      } catch {
        return
      }
      handle(socket, msg)
    }
    socket.onerror = () => {
      if (socket !== ws || seq !== sessionSeq) return
      pendingText = ''
      error.value = '语音连接失败，请确认后端已启动并配置了 Deepgram Key'
      status.value = 'error'
      try {
        socket.close()
      } catch {
        // 已断开
      }
    }
    socket.onclose = () => {
      if (socket !== ws) return
      ws = null
      pendingText = ''
      clearContextTimers()
      stopMicWatchdog()
      // 出错态保留，让用户看到错误提示；正常关闭回到未开始
      if (status.value !== 'error') status.value = 'idle'
    }
  }

  /**
   * 打字发送：会话已连接就直接注入当前对话；连接中则等 ready 后发；
   * 还没开始会话则自动开一个不开麦克风的文字会话再发。
   * @returns {boolean} 文字非空并已发送/排队时为 true
   */
  function sendText(raw) {
    const text = String(raw ?? '').trim()
    if (!text) return false
    error.value = ''
    const socket = ws
    if (socket && socket.readyState === 1 && status.value !== 'connecting') {
      return sendUserText(socket, text)
    }
    pendingText = text
    if (socket && socket.readyState === 0) return true
    start({ mic: false })
    return true
  }

  function stop() {
    sessionSeq += 1
    const socket = ws
    ws = null
    pendingText = ''
    clearContextTimers()
    stopMicWatchdog()
    try {
      socket?.close()
    } catch {
      // 已断开
    }
    audio?.stop()
    audio = null
    status.value = 'idle'
  }

  // 调试/自动化测试入口（仅开发模式）：不经过语音也能直接执行界面函数
  onMounted(() => {
    if (import.meta.env.DEV) window.__uiAgent = tools
    // 用户手动切换页面/弹窗时也要更新模型看到的上下文：
    // 路由变化 → 250ms 后按结构变化推送，1.3s 后再强制补一次（等接口数据渲染完）
    if (typeof router?.afterEach === 'function') {
      removeRouteHook = router.afterEach(() => {
        if (!ws || ws.readyState !== 1) return
        scheduleContext(250, { digestOnly: true })
        clearTimeout(settleTimer)
        settleTimer = setTimeout(() => pushContext({ force: true }), 1300)
      })
    }
    // 弹窗打开/关闭、页面局部重渲染：独立防抖定时器（不挤掉路由/就绪的推送），只按"结构摘要"变化推送
    if (typeof MutationObserver !== 'undefined' && document.body) {
      observer = new MutationObserver(() => {
        if (!ws || ws.readyState !== 1) return
        clearTimeout(observerTimer)
        observerTimer = setTimeout(() => pushContext({ digestOnly: true }), 500)
      })
      observer.observe(document.body, { childList: true, subtree: true })
    }
  })
  onBeforeUnmount(() => {
    stop()
    clearContextTimers()
    if (observer) observer.disconnect()
    if (removeRouteHook) removeRouteHook()
    observer = null
    removeRouteHook = null
    if (window.__uiAgent === tools) delete window.__uiAgent
  })

  return { status, mode, lines, error, micInfo, micHeard, start, stop, sendText }
}
