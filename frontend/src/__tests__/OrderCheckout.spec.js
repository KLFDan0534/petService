import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import Payments from '@/views/user/Payments.vue'
import Agent from '@/views/user/Agent.vue'

const api = vi.hoisted(() => ({
  push: vi.fn(), addToast: vi.fn(), getPayments: vi.fn(), getPaymentByOrder: vi.fn(),
  createPayment: vi.fn(), executePayment: vi.fn(), getOrderDetail: vi.fn(),
  agentChatStream: vi.fn(), confirmBooking: vi.fn(), changeBookingCoupon: vi.fn(),
}))
vi.mock('vue-router', () => ({ useRoute: () => ({ query: { orderId: '5' } }), useRouter: () => api }))
vi.mock('@/stores/app', () => ({ useAppStore: () => api }))
vi.mock('@/api/orderDetail', () => api)
vi.mock('@/api/payment', () => api)
vi.mock('@/api/agent', () => api)
const options = { global: { stubs: { RouterLink: true, EmptyState: true } } }
const payment = { order_no_wsh: 'A5', amount_wsh: 30, method_wsh: 'balance', status_wsh: 'pending', pay_no_wsh: 'P5' }

describe('预约与本人付款', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    api.getPayments.mockResolvedValue({ code: 200, data: [] })
    api.getOrderDetail.mockResolvedValue({ code: 200, data: {
      id_wsh: 5, order_no_wsh: 'A5', status_wsh: 'pending', final_amount_wsh: 30,
    } })
    api.createPayment.mockResolvedValue({ code: 200, data: payment })
  })

  it('打开订单不会扣款，输入完整密码并主动提交才支付，错误后清空', async () => {
    const view = mount(Payments, options)
    await flushPromises()
    const password = view.get('input[type=password]')
    await password.setValue('123')
    await view.get('form').trigger('submit')
    expect(api.createPayment).not.toHaveBeenCalled()
    expect(api.executePayment).not.toHaveBeenCalled()
    api.executePayment.mockResolvedValue({ code: 400, message: '支付密码错误' })
    await password.setValue('012345')
    await view.get('form').trigger('submit')
    await flushPromises()
    expect(api.executePayment).toHaveBeenCalledWith({ pay_no_wsh: 'P5', payment_password_wsh: '012345' })
    expect(password.element.value).toBe('')
    expect(view.text()).toContain('支付密码错误')
  })

  it('支付单金额变化时禁止付款', async () => {
    api.createPayment.mockResolvedValue({ code: 200, data: { ...payment, amount_wsh: 40 } })
    const view = mount(Payments, options)
    await flushPromises()
    await view.get('input[type=password]').setValue('012345')
    await view.get('form').trigger('submit')
    await flushPromises()
    expect(api.executePayment).not.toHaveBeenCalled()
    expect(view.text()).toContain('支付信息已变化')
  })

  it('换券只更新报价，确认只提交一次，随后跳转支付中心', async () => {
    const card = { token_wsh: 'draft', pet_wsh: '小白', service_wsh: '洗澡', merchant_wsh: '小店', coupons_wsh: [{ id_wsh: 7, name_wsh: '满减' }],
      quote_wsh: { total_amount_wsh: 30, final_amount_wsh: 30 } }
    api.agentChatStream.mockImplementation(async (_, { onEvent }) => {
      onEvent('booking', card)
      onEvent('done', { reply_wsh: '请确认' })
    })
    api.changeBookingCoupon.mockResolvedValue({ ...card, token_wsh: 'new', coupon_id_wsh: 7,
      quote_wsh: { total_amount_wsh: 30, final_amount_wsh: 25, coupon_discount_wsh: 5 } })
    api.confirmBooking.mockResolvedValue(5)
    const view = mount(Agent, options)
    await view.get('textarea').setValue('预约洗澡')
    await view.get('form.ag-input').trigger('submit')
    await flushPromises()
    await view.get('select').setValue('7')
    await flushPromises()
    expect(api.changeBookingCoupon).toHaveBeenCalledWith('draft', 7)
    expect(view.text()).toContain('25.00')
    expect(api.confirmBooking).not.toHaveBeenCalled()
    await view.get('input[maxlength="50"]').setValue('陈先生')
    await view.get('input[type=tel]').setValue('13800000000')
    const form = view.get('form.ag-booking')
    await Promise.all([form.trigger('submit'), form.trigger('submit')])
    await flushPromises()
    expect(api.confirmBooking).toHaveBeenCalledTimes(1)
    expect(api.confirmBooking).toHaveBeenCalledWith('new', '陈先生', '13800000000')
    expect(api.push).toHaveBeenCalledWith({ name: 'Payments', query: { orderId: 5 } })
    expect(api.executePayment).not.toHaveBeenCalled()
    expect(api.createPayment).not.toHaveBeenCalled()
  })
})
