import { mount, flushPromises } from '@vue/test-utils'
import { expect, it, vi } from 'vitest'
import Membership from '@/views/user/Membership.vue'
import { createMembershipOrder, payMembershipOrder, getMyMembershipOrders } from '@/api/membership'

vi.mock('@/stores/app', () => ({ useAppStore: () => ({ addToast: vi.fn() }) }))
vi.mock('@/api/membership', () => ({
  getActiveMemberPlans: async () => ({ code: 200, data: [{ id_wsh: 1, name_wsh: '月卡', level_wsh: 1, price_wsh: 20 }] }),
  getMyMembership: async () => ({ code: 200 }), getMyMembershipOrders: vi.fn(),
  createMembershipOrder: vi.fn(), payMembershipOrder: vi.fn(), cancelMembershipOrder: vi.fn(),
}))

it.each([true, false])('会员支付必须输入六位密码，失败后复用订单（已有待付款 %s）', async pending => {
  const order = { order_no_wsh: 'M1', plan_id_wsh: 1, status_wsh: 'pending', amount_wsh: 20 }
  vi.clearAllMocks()
  getMyMembershipOrders.mockResolvedValue({ code: 200, data: pending ? [order] : [] })
  createMembershipOrder.mockResolvedValue({ code: 200, data: order })
  payMembershipOrder.mockResolvedValueOnce({ code: 400, message: '密码错误' }).mockResolvedValue({ code: 200 })
  const wrapper = mount(Membership, { global: { stubs: {
    AppDialog: { props: ['visible'], template: '<section v-if="visible"><slot/><slot name="footer"/></section>' },
    MemberPlanCard: { template: `<button class="open-plan" @click="$emit('open')"/>` },
    RollingNumber: true, MemberIdentityCard: true, TierEmblem: true, RouterLink: true,
  } } })
  await flushPromises()
  await wrapper.get(pending ? '.ms-pending-actions button' : '.open-plan').trigger('click')
  const input = wrapper.get('input[type=password]')
  for (const password of ['12','012345','987654']) {
    await input.setValue(password)
    await input.trigger('keydown.enter')
    await flushPromises()
    if (password === '12') expect(payMembershipOrder).not.toHaveBeenCalled()
    if (password === '012345') expect(input.element.value).toBe('')
  }
  expect(payMembershipOrder.mock.calls).toEqual([['M1','012345'], ['M1','987654']])
  expect(createMembershipOrder).toHaveBeenCalledTimes(pending ? 0 : 1)
  wrapper.unmount()
})
