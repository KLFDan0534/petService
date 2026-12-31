import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { reactive } from 'vue'
import MerchantDetail from '@/views/user/MerchantDetail.vue'
import { useAppStore } from '@/stores/app'

const state = vi.hoisted(() => ({ push: vi.fn(), route: null }))
const chatMocks = vi.hoisted(() => ({ contactMerchantCs: vi.fn() }))
const favoriteMocks = vi.hoisted(() => ({ check: vi.fn(), toggle: vi.fn() }))

vi.mock('vue-router', () => ({
  useRoute: () => state.route,
  useRouter: () => ({ push: state.push }),
}))

vi.mock('@/domain/MerchantDomain', () => ({
  getFullProfile: vi.fn(),
}))

vi.mock('@/api/chat', () => ({
  contactMerchantCs: chatMocks.contactMerchantCs,
}))

vi.mock('@/services/favoriteService', () => ({
  check: favoriteMocks.check,
  toggle: favoriteMocks.toggle,
}))
import { getFullProfile } from '@/domain/MerchantDomain'

function fakeToken() {
  const payload = btoa(JSON.stringify({ exp: Math.floor(Date.now() / 1000) + 3600 }))
  return `e30.${payload}.sig`
}

let pinia

// domain 层本来会返回一大包数据，这里只留用例关心的几块，其余的给空值凑数
function mockProfile({ merchant, services = [], hours = [] }) {
  getFullProfile.mockResolvedValue({
    merchant,
    services,
    hours,
    qualifications: [],
    stats: {},
    dayLabels: {},
  })
}

function mountDetail() {
  return mount(MerchantDetail, {
    global: {
      plugins: [pinia],
      stubs: { LoadingSpinner: true, EmptyState: true, Star: true },
    },
  })
}

function merchant({ storeStatus, futureBooking = 1 }) {
  return {
    id_wsh: 1,
    name_wsh: '测试宠物店',
    address_wsh: '测试地址',
    status_wsh: 1,
    store_status_wsh: storeStatus,
    future_booking_enabled_wsh: futureBooking,
    owner_keeper_id_wsh: 2,
  }
}

// 这几条问的都是同一件事：门店当时开着还是歇着、允不允许提前约，按钮该不该点得动
describe('MerchantDetail.vue future booking', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
    favoriteMocks.check.mockResolvedValue(false)
    favoriteMocks.toggle.mockResolvedValue(true)
    pinia = createPinia()
    setActivePinia(pinia)
    state.route = reactive({ params: { id: '1' } })
  })

  // 门店这会儿关着门，但允许提前预约，按钮就得能点，文案上还要写明白"休息中·可预约"
  it('keeps the booking button enabled with closed-store wording when store is closed but future booking is on', async () => {
    mockProfile({
      merchant: merchant({ storeStatus: 0 }),
      services: [{ id_wsh: 1, name_wsh: '寄养', price_wsh: 100, unit_wsh: 'night' }],
    })

    const wrapper = mountDetail()
    await flushPromises()

    const button = wrapper.find('.md-service-action button')
    expect(button.exists()).toBe(true)
    expect(button.attributes('disabled')).toBeUndefined()
    expect(button.text()).toContain('休息中·可预约')
  })

  it('shows 预约 wording when the store is open and future booking is on', async () => {
    mockProfile({
      merchant: merchant({ storeStatus: 1 }),
      services: [{ id_wsh: 1, name_wsh: '寄养', price_wsh: 100, unit_wsh: 'night' }],
    })

    const wrapper = mountDetail()
    await flushPromises()

    const button = wrapper.find('.md-service-action button')
    expect(button.text()).toContain('预约')
    expect(button.attributes('disabled')).toBeUndefined()
  })

  // 不允许提前预约就一律锁死，不管门店当时开着还是关着，开关只看这一个字段
  it('disables the booking button when future booking is off, regardless of store status', async () => {
    mockProfile({
      merchant: merchant({ storeStatus: 1, futureBooking: 0 }),
      services: [{ id_wsh: 1, name_wsh: '寄养', price_wsh: 100, unit_wsh: 'night' }],
    })

    const wrapper = mountDetail()
    await flushPromises()

    const button = wrapper.find('.md-service-action button')
    expect(button.attributes('disabled')).toBeDefined()
  })

  // 点预约要去产品详情页并带上 book=1，以前那套直接下单的老地址不能再用
  it('F-NAV-003: booking routes to the product detail /services/{id}?book=1 without legacy order query', async () => {
    mockProfile({
      merchant: merchant({ storeStatus: 1 }),
      services: [{ id_wsh: 7, name_wsh: '寄养', price_wsh: 100, unit_wsh: 'night' }],
    })

    const wrapper = mountDetail()
    await flushPromises()

    const button = wrapper.find('.md-service-action button')
    await button.trigger('click')

    expect(state.push).toHaveBeenCalledWith({ path: '/services/7', query: { book: '1' } })
    expect(JSON.stringify(state.push.mock.calls)).not.toContain('/orders')
    expect(JSON.stringify(state.push.mock.calls)).not.toContain('create')
  })

  it('shows a load error instead of claiming the merchant does not exist, and can retry', async () => {
    getFullProfile.mockRejectedValueOnce(new Error('网络错误'))

    const wrapper = mountDetail()
    await flushPromises()

    expect(wrapper.text()).toContain('门店加载失败')
    expect(wrapper.text()).toContain('网络错误')
    expect(wrapper.text()).not.toContain('门店不存在')

    mockProfile({ merchant: merchant({ storeStatus: 1 }) })
    await wrapper.get('.md-empty-page .btn-primary').trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('测试宠物店')
    expect(wrapper.text()).not.toContain('门店加载失败')
  })

  it('drops the audit-status card and puts service items before store overview', async () => {
    mockProfile({
      merchant: merchant({ storeStatus: 1 }),
      services: [{ id_wsh: 7, name_wsh: '寄养', price_wsh: 100, unit_wsh: 'night' }],
    })

    const wrapper = mountDetail()
    await flushPromises()

    expect(wrapper.text()).not.toContain('审核状态')
    expect(wrapper.text()).not.toContain('已通过')
    const services = wrapper.find('#merchant-services').element
    const overview = wrapper.find('#merchant-overview').element
    expect(services.compareDocumentPosition(overview) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
  })

  it('联系商家 allocates a merchant CS agent and opens the chat', async () => {
    mockProfile({ merchant: merchant({ storeStatus: 1 }) })
    chatMocks.contactMerchantCs.mockResolvedValue({
      code: 200,
      data: { user_id_wsh: 80, name_wsh: '测试宠物店客服', merchant_name_wsh: '测试宠物店' },
    })
    localStorage.setItem('token', fakeToken())

    const wrapper = mountDetail()
    await flushPromises()
    const contactButton = wrapper.findAll('button').find(button => button.text().includes('联系商家'))
    await contactButton.trigger('click')
    await flushPromises()

    expect(chatMocks.contactMerchantCs).toHaveBeenCalledWith(1)
    expect(state.push).toHaveBeenCalledWith({
      path: '/chat',
      query: { userId: 80, name: '测试宠物店客服', merchantName: '测试宠物店' },
    })
  })

  it('toggles favorite on and off with the star button', async () => {
    mockProfile({ merchant: merchant({ storeStatus: 1 }) })
    localStorage.setItem('token', fakeToken())

    const wrapper = mountDetail()
    await flushPromises()
    const favoriteButton = wrapper.find('.favorite-toggle')
    expect(favoriteButton.text()).toContain('收藏')

    await favoriteButton.trigger('click')
    await flushPromises()
    expect(favoriteMocks.toggle).toHaveBeenCalledWith(1, 'merchant')
    expect(wrapper.find('.favorite-toggle').classes()).toContain('is-favorited')
    expect(wrapper.find('.favorite-toggle').text()).toContain('已收藏')

    await wrapper.find('.favorite-toggle').trigger('click')
    await flushPromises()
    expect(favoriteMocks.toggle).toHaveBeenCalledTimes(2)
    expect(wrapper.find('.favorite-toggle').classes()).not.toContain('is-favorited')
    expect(wrapper.find('.favorite-toggle').text()).not.toContain('已收藏')
  })

  it('reloads when the route id changes while the same page instance is reused', async () => {
    mockProfile({ merchant: { ...merchant({ storeStatus: 1 }), id_wsh: 1, name_wsh: '第一家店' } })
    const wrapper = mountDetail()
    await flushPromises()
    expect(wrapper.text()).toContain('第一家店')

    getFullProfile.mockResolvedValueOnce({
      merchant: { ...merchant({ storeStatus: 1 }), id_wsh: 2, name_wsh: '第二家店' },
      services: [], hours: [], qualifications: [], stats: {}, dayLabels: {},
    })
    state.route.params.id = '2'
    await flushPromises()

    expect(getFullProfile).toHaveBeenLastCalledWith('2')
    expect(wrapper.text()).toContain('第二家店')
  })
})
