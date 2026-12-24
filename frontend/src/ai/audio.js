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
    if (!this.playCtx) this.playCtx = new AudioContext({ sampleRate: 24000 })
    if (this.playCtx.state === 'suspended') this.playCtx.resume().catch(() => {})
  }

  /** 播报音频：arrayBuffer 为 24k linear16 PCM。 */
  play(arrayBuffer) {
    if (!this.playCtx || !arrayBuffer || !arrayBuffer.byteLength) return
    const pcm = new Int16Array(arrayBuffer)
    const samples = new Float32Array(pcm.length)
    for (let i = 0; i < pcm.length; i++) samples[i] = pcm[i] / 0x8000
    this.queue.push(samples)
    if (!this.playing) this.drain()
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
      this.currentSource = null
      this.drain()
    }
    source.start()
  }

  /** 用户插话：立刻清空播放队列并停掉当前音频（全双工打断）。 */
  bargeIn() {
    this.queue = []
    if (this.currentSource) {
      try {
        this.currentSource.stop()
      } catch {
        // 已经播完
      }
      this.currentSource = null
    }
    this.playing = false
  }

  async startCapture() {
    this.micStream = await navigator.mediaDevices.getUserMedia({
      audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true, autoGainControl: true },
    })
    this.micCtx = new AudioContext({ sampleRate: 16000 })
    const url = URL.createObjectURL(new Blob([WORKLET_CODE], { type: 'application/javascript' }))
    try {
      await this.micCtx.audioWorklet.addModule(url)
    } finally {
      URL.revokeObjectURL(url)
    }
    const source = this.micCtx.createMediaStreamSource(this.micStream)
    this.workletNode = new AudioWorkletNode(this.micCtx, 'pcm-capture')
    this.workletNode.port.onmessage = (event) => this.onChunk?.(event.data)
    // 接到一个静音节点再进 destination，保证 Worklet 被浏览器调度
    const silent = this.micCtx.createGain()
    silent.gain.value = 0
    source.connect(this.workletNode)
    this.workletNode.connect(silent)
    silent.connect(this.micCtx.destination)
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
