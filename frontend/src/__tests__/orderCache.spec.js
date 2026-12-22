import { orderCache } from '@/composables/orderCache'

it('同单共享请求，过期和刷新重取，迟到响应不能覆盖缓存，失败允许重试', async () => {
  vi.useFakeTimers()
  try {
    let finish
    const fetch = vi.fn().mockImplementationOnce(() => new Promise(resolve => { finish = resolve }))
      .mockResolvedValueOnce({ code: 200, data: [2] })
      .mockRejectedValueOnce(new Error('offline'))
      .mockResolvedValueOnce({ code: 200, data: [3] })
    const cache = orderCache(fetch)
    const first = cache.read('1')
    const same = cache.read('1')
    expect(fetch).toHaveBeenCalledTimes(1)
    expect(await cache.read('1', true)).toEqual([2])
    finish({ code: 200, data: [1] })
    expect(await first).toBeUndefined()
    expect(await same).toBeUndefined()
    expect(await cache.read('1')).toEqual([2])
    vi.advanceTimersByTime(60001)
    expect(await cache.read('1')).toBeNull()
    expect(await cache.read('1')).toEqual([3])
  } finally {
    vi.useRealTimers()
  }
})
