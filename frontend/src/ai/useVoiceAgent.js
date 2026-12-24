import { onBeforeUnmount, onMounted, ref } from 'vue'
import { createUiTools } from './uiTools'
import { VoiceAudio } from './audio'

/**
 * 语音操作助手的连接与调度：
 * 点开始 → 连后端 /api/voice/ws（JWT 走 query）→ 后端连 Deepgram → 收到 ready 后开麦上传 16k PCM；
 * 收到二进制帧就播放（24k 播报）；收到 ui_command 就在当前页面执行界面函数并回 ui_result。
 */
export function useVoiceAgent(router) {
  const status = ref('idle')
  const lines = ref([])
  const error = ref('')

  const tools = createUiTools(router)
  let ws = null
  let audio = null
  /** 界面指令串行执行，避免两帧同时点击。 */
  let uiChain = Promise.resolve()

  function pushLine(role, text) {
    lines.value.push({ role, text })
    if (lines.value.length > 40) lines.value.shift()
  }

  function handle(msg) {
    switch (msg.type) {
      case 'ready':
        status.value = 'listening'
        audio?.startCapture().catch((e) => {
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
    uiChain = uiChain.then(async () => {
      status.value = 'acting'
      let content
      try {
        content = await tools.execute(msg.name, msg.arguments)
      } catch (e) {
        content = '界面操作执行失败：' + (e?.message || '未知错误')
      }
      pushLine('ui', content)
      if (ws?.readyState === 1) ws.send(JSON.stringify({ type: 'ui_result', id: msg.id, content }))
      status.value = 'listening'
    })
  }

  function start() {
    if (ws) return
    const token = localStorage.getItem('token')
    if (!token) {
      error.value = '请先登录后再使用语音操作'
      return
    }
    error.value = ''
    lines.value = []
    status.value = 'connecting'

    audio = new VoiceAudio({
      onChunk: (pcm) => {
        if (ws?.readyState === 1) ws.send(pcm)
      },
    })
    audio.initPlayback()

    const scheme = location.protocol === 'https:' ? 'wss' : 'ws'
    ws = new WebSocket(`${scheme}://${location.host}/api/voice/ws?token=${encodeURIComponent(token)}`)
    ws.binaryType = 'arraybuffer'
    ws.onmessage = (event) => {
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
      handle(msg)
    }
    ws.onerror = () => {
      error.value = '语音连接失败，请确认后端已启动并配置了 Deepgram Key'
    }
    ws.onclose = () => {
      ws = null
      if (status.value !== 'idle') status.value = 'idle'
    }
  }

  function stop() {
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

  // 调试/自动化测试入口：不经过语音也能直接执行界面函数
  onMounted(() => {
    window.__uiAgent = tools
  })
  onBeforeUnmount(() => {
    stop()
    if (window.__uiAgent === tools) delete window.__uiAgent
  })

  return { status, lines, error, start, stop }
}
