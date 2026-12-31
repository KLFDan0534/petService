import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import { useNotificationStore } from '@/stores/notification'
import { getNotifications, markAllAsRead } from '@/api/notification'

vi.mock('@/api/notification', () => ({
  getUnreadCount: vi.fn(),
  getNotifications: vi.fn(),
  markAsRead: vi.fn(),
  markBatchAsRead: vi.fn(),
  markAllAsRead: vi.fn(),
}))

describe('通知全部已读', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
    setActivePinia(createPinia())
    useAuthStore().token = 'test'
    localStorage.setItem('token', 'test')
  })

  it('全部已读后立即清空列表未读状态，并强制刷新服务端列表', async () => {
    const store = useNotificationStore()
    store.notifications = [
      { id_wsh: 1, is_read_wsh: 0, group_unread_wsh: 2, group_count_wsh: 3 },
      { id_wsh: 2, is_read_wsh: 0, group_unread_wsh: 1, group_count_wsh: 1 },
    ]
    store.notificationsLoaded = true
    store.unreadCount = 3
    markAllAsRead.mockResolvedValue({ code: 200 })
    getNotifications.mockResolvedValue({
      code: 200,
      data: [{ id_wsh: 1, is_read_wsh: 1, group_unread_wsh: 0, group_count_wsh: 3 }],
    })

    await store.markAllAsRead()

    expect(markAllAsRead).toHaveBeenCalledOnce()
    expect(store.unreadCount).toBe(0)
    expect(getNotifications).toHaveBeenCalledOnce()
    expect(store.notifications).toEqual([
      { id_wsh: 1, is_read_wsh: 1, group_unread_wsh: 0, group_count_wsh: 3 },
    ])
  })

  it('全部已读接口失败时保留原有未读状态', async () => {
    const store = useNotificationStore()
    store.notifications = [{ id_wsh: 1, is_read_wsh: 0, group_unread_wsh: 2, group_count_wsh: 2 }]
    store.unreadCount = 2
    markAllAsRead.mockRejectedValue(new Error('network'))

    await store.markAllAsRead()

    expect(store.unreadCount).toBe(2)
    expect(store.notifications[0].group_unread_wsh).toBe(2)
    expect(getNotifications).not.toHaveBeenCalled()
  })

  it('较早发出的列表请求不会覆盖全部已读后的刷新结果', async () => {
    const store = useNotificationStore()
    store.notifications = [{ id_wsh: 1, is_read_wsh: 0, group_unread_wsh: 2, group_count_wsh: 2 }]
    store.notificationsLoaded = true
    store.unreadCount = 2
    let resolveStale
    getNotifications
      .mockImplementationOnce(() => new Promise((resolve) => { resolveStale = resolve }))
      .mockResolvedValueOnce({
        code: 200,
        data: [{ id_wsh: 1, is_read_wsh: 1, group_unread_wsh: 0, group_count_wsh: 2 }],
      })
    markAllAsRead.mockResolvedValue({ code: 200 })

    const staleFetch = store.fetchNotifications({ force: true })
    await store.markAllAsRead()
    resolveStale({ code: 200, data: [{ id_wsh: 1, is_read_wsh: 0, group_unread_wsh: 2, group_count_wsh: 2 }] })
    await staleFetch

    expect(store.notifications[0].group_unread_wsh).toBe(0)
  })
})
