import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import { useNotificationStore } from '@/stores/notification'
import { getUnreadCount } from '@/api/notification'

vi.mock('@/api/notification', () => ({ getUnreadCount: vi.fn(), getNotifications: vi.fn() }))

it('通知推送正常时低频校准，断线降级，重连仍能推送，后台标签不轮询', async () => {
  vi.useFakeTimers()
  const streams = []
  vi.stubGlobal('EventSource', class extends EventTarget {
    constructor() { super(); streams.push(this) }
    close() {}
  })
  setActivePinia(createPinia())
  const auth = useAuthStore()
  auth.token = 'test'
  localStorage.setItem('token', auth.token)
  const store = useNotificationStore()
  getUnreadCount.mockResolvedValue({ code: 200, data: { count: 1 } })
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
    expect(getUnreadCount).toHaveBeenCalledTimes(5)
    hidden.mockReturnValue(true)
    vi.advanceTimersByTime(600000)
    expect(getUnreadCount).toHaveBeenCalledTimes(5)
    hidden.mockReturnValue(false)
    document.dispatchEvent(new Event('visibilitychange'))
    expect(getUnreadCount).toHaveBeenCalledTimes(6)
  } finally {
    store.stopPolling()
    localStorage.removeItem('token')
    hidden.mockRestore()
    vi.unstubAllGlobals()
    vi.useRealTimers()
  }
})
