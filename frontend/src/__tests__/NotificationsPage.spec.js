import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import Notifications from '@/views/user/Notifications.vue'
import { useNotificationStore } from '@/stores/notification'

const mocks = vi.hoisted(() => ({
  push: vi.fn(),
  back: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: mocks.push, back: mocks.back }),
}))

vi.mock('@/api/notification', () => ({
  getUnreadCount: vi.fn().mockResolvedValue({ code: 200, data: { count: 0 } }),
  getNotifications: vi.fn().mockResolvedValue({ code: 200, data: [] }),
  markAsRead: vi.fn(),
  markBatchAsRead: vi.fn(),
  markAllAsRead: vi.fn().mockResolvedValue({ code: 200 }),
}))

const NOTIFICATIONS = [
  {
    id_wsh: 1,
    title_wsh: '退款完成通知',
    content_wsh: '您的退款已完成',
    type_wsh: 'refund_result',
    related_id_wsh: 88,
    group_count_wsh: 1,
    group_unread_wsh: 1,
  },
  {
    id_wsh: 2,
    title_wsh: '订单已接单',
    content_wsh: '照护师已接单',
    type_wsh: 'order',
    related_id_wsh: 20,
    group_count_wsh: 1,
    group_unread_wsh: 0,
  },
  {
    id_wsh: 3,
    title_wsh: '优惠券到账',
    content_wsh: '您收到一张优惠券',
    type_wsh: 'coupon',
    related_id_wsh: 42,
    group_count_wsh: 1,
    group_unread_wsh: 1,
  },
  {
    id_wsh: 4,
    title_wsh: '平台公告',
    content_wsh: '平台维护通知',
    type_wsh: 'notice',
    related_id_wsh: 5,
    group_count_wsh: 1,
    group_unread_wsh: 0,
  },
]

async function mountPage() {
  localStorage.setItem('user', JSON.stringify({ id_wsh: 1, roles_wsh: ['OWNER'] }))
  const pinia = createPinia()
  setActivePinia(pinia)
  const store = useNotificationStore(pinia)
  store.notifications = NOTIFICATIONS
  store.unreadCount = 2
  vi.spyOn(store, 'fetchNotifications').mockResolvedValue()
  vi.spyOn(store, 'markGroupAsRead').mockImplementation(() => {})
  const wrapper = mount(Notifications, {
    global: {
      plugins: [pinia],
      stubs: {
        PageHeader: { template: '<div><slot /></div>' },
        EmptyState: { template: '<div><slot /></div>' },
        PaginationBar: true,
        LoadingSpinner: true,
        RouterLink: { template: '<a><slot /></a>' },
      },
    },
  })
  await flushPromises()
  return { wrapper, store }
}

function tabByText(wrapper, text) {
  return wrapper.findAll('.category-tab').find((item) => item.text().includes(text))
}

describe('站内通知页分类展示', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
  })

  it('按粗分类展示标签页并隐藏没有通知的分类', async () => {
    const { wrapper } = await mountPage()
    const tabTexts = wrapper.findAll('.category-tab').map((item) => item.text())
    expect(tabTexts.some((text) => text.includes('全部'))).toBe(true)
    expect(tabTexts.some((text) => text.includes('订单与服务'))).toBe(true)
    expect(tabTexts.some((text) => text.includes('账户与权益'))).toBe(true)
    expect(tabTexts.some((text) => text.includes('平台与审核'))).toBe(true)
    expect(tabTexts.some((text) => text.includes('互动与客服'))).toBe(false)
    expect(tabTexts.some((text) => text.includes('其他'))).toBe(false)
    expect(tabByText(wrapper, '订单与服务').text()).toContain('1')
  })

  it('切换分类后只展示该分类下的通知', async () => {
    const { wrapper } = await mountPage()
    await tabByText(wrapper, '订单与服务').trigger('click')
    const text = wrapper.find('.notification-list').text()
    expect(text).toContain('退款完成通知')
    expect(text).toContain('订单已接单')
    expect(text).not.toContain('优惠券到账')
    expect(text).not.toContain('平台公告')
  })

  it('点击退款完成通知跳转退款页而不是对话页', async () => {
    const { wrapper, store } = await mountPage()
    const row = wrapper.findAll('.notification-row').find((item) => item.text().includes('退款完成通知'))
    await row.trigger('click')
    expect(store.markGroupAsRead).toHaveBeenCalled()
    expect(mocks.push).toHaveBeenCalledWith({ path: '/refunds' })
  })

  it('点击订单状态通知跳转订单详情页', async () => {
    const { wrapper } = await mountPage()
    const row = wrapper.findAll('.notification-row').find((item) => item.text().includes('订单已接单'))
    await row.trigger('click')
    expect(mocks.push).toHaveBeenCalledWith({ path: '/orders/20' })
  })

  it('点击全部标为已读后列表立即刷新为已读状态', async () => {
    const { wrapper, store } = await mountPage()
    const button = wrapper.findAll('button').find((item) => item.text().includes('全部标为已读'))
    await button.trigger('click')
    await flushPromises()

    expect(store.unreadCount).toBe(0)
    expect(store.notifications.every((item) => item.group_unread_wsh === 0)).toBe(true)
    expect(wrapper.findAll('.notification-row.is-unread')).toHaveLength(0)
    expect(wrapper.findAll('.category-unread')).toHaveLength(0)
    expect(wrapper.text()).not.toContain('全部标为已读')
  })
})
