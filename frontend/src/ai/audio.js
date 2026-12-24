/**
 * 语音操作助手的音频层：麦克风采集 16k PCM 上传、24k PCM 队列播放、打断清空。
 * 采集与播放都用 Web Audio API；Worklet 内联成 Blob，避免额外静态文件。
 * 协议：浏览器 ↔ 后端 WebSocket 的二进制帧就是 linear16 小端 PCM（上行 16k、下行 24k）。
 */

const WORKLET_CODE = `
class PCMCapture extends AudioWorkletProcessor {
  process(inputs) {
    const channel = inputs[0] && inputs[0][0];
    if (!channel) return true;
    const out = new Int16Array(channel.length);
    for (let i = 0; i < channel.length; i++) {
      const s = Math.max(-1, Math.min(1, channel[i]));
      out[i] = s < 0 ? s * 0x8000 : s * 0x7fff;
    }
    this.port.postMessage(out.buffer, [out.buffer]);
    return true;
  }
}
registerProcessor('pcm-capture', PCMCapture);
`

export class VoiceAudio {
  constructor({ onChunk }) {
    this.onChunk = onChunk
    this.micCtx = null
    this.micStream = null
    this.workletNode = null
    this.playCtx = null
    this.queue = []
    this.playing = false
    this.currentSource = null
  }

  /** 必须在用户点击的手势里调用，否则浏览器会拦截自动播放。 */
  initPlayback() {
    if (!this.playCtx) {
      try {
        this.playCtx = new AudioContext({ sampleRate: 24000 })
      } catch {
        // 个别设备不支持指定 24000 采样率：退回默认采样率（buffer 仍按 24000 创建，浏览器会自动重采样）
        try {
          this.playCtx = new AudioContext()
        } catch {
          this.playCtx = null
        }
      }
    }
    if (this.playCtx && this.playCtx.state === 'suspended') this.playCtx.resume().catch(() => {})
  }

  /** 播报音频：arrayBuffer 为 24k linear16 PCM。 */
  play(arrayBuffer) {
    if (!this.playCtx || !arrayBuffer) return
    try {
      // 一帧必须是偶数个字节（Int16）；异常帧直接丢弃，不能让它打断后续播报
      if (arrayBuffer.byteLength < 2 || arrayBuffer.byteLength % 2 !== 0) return
      const pcm = new Int16Array(arrayBuffer)
      const samples = new Float32Array(pcm.length)
      for (let i = 0; i < pcm.length; i++) samples[i] = pcm[i] / 0x8000
      this.queue.push(samples)
      if (!this.playing) this.drain()
    } catch {
      // 丢弃这一帧
    }
  }

  drain() {
    if (!this.queue.length || !this.playCtx) {
      this.playing = false
      return
    }
    this.playing = true
    const samples = this.queue.shift()
    const buffer = this.playCtx.createBuffer(1, samples.length, 24000)
    buffer.copyToChannel(samples, 0)
    const source = this.playCtx.createBufferSource()
    source.buffer = buffer
    source.connect(this.playCtx.destination)
    this.currentSource = source
    source.onended = () => {
      // bargeIn 停掉的旧音源会晚一步触发 onended：只处理"仍是当前音源"的情况，避免把新开播的音频误判为播完
      if (this.currentSource !== source) return
      this.currentSource = null
      this.drain()
    }
    source.start()
  }

  /** 用户插话：立刻清空播放队列并停掉当前音频（全双工打断）。 */
  bargeIn() {
    this.queue = []
    const current = this.currentSource
    this.currentSource = null
    this.playing = false
    if (current) {
      try {
        current.stop()
      } catch {
        // 已经播完
      }
    }
  }

  async startCapture() {
    if (this.micCtx) return // 已经在采集：重复调用直接忽略，避免开两路麦克风
    const stream = await navigator.mediaDevices.getUserMedia({
      audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true, autoGainControl: true },
    })
    let ctx = null
    try {
      ctx = new AudioContext({ sampleRate: 16000 })
      const url = URL.createObjectURL(new Blob([WORKLET_CODE], { type: 'application/javascript' }))
      try {
        await ctx.audioWorklet.addModule(url)
      } finally {
        URL.revokeObjectURL(url)
      }
      const source = ctx.createMediaStreamSource(stream)
      const node = new AudioWorkletNode(ctx, 'pcm-capture')
      node.port.onmessage = (event) => this.onChunk?.(event.data)
      // 接到一个静音节点再进 destination，保证 Worklet 被浏览器调度
      const silent = ctx.createGain()
      silent.gain.value = 0
      source.connect(node)
      node.connect(silent)
      silent.connect(ctx.destination)
      this.micStream = stream
      this.micCtx = ctx
      this.workletNode = node
    } catch (e) {
      // 采集中途失败：释放麦克风与上下文，否则浏览器会一直显示"正在使用麦克风"
      stream.getTracks().forEach((track) => track.stop())
      try {
        ctx?.close()
      } catch {
        // 已关闭
      }
      throw e
    }
  }

  stop() {
    this.bargeIn()
    try {
      this.workletNode?.disconnect()
      this.micStream?.getTracks().forEach((track) => track.stop())
      this.micCtx?.close()
      this.playCtx?.close()
    } catch {
      // 已经关闭
    }
    this.micCtx = null
    this.micStream = null
    this.workletNode = null
    this.playCtx = null
  }
}
