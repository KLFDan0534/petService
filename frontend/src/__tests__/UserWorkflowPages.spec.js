import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Orders from '@/views/user/Orders.vue'
import Wallet from '@/views/user/Wallet.vue'
import Tickets from '@/views/user/Tickets.vue'
import AI from '@/views/user/AI.vue'
import Addresses from '@/views/user/Addresses.vue'

const mocks = vi.hoisted(() => ({
  push: vi.fn(),
  toast: vi.fn(),
  scrollMyOrders: vi.fn(),
  getMyOrderStats: vi.fn(),
  cancelOrder: vi.fn(),
  getServiceDetail: vi.fn(),
  getMyWallet: vi.fn(),
  getMyTransactions: vi.fn(),
  getMyTickets: vi.fn(),
  createTicket: vi.fn(),
  getTicketMessages: vi.fn(),
  sendTicketMessage: vi.fn(),
  getMerchants: vi.fn(),
  getPets: vi.fn(),
  getOrders: vi.fn(),
  getCareSuggestion: vi.fn(),
  getBoardingReport: vi.fn(),
  getAddresses: vi.fn(),
  createAddress: vi.fn(),
  updateAddress: vi.fn(),
  deleteAddress: vi.fn(),
  setDefaultAddress: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: mocks.push }),
  RouterLink: { template: '<a><slot /></a>' },
}))
vi.mock('@/stores/app', () => ({ useAppStore: () => ({ addToast: mocks.toast }) }))
vi.mock('@/stores/auth', () => ({ useAuthStore: () => ({ user: { id_wsh: 7 } }) }))
vi.mock('@/api/order', () => ({
  scrollMyOrders: mocks.scrollMyOrders,
  getMyOrderStats: mocks.getMyOrderStats,
  cancelOrder: mocks.cancelOrder,
  getOrders: mocks.getOrders,
}))
vi.mock('@/api/service', () => ({ getServiceDetail: mocks.getServiceDetail }))
vi.mock('@/api/wallet', () => ({ getMyWallet: mocks.getMyWallet, getMyTransactions: mocks.getMyTransactions }))
vi.mock('@/api/ticket', () => ({
  getMyTickets: mocks.getMyTickets,
  createTicket: mocks.createTicket,
  getTicketMessages: mocks.getTicketMessages,
  sendTicketMessage: mocks.sendTicketMessage,
}))
vi.mock('@/api/merchant', () => ({ getMerchants: mocks.getMerchants }))
vi.mock('@/api/pet', () => ({ getPets: mocks.getPets }))
vi.mock('@/api/ai', () => ({ getCareSuggestion: mocks.getCareSuggestion, getBoardingReport: mocks.getBoardingReport }))
vi.mock('@/api/address', () => ({
  getAddresses: mocks.getAddresses,
  createAddress: mocks.createAddress,
  updateAddress: mocks.updateAddress,
  deleteAddress: mocks.deleteAddress,
  setDefaultAddress: mocks.setDefaultAddress,
}))

const globalOptions = {
  stubs: {
    AppIcon: { template: '<span><slot /></span>' },
    OrderCard: true,
    ReviewDialog: true,
    CancelOrderDialog: true,
    MediaWithFallback: true,
  },
}

describe('用户高频任务页', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.getMyOrderStats.mockResolvedValue({ code: 200, data: {} })
    mocks.getMyWallet.mockResolvedValue({ code: 200, data: { balance_wsh: 100, frozen_amount_wsh: 10 } })
    mocks.getMyTransactions.mockResolvedValue({ code: 200, data: [] })
    mocks.getMyTickets.mockResolvedValue({ code: 200, data: [] })
    mocks.getMerchants.mockResolvedValue({ code: 200, data: [{ id_wsh: 1, name_wsh: '栖屿门店', status_wsh: 1 }] })
    mocks.getPets.mockResolvedValue({ code: 200, data: [{ id_wsh: 3, name_wsh: '豆豆' }] })
    mocks.getOrders.mockResolvedValue({ code: 200, data: [{ id_wsh: 9, pet_id_wsh: 3, status_wsh: 'completed', created_at_wsh: '2026-01-02' }] })
  })

  it('订单加载失败后保留重试入口，重试成功显示空状态', async () => {
    mocks.scrollMyOrders.mockRejectedValueOnce(new Error('网络断开')).mockResolvedValueOnce({ code: 200, data: { list_wsh: [], has_more_wsh: false } })
    const wrapper = mount(Orders, { global: globalOptions })
    await flushPromises()

    expect(wrapper.text()).toContain('订单加载失败')
    expect(wrapper.text()).toContain('网络断开')
    const retry = wrapper.findAll('button').find(button => button.text().includes('重新加载'))
    await retry.trigger('click')
    await flushPromises()

    expect(mocks.scrollMyOrders).toHaveBeenCalledTimes(2)
    expect(wrapper.text()).toContain('还没有订单')
  })

  it('钱包请求失败时分别保留重试入口，不影响已成功的交易记录', async () => {
    mocks.getMyWallet.mockRejectedValueOnce(new Error('钱包服务不可用'))
    const wrapper = mount(Wallet, { global: globalOptions })
    await flushPromises()

    expect(wrapper.text()).toContain('钱包服务不可用')
    expect(wrapper.text()).toContain('暂无交易记录')
    await wrapper.findAll('button').find(button => button.text() === '重试').trigger('click')
    await flushPromises()
    expect(mocks.getMyWallet).toHaveBeenCalledTimes(2)
  })

  it('创建工单期间阻止重复提交，成功后写入列表', async () => {
    let resolveCreate
    mocks.createTicket.mockReturnValue(new Promise(resolve => { resolveCreate = resolve }))
    const wrapper = mount(Tickets, { global: globalOptions })
    await flushPromises()
    await wrapper.findAll('button').find(button => button.text() === '提交工单').trigger('click')
    await flushPromises()

    await wrapper.get('#ticket-title').setValue('监控画面无法查看')
    await wrapper.get('#ticket-category').setValue('appeal')
    await wrapper.get('#ticket-priority').setValue('medium')
    await wrapper.get('#ticket-merchant').setValue('1')
    await wrapper.get('#ticket-content').setValue('寄养期间监控画面持续无法打开')
    await wrapper.get('#ticket-create-form').trigger('submit')
    await wrapper.get('#ticket-create-form').trigger('submit')

    expect(mocks.createTicket).toHaveBeenCalledTimes(1)
    resolveCreate({ code: 200, data: { id_wsh: 11, title_wsh: '监控画面无法查看', status_wsh: 'pending' } })
    await flushPromises()
    expect(wrapper.text()).toContain('监控画面无法查看')
  })

  it('AI 报告生成失败时给出错误，成功时显示生成内容', async () => {
    mocks.getCareSuggestion.mockRejectedValueOnce(new Error('模型繁忙')).mockResolvedValueOnce({ code: 200, data: { content_wsh: '建议保持原有饮食节奏。' } })
    const wrapper = mount(AI, { global: globalOptions })
    await flushPromises()

    await wrapper.get('#ai-pet').setValue('3')
    await wrapper.get('#ai-order').setValue('9')
    await wrapper.findAll('button').find(button => button.text() === '照护建议').trigger('click')
    await flushPromises()
    expect(wrapper.text()).toContain('模型繁忙')

    await wrapper.findAll('button').find(button => button.text() === '照护建议').trigger('click')
    await flushPromises()
    expect(wrapper.text()).toContain('建议保持原有饮食节奏。')
  })

  it('地址加载失败后可以重试，默认地址排在普通地址前面', async () => {
    mocks.getAddresses.mockRejectedValueOnce(new Error('地址服务不可用')).mockResolvedValueOnce({
      code: 200,
      data: [
        { id_wsh: 1, name_wsh: '普通地址', phone_wsh: '13800000001', address_wsh: '甲路', detail_wsh: '1 号' },
        { id_wsh: 2, name_wsh: '默认地址', phone_wsh: '13800000002', address_wsh: '乙路', detail_wsh: '2 号', is_default_wsh: true },
      ],
    })
    const wrapper = mount(Addresses, { global: globalOptions })
    await flushPromises()

    expect(wrapper.text()).toContain('地址服务不可用')
    await wrapper.findAll('button').find(button => button.text().includes('重新加载')).trigger('click')
    await flushPromises()

    const cards = wrapper.findAll('.address-card')
    expect(cards).toHaveLength(2)
    expect(cards[0].text()).toContain('默认地址')
  })
})
