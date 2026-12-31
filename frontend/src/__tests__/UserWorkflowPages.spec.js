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
  cancelOrder: vi.fn(),
  getServiceDetail: vi.fn(),
  getMyWallet: vi.fn(),
  getMyTransactions: vi.fn(),
  route: { query: {} },
  roles: ['OWNER'],
  replace: vi.fn(),
  getMyComplaints: vi.fn(),
  getComplaintTargets: vi.fn(),
  getComplaintMessages: vi.fn(),
  createComplaint: vi.fn(),
  uploadToDirectory: vi.fn(),
  getMyTickets: vi.fn(),
  getTicketMessages: vi.fn(),
  getPets: vi.fn(),
  getOrders: vi.fn(),
  getOrder: vi.fn(),
  getCareSuggestion: vi.fn(),
  getBoardingReport: vi.fn(),
  getAddresses: vi.fn(),
  createAddress: vi.fn(),
  updateAddress: vi.fn(),
  deleteAddress: vi.fn(),
  setDefaultAddress: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: mocks.push, replace: mocks.replace }),
  useRoute: () => mocks.route,
  RouterLink: { template: '<a><slot /></a>' },
}))
vi.mock('@/stores/app', () => ({ useAppStore: () => ({ addToast: mocks.toast }) }))
vi.mock('@/stores/auth', () => ({ useAuthStore: () => ({ user: { id_wsh: 7 }, hasRole: role => mocks.roles.includes(role) }) }))
vi.mock('@/api/order', () => ({
  scrollMyOrders: mocks.scrollMyOrders,
  cancelOrder: mocks.cancelOrder,
  getOrders: mocks.getOrders,
  getOrder: mocks.getOrder,
}))
vi.mock('@/api/service', () => ({ getServiceDetail: mocks.getServiceDetail }))
vi.mock('@/api/wallet', () => ({ getMyWallet: mocks.getMyWallet, getMyTransactions: mocks.getMyTransactions }))
vi.mock('@/api/complaint', () => ({
  getMyComplaints: mocks.getMyComplaints,
  getComplaintTargets: mocks.getComplaintTargets,
  getComplaintMessages: mocks.getComplaintMessages,
  createComplaint: mocks.createComplaint,
}))
vi.mock('@/api/ticket', () => ({
  getMyTickets: mocks.getMyTickets,
  getTicketMessages: mocks.getTicketMessages,
}))
vi.mock('@/services/fileService', () => ({ uploadToDirectory: mocks.uploadToDirectory }))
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
    MediaWithFallback: true,
  },
}

describe('用户高频任务页', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.getMyWallet.mockResolvedValue({ code: 200, data: { balance_wsh: 100, frozen_amount_wsh: 10 } })
    mocks.getMyTransactions.mockResolvedValue({ code: 200, data: [] })
    mocks.route.query = {}
    mocks.roles = ['OWNER']
    mocks.getMyComplaints.mockResolvedValue({ code: 200, data: [] })
    mocks.getComplaintTargets.mockResolvedValue({ code: 200, data: {} })
    mocks.getMyTickets.mockResolvedValue({ code: 200, data: [] })
    mocks.uploadToDirectory.mockResolvedValue({ url_wsh: '/minio/complaints/proof.png' })
    mocks.getPets.mockResolvedValue({ code: 200, data: [{ id_wsh: 3, name_wsh: '豆豆' }] })
    mocks.getOrders.mockResolvedValue({ code: 200, data: [{ id_wsh: 9, pet_id_wsh: 3, status_wsh: 'completed', created_at_wsh: '2026-01-02' }] })
  })

  it('订单加载失败后保留重试入口，重试成功显示空状态', async () => {
    mocks.scrollMyOrders.mockRejectedValueOnce(new Error('网络断开')).mockResolvedValueOnce({ code: 200, data: { list_wsh: [], has_more_wsh: false } })
    const wrapper = mount(Orders, { global: globalOptions })
    await flushPromises()

    expect(wrapper.text()).toContain('我的订单没有加载出来')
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

  async function uploadPhoto(wrapper) {
    const input = wrapper.get('input[type=file]')
    Object.defineProperty(input.element, 'files', {
      configurable: true, value: [new File(['photo'], 'proof.png', { type: 'image/png' })],
    })
    await input.trigger('change')
    await flushPromises()
  }

  it('从本人订单投诉寄养员，文字和上传成功的照片都必填，阻止重复提交', async () => {
    mocks.route.query = { orderId: '3', targetId: '900' }
    mocks.getComplaintTargets.mockResolvedValue({ code: 200, data: { orders_wsh: [
      { id_wsh: 3, order_no_wsh: 'A3', keeper_id_wsh: 4, keeper_name_wsh: '小李' },
    ] } })
    let resolveCreate
    mocks.createComplaint.mockReturnValue(new Promise(resolve => { resolveCreate = resolve }))
    const wrapper = mount(Tickets, { global: globalOptions })
    await flushPromises()
    expect(wrapper.text()).not.toMatch(/提交问题|紧急程度|举报对象|订单申诉|选择门店/)
    expect(wrapper.get('#cp-order').element.value).toBe('3')
    await wrapper.get('#cp-target').setValue('keeper')
    await wrapper.get('#cp-content').setValue('需核查服务')
    const form = wrapper.get('#complaint-form')
    mocks.uploadToDirectory.mockRejectedValueOnce(new Error('照片上传失败'))
    await uploadPhoto(wrapper)
    expect(wrapper.text()).toContain('照片上传失败')
    await form.trigger('submit')
    await uploadPhoto(wrapper)
    expect(mocks.uploadToDirectory).toHaveBeenCalledWith('complaints', expect.any(File))
    await wrapper.get('#cp-content').setValue('   ')
    await form.trigger('submit')
    expect(mocks.createComplaint).not.toHaveBeenCalled()
    await wrapper.get('#cp-content').setValue('  需核查服务  ')
    await form.trigger('submit')
    await form.trigger('submit')
    expect(mocks.createComplaint).toHaveBeenCalledTimes(1)
    expect(mocks.createComplaint).toHaveBeenCalledWith({
      order_id_wsh: 3, target_type_wsh: 'keeper', target_id_wsh: 4,
      content_wsh: '需核查服务', images_wsh: '/minio/complaints/proof.png',
    })
    resolveCreate({ code: 200, data: { id_wsh: 7, title_wsh: '寄养员投诉' } })
    await flushPromises()
    expect(wrapper.get('.issue-card').text()).toContain('寄养员投诉')
  })

  it('从我的投诉进入，换到没有寄养员的订单后只允许投诉本次服务', async () => {
    mocks.getComplaintTargets.mockResolvedValue({ code: 200, data: { orders_wsh: [
      { id_wsh: 3, keeper_id_wsh: 4 }, { id_wsh: 5 },
    ] } })
    mocks.createComplaint.mockResolvedValue({ code: 200, data: { id_wsh: 8 } })
    const wrapper = mount(Tickets, { global: globalOptions })
    await flushPromises()
    await wrapper.findAll('button').find(b => b.text() === '发起投诉').trigger('click')
    await flushPromises()
    await wrapper.get('#cp-order').setValue('3')
    await wrapper.get('#cp-target').setValue('keeper')
    await wrapper.get('#cp-order').setValue('5')
    expect(wrapper.find('option[value=keeper]').exists()).toBe(false)
    await wrapper.get('#cp-content').setValue('核查服务')
    await uploadPhoto(wrapper)
    await wrapper.get('#complaint-form').trigger('submit')
    expect(mocks.createComplaint).toHaveBeenCalledWith({
      order_id_wsh: 5, target_type_wsh: 'service',
      content_wsh: '核查服务', images_wsh: '/minio/complaints/proof.png',
    })
  })

  it('历史工单单独查阅，与同号投诉的留言互不混用', async () => {
    mocks.getMyTickets.mockResolvedValue({ code: 200, data: [{ id_wsh: 7, title_wsh: '旧工单' }] })
    mocks.getMyComplaints.mockResolvedValue({ code: 200, data: [{ id_wsh: 7, target_type_wsh: 'merchant' }] })
    mocks.getTicketMessages.mockResolvedValue({ code: 200, data: [{ id_wsh: 1, content_wsh: '旧留言' }] })
    const wrapper = mount(Tickets, { global: globalOptions })
    await flushPromises()
    expect(wrapper.get('.issue-card').text()).toContain('历史投诉')
    expect(wrapper.text()).not.toContain('旧工单')
    await wrapper.findAll('button').find(b => b.text().includes('历史工单')).trigger('click')
    await wrapper.get('.issue-card').trigger('click')
    await flushPromises()
    expect(wrapper.get('[role="dialog"]').text()).toContain('旧留言')
    expect(wrapper.find('textarea').exists()).toBe(false)
    expect(mocks.getComplaintMessages).not.toHaveBeenCalled()
  })

  it('旧订单链接只使用本人订单信息，忽略链接携带的对象', async () => {
    mocks.route.query = { orderId: '31', targetType: 'keeper', targetId: '99' }
    mocks.getOrder.mockResolvedValueOnce({ code: 200, data: {
      id_wsh: 31, owner_id_wsh: 7, merchant_id_wsh: 5, keeper_id_wsh: 9,
    } })
    const wrapper = mount(Tickets, { global: globalOptions })
    await flushPromises()
    expect(wrapper.get('#cp-order').element.value).toBe('31')
    expect(wrapper.get('#cp-target').element.value).toBe('service')
  })

  it('其他身份可查看的订单仍不能带入本人投诉', async () => {
    mocks.route.query = { orderId: '32' }
    mocks.getOrder.mockResolvedValueOnce({ code: 200, data: { id_wsh: 32, owner_id_wsh: 99 } })
    const wrapper = mount(Tickets, { global: globalOptions })
    await flushPromises()
    expect(wrapper.text()).toContain('订单归属')
    expect(wrapper.find('option[value="32"]').exists()).toBe(false)
  })

  it('从投诉通知进入，重试后只打开同号的投诉', async () => {
    mocks.route.query = { complaintId: '8' }
    mocks.getMyTickets.mockResolvedValue({ code: 200, data: [{ id_wsh: 8, title_wsh: '普通问题' }] })
    mocks.getMyComplaints.mockRejectedValueOnce(new Error('暂时不可用'))
      .mockResolvedValueOnce({ code: 200, data: [{ id_wsh: 8, title_wsh: '需要核查' }] })
    mocks.getComplaintMessages.mockResolvedValueOnce({ code: 200, data: [] })
    const wrapper = mount(Tickets, { global: globalOptions })
    await flushPromises()
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false)
    await wrapper.get('.inline-alert button').trigger('click')
    await flushPromises()
    expect(wrapper.get('[role="dialog"]').text()).toContain('需要核查')
    expect(mocks.getComplaintMessages).toHaveBeenCalledWith(8)
    expect(mocks.getTicketMessages).not.toHaveBeenCalled()
  })

  it('工单旧链接直接打开，投诉暂时不可用也能读取工单', async () => {
    mocks.route.query = { ticketId: '5' }
    mocks.getMyComplaints.mockRejectedValueOnce(new Error('暂时不可用'))
    mocks.getMyTickets.mockResolvedValue({ code: 200, data: [{ id_wsh: 5, title_wsh: '历史问题' }] })
    mocks.getTicketMessages.mockResolvedValue({ code: 200, data: [] })
    const wrapper = mount(Tickets, { global: globalOptions })
    await flushPromises()
    expect(wrapper.text()).toContain('暂时不可用')
    expect(wrapper.get('[role="dialog"]').text()).toContain('历史问题')
    expect(mocks.getTicketMessages).toHaveBeenCalledWith(5)
  })

  it('AI 页只保留对话与预约入口，不再提供手动生成报告', async () => {
    const wrapper = mount(AI, { global: globalOptions })
    await flushPromises()

    expect(wrapper.text()).toContain('照护助手')
    expect(wrapper.text()).toContain('智能预约')
    expect(wrapper.text()).not.toContain('宠物健康报告')
    expect(wrapper.findAll('button').some(button => button.text() === '照护建议')).toBe(false)
  })

  it('联系人加载失败可重试，默认联系人排在首位，删除后同步新默认联系人', async () => {
    const other = { id_wsh: 1, name_wsh: '甲', phone_wsh: '13800000001', is_default_wsh: 0 }
    mocks.getAddresses.mockRejectedValueOnce(new Error('联系人服务不可用')).mockResolvedValueOnce({
      code: 200,
      data: [
        other,
        { id_wsh: 2, name_wsh: '乙', phone_wsh: '13800000002', is_default_wsh: 1 },
      ],
    }).mockResolvedValueOnce({ code: 200, data: [{ ...other, is_default_wsh: 1 }] })
    mocks.deleteAddress.mockResolvedValueOnce({ code: 200 })
    const wrapper = mount(Addresses, { global: globalOptions })
    await flushPromises()

    expect(wrapper.text()).toContain('联系人服务不可用')
    await wrapper.findAll('button').find(button => button.text().includes('重新加载')).trigger('click')
    await flushPromises()

    const cards = wrapper.findAll('.address-card')
    expect(cards).toHaveLength(2)
    expect(cards[0].get('h2').text()).toBe('乙')
    expect(cards[0].text()).toContain('默认联系人')
    await cards[0].get('.text-danger').trigger('click')
    await wrapper.get('.btn-danger').trigger('click')
    await flushPromises()
    expect(mocks.deleteAddress).toHaveBeenCalledWith(2)
    expect(wrapper.get('.address-card.is-default h2').text()).toBe('甲')
  })

  it('添加和编辑只提交联系人和联系电话', async () => {
    const contact = { name_wsh: '甲', phone_wsh: '13800000001' }
    mocks.getAddresses.mockResolvedValueOnce({ code: 200, data: [] })
    mocks.createAddress.mockResolvedValueOnce({ code: 200, data: { ...contact, id_wsh: 1, is_default_wsh: 1 } })
    mocks.updateAddress.mockResolvedValueOnce({ code: 200 })
    const wrapper = mount(Addresses, { global: globalOptions })
    await flushPromises()
    await wrapper.findAll('button').find(button => button.text() === '添加联系人').trigger('click')
    expect(wrapper.findAll('form input')).toHaveLength(2)
    expect(wrapper.text()).not.toContain('地址')
    await wrapper.get('#address-name').setValue(contact.name_wsh)
    await wrapper.get('#address-phone').setValue(contact.phone_wsh)
    await wrapper.get('form').trigger('submit')
    await flushPromises()
    expect(mocks.createAddress).toHaveBeenCalledWith(contact)
    expect(wrapper.get('.address-card.is-default').text()).toContain(contact.phone_wsh)
    await wrapper.findAll('button').find(button => button.text() === '编辑').trigger('click')
    await wrapper.get('#address-name').setValue('乙')
    await wrapper.get('form').trigger('submit')
    await flushPromises()
    expect(mocks.updateAddress).toHaveBeenCalledWith(1, { ...contact, name_wsh: '乙' })
    expect(wrapper.get('.address-card.is-default h2').text()).toBe('乙')
  })
})
