import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import Keepers from '@/views/user/Keepers.vue'

const state = vi.hoisted(() => ({
  router: { push: vi.fn() },
  keepers: { code: 200, data: [{ id_wsh: 1, merchant_id_wsh: 2, name_wsh: '小王', status_wsh: 1 },
    { id_wsh: 2, name_wsh: '小林', status_wsh: 3 }, { id_wsh: 3, name_wsh: '小李', status_wsh: 4 },
    { id_wsh: 4, name_wsh: '小张', status_wsh: 1, current_pets_wsh: 2, max_pets_wsh: 2 }] },
}))

vi.mock('vue-router', () => ({
  useRouter: () => state.router,
}))

vi.mock('@/api/keeper', () => ({
  getKeepers: vi.fn(() => Promise.resolve(state.keepers)),
}))

function mountKeepers() {
  return mount(Keepers, {
    global: {
      stubs: {},
      mocks: { $router: state.router },
    },
  })
}

describe('Keepers page (F-NAV-004)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('可接单筛选和统计排除离线、忙碌和满位的照护师', async () => {
    const wrapper = mountKeepers()
    await flushPromises()
    expect(wrapper.findAll('.kp-fact dd').map(el => el.text())).toEqual(['4', '1'])
    expect(wrapper.findAll('.tag-pill').map(el => el.text())).toEqual(['可接单', '离线', '忙碌', '已满位'])
    await wrapper.findAll('button').find(b => b.text() === '只看可接单').trigger('click')
    expect(wrapper.findAll('.kp-name').map(el => el.text())).toEqual(['小王'])
  })

  // 点“选择服务”要带用户去商家页挑服务，不能直接跳订单页，这是之前修过的导航问题
  it('routes 选择服务 to the keeper merchant page, never to /orders', async () => {
    const wrapper = mountKeepers()
    await flushPromises()

    const button = wrapper.findAll('button').find(b => b.text().includes('选择服务'))
    await button.trigger('click')

    expect(state.router.push).toHaveBeenCalledWith('/merchants/2')
    expect(state.router.push.mock.calls.join('|')).not.toContain('/orders')
  })

  // 看保姆主页还是走详情页，别被上面那个改动带偏了
  it('keeps 查看主页 navigation to the keeper detail page', async () => {
    const wrapper = mountKeepers()
    await flushPromises()

    const button = wrapper.findAll('button').find(b => b.text().includes('查看主页'))
    await button.trigger('click')

    expect(state.router.push).toHaveBeenCalledWith('/keepers/1')
  })
})
