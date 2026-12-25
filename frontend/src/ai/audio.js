/**
 * 语音操作助手的音频层：麦克风采集 16k PCM 上传、24k PCM 队列播放、打断清空。
 * 采集与播放都用 Web Audio API；Worklet 内联成 Blob，避免额外静态文件。
 * 协议：浏览器 ↔ 后端 WebSocket 的二进制帧就是 linear16 小端 PCM（上行 16k、下行 24k）。
 *
 * 采集策略（决定"戴耳机后还能不能听到你说话"）：
 * - 不能把 AudioContext 强制指定 16000。耳机（尤其蓝牙 HFP）的原生采样率通常不是 16k，
 *   浏览器要为 MediaStreamSource 实时重采样，部分驱动/蓝牙模式下会直接输出静音，
 *   表现就是"戴上耳机后怎么说话都识别不到"。
 * - 正确做法：AudioContext 用设备原生采样率，在 Worklet 里用线性插值重采样到 16k，
 *   再按 40ms（640 样本）一帧上传 —— 设备无关，耳机/外置声卡表现一致。
 * - 同时上报每帧峰值电平，供上层判断"是不是根本没收到声音"。
 *
 * 播放策略（决定语音听起来顺不顺）：
 * - Deepgram 的播报音频是一小段一小段（约 70~90ms）陆续到达的，段与段之间可能有几十到一百多毫秒的间隙。
 * - 不能"播完一段再等下一段"：那样每段结尾都会留一个调度缝隙，几十段拼起来就是"一卡一卡"。
 * - 正确做法是维护一条播放时间线 nextPlayAt：每段一到达就按时间线提前排好（source.start(startAt)），段与段首尾相接；
 *   新的一句先攒够 START_BUFFER 再开播，吸收网络抖动；中途断粮则等攒够 RESUME_BUFFER 再续播。
 */

/** 上行一帧的采样点数：40ms @ 16k。 */
const CAPTURE_SAMPLES = 640
/** 上行目标采样率（Deepgram 要求 16k）。 */
const CAPTURE_RATE = 16000
const OUTPUT_RATE = 24000
/** 新的一句开播前至少攒够的音频秒数：吸收网络抖动，又不至于让人等太久。 */
const START_BUFFER_SECONDS = 0.25
/** 播到一半断粮后，续播前至少攒够的音频秒数。 */
const RESUME_BUFFER_SECONDS = 0.18
/** 每段排在当前时间之后的一点点余量，避免把 startAt 排到已经过去的时间。 */
const SCHEDULE_LEAD_SECONDS = 0.03

/**
 * Worklet：以设备原生采样率收音频，线性插值重采样到 16k，攒满 40ms 一帧发回主线程，
 * 同时带这一帧的峰值电平（0~1），让上层能判断"有没有收到声音"。
 */
const WORKLET_CODE = `
class PCMCapture extends AudioWorkletProcessor {
  constructor(options) {
    super();
    const opts = (options && options.processorOptions) || {};
    this.ratio = (opts.inputRate || sampleRate) / ${CAPTURE_RATE};
    this.pos = 0;
    this.prev = 0;
    this.chunk = new Int16Array(${CAPTURE_SAMPLES});
    this.filled = 0;
    this.peak = 0;
  }
  emit(sample) {
    const s = Math.max(-1, Math.min(1, sample));
    this.chunk[this.filled++] = s < 0 ? s * 0x8000 : s * 0x7fff;
    const abs = s < 0 ? -s : s;
    if (abs > this.peak) this.peak = abs;
    if (this.filled === this.chunk.length) {
      this.port.postMessage({ pcm: this.chunk.buffer, peak: this.peak }, [this.chunk.buffer]);
      this.chunk = new Int16Array(${CAPTURE_SAMPLES});
      this.filled = 0;
      this.peak = 0;
    }
  }
  process(inputs) {
    const channel = inputs[0] && inputs[0][0];
    if (!channel || !channel.length) return true;
    if (this.ratio === 1) {
      for (let i = 0; i < channel.length; i++) this.emit(channel[i]);
      this.prev = channel[channel.length - 1];
      return true;
    }
    let pos = this.pos;
    const prev = this.prev;
    while (pos < channel.length - 1) {
      const idx = Math.floor(pos);
      const frac = pos - idx;
      const a = idx < 0 ? prev : channel[idx];
      const b = channel[idx + 1];
      this.emit(a + (b - a) * frac);
      pos += this.ratio;
    }
    this.pos = pos - channel.length;
    this.prev = channel[channel.length - 1];
    return true;
  }
}
registerProcessor('pcm-capture', PCMCapture);
`

export class VoiceAudio {
  constructor({ onChunk, onLevel, onDeviceChange }) {
    this.onChunk = onChunk
    this.onLevel = onLevel
    this.onDeviceChange = onDeviceChange
    this.micCtx = null
    this.micStream = null
    this.workletNode = null
    this.playCtx = null
    this.deviceChangeHandler = null
    /** 采集信息：原生采样率、麦克风名称（排障用）。 */
    this.captureInfo = { sampleRate: 0, label: '', channels: 0 }
    /** 已到达但还没排上播放时间线的音频块（Float32Array）。 */
    this.queue = []
    /** 未排期的音频总秒数，用于判断攒够没有。 */
    this.queuedSeconds = 0
    /** 播放时间线：下一段应当开始的时间（AudioContext 时钟）。 */
    this.nextPlayAt = 0
    /** 已经排进时间线、还没播完的音源（打断时要全部停掉）。 */
    this.activeSources = new Set()
    /** 这一句是否已经开播过（决定用 START 还是 RESUME 阈值）。 */
    this.started = false
    /** 上游是否已说"这一句的音频全部发完"（AgentAudioDone）。 */
    this.streamEnded = false
  }

  /** 必须在用户点击的手势里调用，否则浏览器会拦截自动播放。 */
  initPlayback() {
    if (!this.playCtx) {
      try {
        this.playCtx = new AudioContext({ sampleRate: OUTPUT_RATE })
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
      const ctx = this.playCtx
      if (ctx.state === 'suspended') ctx.resume().catch(() => {})
      const pcm = new Int16Array(arrayBuffer)
      const samples = new Float32Array(pcm.length)
      for (let i = 0; i < pcm.length; i++) samples[i] = pcm[i] / 0x8000
      // 上一句已经播完、新的音频又来了：视为新的一句，重新攒缓冲
      if (this.streamEnded && !this.activeSources.size && !this.queue.length) {
        this.streamEnded = false
        this.started = false
        this.nextPlayAt = 0
      }
      this.queue.push(samples)
      this.queuedSeconds += samples.length / OUTPUT_RATE
      this.pump()
    } catch {
      // 丢弃这一帧
    }
  }

  /** 上游事件 AgentAudioDone：这一句的音频已经全部发出，把不足起播阈值的尾巴也放出来。 */
  markStreamEnd() {
    this.streamEnded = true
    this.pump()
  }

  /**
   * 把队列里的音频按播放时间线排上：每段 startAt = max(now + 余量, 上一段的结束时间)，
   * 因此连续到达的段严格首尾相接，不会在段与段之间留下缝隙。
   */
  pump() {
    const ctx = this.playCtx
    if (!ctx) return
    // 时间线上已经没有在播的段：要么还在攒缓冲，要么刚断粮
    if (!this.activeSources.size) {
      const need = this.started ? RESUME_BUFFER_SECONDS : START_BUFFER_SECONDS
      if (!this.streamEnded && this.queuedSeconds < need) return
    }
    const now = ctx.currentTime
    while (this.queue.length) {
      const samples = this.queue.shift()
      this.queuedSeconds -= samples.length / OUTPUT_RATE
      if (this.queuedSeconds < 0) this.queuedSeconds = 0
      const buffer = ctx.createBuffer(1, samples.length, OUTPUT_RATE)
      buffer.copyToChannel(samples, 0)
      const source = ctx.createBufferSource()
      source.buffer = buffer
      source.connect(ctx.destination)
      const startAt = Math.max(now + SCHEDULE_LEAD_SECONDS, this.nextPlayAt)
      this.nextPlayAt = startAt + buffer.duration
      this.activeSources.add(source)
      this.started = true
      source.onended = () => {
        this.activeSources.delete(source)
        if (this.activeSources.size) return
        // 时间线清空：如果队列里还有（刚才断粮），按续播阈值继续；整句播完则复位等下一句
        this.nextPlayAt = 0
        if (this.queue.length) {
          this.pump()
        } else if (this.streamEnded) {
          this.started = false
          this.streamEnded = false
        }
      }
      source.start(startAt)
    }
  }

  /** 用户插话：立刻清空播放队列、停掉时间线上所有音频（全双工打断）。 */
  bargeIn() {
    this.queue = []
    this.queuedSeconds = 0
    this.nextPlayAt = 0
    this.started = false
    this.streamEnded = false
    const list = [...this.activeSources]
    this.activeSources.clear()
    for (const source of list) {
      try {
        source.stop()
      } catch {
        // 已经播完
      }
    }
  }

  /**
   * 打开麦克风并开始采集。
   * 关键点：AudioContext 用设备原生采样率（不指定 16000），重采样放在 Worklet 里做，
   * 否则耳机/蓝牙耳麦这类原生不是 16k 的设备可能出现"采集全是静音"。
   */
  async startCapture() {
    if (this.micCtx) return // 已经在采集：重复调用直接忽略，避免开两路麦克风
    const stream = await navigator.mediaDevices.getUserMedia({
      audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true, autoGainControl: true },
    })
    let ctx = null
    try {
      ctx = new AudioContext()
      if (ctx.state === 'suspended') await ctx.resume().catch(() => {})
      const url = URL.createObjectURL(new Blob([WORKLET_CODE], { type: 'application/javascript' }))
      try {
        await ctx.audioWorklet.addModule(url)
      } finally {
        URL.revokeObjectURL(url)
      }
      const source = ctx.createMediaStreamSource(stream)
      const node = new AudioWorkletNode(ctx, 'pcm-capture', {
        processorOptions: { inputRate: ctx.sampleRate },
      })
      node.port.onmessage = (event) => {
        const data = event.data || {}
        // 兼容老格式（纯 ArrayBuffer）：只发帧、不带电平
        if (data instanceof ArrayBuffer) {
          this.onChunk?.(data)
          return
        }
        if (data.pcm) this.onChunk?.(data.pcm)
        if (typeof data.peak === 'number') this.onLevel?.(data.peak)
      }
      // 接到一个静音节点再进 destination，保证 Worklet 被浏览器调度
      const silent = ctx.createGain()
      silent.gain.value = 0
      source.connect(node)
      node.connect(silent)
      silent.connect(ctx.destination)
      const track = stream.getAudioTracks()[0]
      const settings = track && track.getSettings ? track.getSettings() : {}
      this.captureInfo = {
        sampleRate: ctx.sampleRate,
        label: (track && track.label) || '',
        channels: settings.channelCount || 1,
      }
      this.micStream = stream
      this.micCtx = ctx
      this.workletNode = node
      // 耳机在会话中途插拔：系统默认输入设备会变，重启采集才能跟上
      this.bindDeviceChange()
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

  bindDeviceChange() {
    if (this.deviceChangeHandler || !navigator.mediaDevices?.addEventListener) return
    this.deviceChangeHandler = () => {
      if (!this.micCtx) return
      this.onDeviceChange?.()
    }
    navigator.mediaDevices.addEventListener('devicechange', this.deviceChangeHandler)
  }

  /** 停掉采集（保留播放上下文），用于耳机插拔后重新打开麦克风。 */
  stopCapture() {
    try {
      this.workletNode?.disconnect()
      this.micStream?.getTracks().forEach((track) => track.stop())
      this.micCtx?.close()
    } catch {
      // 已经关闭
    }
    this.micCtx = null
    this.micStream = null
    this.workletNode = null
    if (this.deviceChangeHandler && navigator.mediaDevices?.removeEventListener) {
      navigator.mediaDevices.removeEventListener('devicechange', this.deviceChangeHandler)
    }
    this.deviceChangeHandler = null
  }

  /** 设备切换后重新采集：先关旧流（释放耳机麦克风），再按当前默认设备打开。 */
  async restartCapture() {
    this.stopCapture()
    await this.startCapture()
  }

  stop() {
    this.bargeIn()
    this.stopCapture()
    try {
      this.playCtx?.close()
    } catch {
      // 已经关闭
    }
    this.playCtx = null
  }
}
