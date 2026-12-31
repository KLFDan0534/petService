import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import { useNotificationStore } from '@/stores/notification'
import { getNotifications, getUnreadCount } from '@/api/notification'

vi.mock('@/api/notification', () => ({ getUnreadCount: vi.fn(), getNotifications: vi.fn() }))

it('通知推送正常时低频校准，断线降级，重连仍能推送，后台标签不轮询', async () => {
  vi.useFakeTimers()
  const streams = []
  vi.stubGlobal('EventSource', class extends EventTarget {
    constructor() { super(); streams.push(this) }
    close = vi.fn()
  })
  setActivePinia(createPinia())
  const auth = useAuthStore()
  auth.token = 'test'
  localStorage.setItem('token', auth.token)
  const store = useNotificationStore()
  getUnreadCount.mockResolvedValue({ code: 200, data: { count: 1 } })
  getNotifications.mockResolvedValue({ code: 200, data: [] })
  const hidden = vi.spyOn(document, 'hidden', 'get').mockReturnValue(false)
  try {
    store.startPolling()
    streams[0].onopen()
    vi.advanceTimersByTime(270000)
    expect(getUnreadCount).toHaveBeenCalledTimes(1)
    vi.advanceTimersByTime(30000)
    expect(getUnreadCount).toHaveBeenCalledTimes(2)
    streams[0].onerror()
    vi.advanceTimersByTime(30000)
    expect(getUnreadCount).toHaveBeenCalledTimes(3)
    streams[1].onopen()
    streams[1].dispatchEvent(new MessageEvent('notification', { data: '{}' }))
    await Promise.resolve()
    expect(getUnreadCount).toHaveBeenCalledTimes(5)
    expect(getNotifications).toHaveBeenCalledTimes(1)
    hidden.mockReturnValue(true)
    document.dispatchEvent(new Event('visibilitychange'))
    expect(streams[1].close).toHaveBeenCalledOnce()
    vi.advanceTimersByTime(600000)
    expect(getUnreadCount).toHaveBeenCalledTimes(5)
    hidden.mockReturnValue(false)
    document.dispatchEvent(new Event('visibilitychange'))
    expect(getUnreadCount).toHaveBeenCalledTimes(6)
    expect(getNotifications).toHaveBeenCalledTimes(2)
    expect(streams).toHaveLength(3)
  } finally {
    store.stopPolling()
    localStorage.removeItem('token')
    hidden.mockRestore()
    vi.unstubAllGlobals()
    vi.useRealTimers()
  }
})

it('其他页面接管通知时释放连接，回到当前窗口后恢复，退出后不再重连', () => {
  const streams = []
  const channel = { postMessage: vi.fn(), close: vi.fn(), onmessage: null }
  vi.stubGlobal('BroadcastChannel', class { constructor() { return channel } })
  vi.stubGlobal('EventSource', class extends EventTarget {
    constructor(url) { super(); this.url = url; streams.push(this) }
    close = vi.fn()
  })
  setActivePinia(createPinia())
  useAuthStore().token = 'test'
  localStorage.setItem('token', 'test')
  const store = useNotificationStore()
  getUnreadCount.mockResolvedValue({ code: 200, data: { count: 0 } })
  const hidden = vi.spyOn(document, 'hidden', 'get').mockReturnValue(true)
  try {
    store.startPolling()
    expect(streams).toHaveLength(0)
    hidden.mockReturnValue(false)
    document.dispatchEvent(new Event('visibilitychange'))
    window.dispatchEvent(new Event('focus'))
    expect(streams).toHaveLength(1)
    expect(channel.postMessage).toHaveBeenCalledWith('active')
    channel.onmessage({ data: 'active' })
    expect(streams[0].close).toHaveBeenCalledOnce()
    localStorage.setItem('token', 'refreshed')
    window.dispatchEvent(new Event('focus'))
    expect(streams).toHaveLength(2)
    expect(streams[1].url).toContain('token=refreshed')
    store.stopPolling()
    expect(channel.close).toHaveBeenCalledOnce()
    expect(streams[1].close).toHaveBeenCalledOnce()
    window.dispatchEvent(new Event('focus'))
    expect(streams).toHaveLength(2)
  } finally {
    store.stopPolling()
    localStorage.removeItem('token')
    hidden.mockRestore()
    vi.unstubAllGlobals()
  }
})
