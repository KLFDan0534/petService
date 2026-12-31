import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import AdminKeepers from '@/views/admin/AdminKeepers.vue'

/**
 * 管理员端照护师列表只读：入驻审核由商家负责，
 * 管理员这里不再提供通过/驳回/改状态的下拉。
 */
const mocks = vi.hoisted(() => ({
  getKeepers: vi.fn(),
}))

vi.mock('@/api/keeper', () => ({
  getKeepers: mocks.getKeepers,
}))

const ROW = {
  id_wsh: 7,
  name_wsh: '小王',
  user_id_wsh: 21,
  status_wsh: 1,
  merchant_name_wsh: 'PetCare',
  phone_wsh: '13800000000',
}

function mountPage() {
  const pinia = createPinia()
  setActivePinia(pinia)
  return mount(AdminKeepers, { global: { plugins: [pinia] } })
}

describe('AdminKeepers 只读列表', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.getKeepers.mockResolvedValue({ code: 200, data: [ROW] })
  })

  it('加载列表：getKeepers 返回信封，data 为数组时正常渲染一行', async () => {
    const wrapper = mountPage()
    await flushPromises()

    expect(mocks.getKeepers).toHaveBeenCalled()
    expect(wrapper.findAll('tbody tr').length).toBe(1)
    expect(wrapper.text()).toContain('小王')
  })

  it('兼容 { list: [...] } 返回结构', async () => {
    mocks.getKeepers.mockResolvedValue({ code: 200, data: { list: [ROW] } })
    const wrapper = mountPage()
    await flushPromises()

    expect(wrapper.findAll('tbody tr').length).toBe(1)
  })

  it('不再提供管理员审核入口：页面没有状态下拉框', async () => {
    const wrapper = mountPage()
    await flushPromises()

    expect(wrapper.findAll('select').length).toBe(0)
  })
})
