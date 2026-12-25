import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { VoiceAudio } from '@/ai/audio'

/** 24k linear16 PCM 块：samples 个采样点。 */
const chunk = (samples) => new Int16Array(samples).buffer

class FakeBuffer {
  constructor(length, rate) {
    this.length = length
    this.duration = length / rate
  }
  copyToChannel() {}
}

class FakeSource {
  constructor(ctx) {
    this.ctx = ctx
    this.buffer = null
    this.onended = null
    this.startedAt = null
    this.stopped = false
  }
  connect() {}
  start(when) {
    this.startedAt = when
    this.ctx.sources.push(this)
  }
  stop() {
    this.stopped = true
  }
}

class FakeAudioContext {
  constructor() {
    this.sampleRate = 24000
    this.currentTime = 0
    this.state = 'running'
    this.destination = {}
    this.sources = []
  }
  resume() {
    return Promise.resolve()
  }
  createBuffer(channels, length, rate) {
    return new FakeBuffer(length, rate)
  }
  createBufferSource() {
    return new FakeSource(this)
  }
  close() {}
}

describe('语音播放器：预缓冲 + 时间线排期（不再逐段等 onended）', () => {
  let lastCtx
  let audio

  beforeEach(() => {
    lastCtx = null
    vi.stubGlobal('AudioContext', class extends FakeAudioContext {
      constructor() {
        super()
        lastCtx = this
      }
    })
    audio = new VoiceAudio({ onChunk: () => {} })
    audio.initPlayback()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('不足起播阈值先攒着；攒够后所有段按时间线首尾相接，后续段紧跟上一段结尾', () => {
    const ctx = lastCtx
    ctx.currentTime = 1.0

    audio.play(chunk(2400)) // 0.10s
    audio.play(chunk(2400)) // 累计 0.20s < 0.25s：还不能开播
    expect(ctx.sources.length).toBe(0)

    audio.play(chunk(2400)) // 累计 0.30s ≥ 0.25s：三段一起排上
    expect(ctx.sources.length).toBe(3)
    expect(ctx.sources[0].startedAt).toBeCloseTo(1.03, 5)
    expect(ctx.sources[1].startedAt).toBeCloseTo(1.13, 5)
    expect(ctx.sources[2].startedAt).toBeCloseTo(1.23, 5)

    // 已经在播时又来一段：排在时间线上（1.23 + 0.10 = 1.33），中间没有缝
    ctx.currentTime = 1.05
    audio.play(chunk(4800)) // 0.20s
    expect(ctx.sources.length).toBe(4)
    expect(ctx.sources[3].startedAt).toBeCloseTo(1.33, 5)
  })

  it('AgentAudioDone 时把不足阈值的尾巴也放出来（短句不会一直卡着不播）', () => {
    lastCtx.currentTime = 0
    audio.play(chunk(1200)) // 0.05s < 0.25s
    expect(lastCtx.sources.length).toBe(0)
    audio.markStreamEnd()
    expect(lastCtx.sources.length).toBe(1)
    expect(lastCtx.sources[0].startedAt).toBe(0.03)
  })

  it('播到一半断粮：先停住，攒够续播阈值后从当前时间继续（不留过去的时间点）', () => {
    const ctx = lastCtx
    ctx.currentTime = 1.0
    audio.play(chunk(2400))
    audio.play(chunk(2400))
    audio.play(chunk(2400)) // 0.3s 开播
    const [s1, s2, s3] = ctx.sources
    s1.onended()
    s2.onended()
    expect(ctx.sources.length).toBe(3) // 还有一段在播
    s3.onended() // 时间线清空：断粮，尚未结束

    ctx.currentTime = 2.0
    audio.play(chunk(2400)) // 0.10s < RESUME 0.18s：继续等
    expect(ctx.sources.length).toBe(3)
    audio.play(chunk(2400)) // 累计 0.20s ≥ 0.18s：两段一起从 2.03 起播
    expect(ctx.sources.length).toBe(5)
    expect(ctx.sources[3].startedAt).toBeCloseTo(2.03, 5)
    expect(ctx.sources[4].startedAt).toBeCloseTo(2.13, 5)
  })

  it('整句播完后复位：下一句重新攒 START 缓冲', () => {
    const ctx = lastCtx
    ctx.currentTime = 0
    audio.play(chunk(4800))
    audio.play(chunk(4800)) // 0.4s 开播（两段）
    audio.markStreamEnd()
    ctx.sources.forEach((s) => s.onended && s.onended())
    // 下一句：只来 0.10s，不够 START 阈值，不开播
    ctx.currentTime = 10
    audio.play(chunk(2400))
    expect(ctx.sources.length).toBe(2)
    audio.play(chunk(2400))
    audio.play(chunk(2400))
    expect(ctx.sources.length).toBe(5)
    expect(ctx.sources[2].startedAt).toBeCloseTo(10.03, 5)
  })

  it('bargeIn 清空队列并停掉所有已排期音源；异常帧直接丢弃', () => {
    const ctx = lastCtx
    ctx.currentTime = 0
    audio.play(new ArrayBuffer(3)) // 奇数长度：丢弃
    audio.play(chunk(0)) // 空块：丢弃
    audio.play(chunk(4800))
    audio.play(chunk(4800))
    audio.play(chunk(4800)) // 0.6s：已排上 3 段
    expect(ctx.sources.length).toBe(3)

    audio.bargeIn()
    expect(ctx.sources.every((s) => s.stopped)).toBe(true)
    expect(audio.queue.length).toBe(0)
    expect(audio.activeSources.size).toBe(0)

    // 打断后的下一句重新攒缓冲，不会因为上一句的残留时间线而抢播
    ctx.currentTime = 5
    audio.play(chunk(2400))
    expect(ctx.sources.length).toBe(3)
  })
})
