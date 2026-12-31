import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import Orders from '@/views/user/Orders.vue'
import CreateOrderDialog from '@/components/order/CreateOrderDialog.vue'

// 用 hoisted 提前声明，是因为 vi.mock 会被提到文件最上面，普通变量那时候还没赋值
const state = vi.hoisted(() => ({
  route: { query: {} },
  router: { push: vi.fn(), replace: vi.fn() },
  app: { addToast: vi.fn() },
  orders: { code: 200, data: [] },
}))

vi.mock('vue-router', () => ({
  useRoute: () => state.route,
  useRouter: () => state.router,
}))

vi.mock('@/stores/app', () => ({
  useAppStore: () => state.app,
}))

vi.mock('@/api/order', () => ({
  getOrders: vi.fn(() => Promise.resolve(state.orders)),
  scrollMyOrders: vi.fn(() => Promise.resolve({ code: 200, data: { list_wsh: [], has_more_wsh: false } })),
  cancelOrder: vi.fn(),
}))

vi.mock('@/api/payment', () => ({
  createPayment: vi.fn(),
  executePayment: vi.fn(),
}))

vi.mock('@/composables/useAmapLocation', () => ({
  getCurrentAddress: vi.fn(),
}))

// 子组件全打桩，这里只想看页面自己渲染了什么，不关心弹窗里长什么样
function mountOrders() {
  return mount(Orders, {
    global: {
      stubs: {
        'el-icon': { template: '<span class="el-icon-stub"><slot /></span>' },
      },
    },
  })
}

describe('Orders page (F-NAV-005)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    state.route.query = {}
  })

  // 连等两轮：先等订单列表请求回来，列表渲染完可能还会再触发一次请求
  it('renders the order list without a generic 创建订单 button', async () => {
    const wrapper = mountOrders()
    await flushPromises()
    await flushPromises()

    expect(wrapper.text()).not.toContain('创建订单')
    expect(wrapper.findComponent(CreateOrderDialog).exists()).toBe(false)
  })

  it('renders a prominent 我的评价 entry linking to /my-reviews', async () => {
    const wrapper = mountOrders()
    await flushPromises()
    await flushPromises()

    const entry = wrapper.find('router-link[to="/my-reviews"]')
    expect(entry.exists()).toBe(true)
    expect(entry.text()).toContain('我的评价')
  })

  // 老链接里的 ?create=true 已经废弃，页面要能正常打开，但不能自动弹出创建订单框
  it('ignores legacy ?create=true query and never opens the create dialog', async () => {
    state.route.query = { create: 'true', serviceId: '5', serviceName: '寄养' }
    const wrapper = mountOrders()
    await flushPromises()
    await flushPromises()

    expect(wrapper.findComponent(CreateOrderDialog).exists()).toBe(false)
    expect(state.router.replace).not.toHaveBeenCalled()
  })
})
