import { onBeforeUnmount, onMounted, ref } from 'vue'
import { createUiTools } from './uiTools'
import { VoiceAudio } from './audio'

/**
 * 语音操作助手的连接与调度：
 * 点开始 → 连后端 /api/voice/ws（JWT 走 query）→ 后端连 Deepgram → 收到 ready 后开麦上传 16k PCM；
 * 收到二进制帧就播放（24k 播报）；收到 ui_command 就在当前页面执行界面函数并回 ui_result。
 *
 * 生命周期要点：
 * - 每次 start/stop 都递增 sessionSeq，旧连接的消息、旧指令链、旧麦克风回调一律作废（防"停止后立刻重开"串台）；
 * - 所有 socket 回调先判断自己还是不是当前连接（socket !== ws 就忽略）；
 * - uiChain 串行执行 ui_command，且尾部 catch，任何一条指令抛错都不会让后续指令永久卡死。
 */
export function useVoiceAgent(router) {
  const status = ref('idle')
  const lines = ref([])
  const error = ref('')

  const tools = createUiTools(router)
  let ws = null
  let audio = null
  let sessionSeq = 0
  /** 界面指令串行执行，避免两帧同时点击。 */
  let uiChain = Promise.resolve()

  function pushLine(role, text) {
    lines.value.push({ role, text })
    if (lines.value.length > 40) lines.value.shift()
  }

  function handle(socket, msg) {
    if (socket !== ws) return
    switch (msg.type) {
      case 'ready':
        status.value = 'listening'
        audio?.startCapture().catch((e) => {
          if (socket !== ws) return
          error.value = '无法使用麦克风：' + (e?.message || '权限被拒绝')
          stop()
        })
        break
      case 'user_speaking':
        // 用户插话：立刻停播，转回聆听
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
      if (ws?.readyState === 1) ws.send(JSON.stringify({ type: 'ui_result', id: msg.id, content }))
      if (status.value === 'acting') status.value = 'listening'
    }).catch(() => {
      // 理论上不会到这里（execute 内部已兜住），兜一层防止链永久变 rejected
    })
  }

  function start() {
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
    sessionSeq += 1
    const seq = sessionSeq

    audio = new VoiceAudio({
      onChunk: (pcm) => {
        if (ws?.readyState === 1) ws.send(pcm)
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
      // 出错态保留，让用户看到错误提示；正常关闭回到未开始
      if (status.value !== 'error') status.value = 'idle'
    }
  }

  function stop() {
    sessionSeq += 1
    const socket = ws
    ws = null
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
  })
  onBeforeUnmount(() => {
    stop()
    if (window.__uiAgent === tools) delete window.__uiAgent
  })

  return { status, lines, error, start, stop }
}
