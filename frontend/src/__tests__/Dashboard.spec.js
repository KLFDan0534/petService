import { mount, flushPromises, RouterLinkStub } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import Dashboard from '@/views/user/Dashboard.vue'
import ServiceCard from '@/petcare/ui/ServiceCard.vue'

vi.mock('vue-router', () => ({ useRouter: () => ({ push: vi.fn() }) }))
vi.mock('@/stores/category', () => ({
  useCategoryStore: () => ({ categories: [], loadCategories: vi.fn() }),
}))
vi.mock('@/api/notice', () => ({ getActiveNotices: async () => ({ code: 200, data: [] }) }))
vi.mock('@/api/merchant', () => ({ getMerchants: async () => ({ code: 200, data: [] }) }))
vi.mock('@/composables/useServiceDistance', () => ({
  useServiceDistance: () => ({ attachDistances: async () => {} }),
}))
vi.mock('@/api/service', () => ({
  getPublicServices: async () => ({
    code: 200,
    data: { items_wsh: [
      { id_wsh: 7, name_wsh: '寄养服务', merchant_id_wsh: 1, unit_wsh: 'night', distance_m_wsh: 2460 },
      { id_wsh: 8, name_wsh: '遛宠服务', merchant_id_wsh: 2, unit_wsh: 'session', distance_m_wsh: 850 },
    ] },
  }),
}))

const stubs = { RouterLink: RouterLinkStub, PopupNotice: true, FavoriteButton: true }

it.each([false, true])('首页图片、名称与预约都指向服务详情，登录状态为 %s', async (signedIn) => {
  const pinia = createPinia()
  useAuthStore(pinia).token = signedIn ? 'test' : null
  const wrapper = mount(Dashboard, { global: { plugins: [pinia], stubs } })
  await flushPromises()

  const cards = wrapper.findAllComponents(ServiceCard)
  const links = cards[0].findAllComponents(RouterLinkStub)
  expect(links.map(link => link.props('to'))).toEqual(['/services/7', '/services/7', '/services/7?book=1'])
  expect(links[2].text()).toBe('立即预约')
  expect(cards[0].props('canFavorite')).toBe(signedIn)
  expect(cards[0].text()).toMatch(/2\.5km.*按夜/)
  expect(cards[1].text()).toMatch(/850m.*按次/)
})

it('缺少服务编号时不提供预约链接', () => {
  const card = mount(ServiceCard, { props: { service: { name_wsh: '寄养服务' } }, global: { stubs } })
  expect(card.get('[aria-label="立即预约：寄养服务"]').element.tagName).toBe('SPAN')
  expect(card.findComponent(RouterLinkStub).exists()).toBe(false)
})
