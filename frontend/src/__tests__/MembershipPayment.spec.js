import { mount, flushPromises } from '@vue/test-utils'
import { expect, it, vi } from 'vitest'
import Membership from '@/views/user/Membership.vue'
import { getMyMembership, purchaseMembership } from '@/api/membership'

vi.mock('@/stores/app', () => ({ useAppStore: () => ({ addToast: vi.fn() }) }))
vi.mock('@/api/membership', () => ({
  getActiveMemberPlans: async () => ({ code: 200, data: [{ id_wsh: 1, name_wsh: '月卡', level_wsh: 1, price_wsh: 20 }] }),
  getMyMembership: vi.fn(),
  purchaseMembership: vi.fn(),
}))

function mountPage() {
  return mount(Membership, { global: { stubs: {
    AppDialog: { props: ['visible'], template: '<section v-if="visible"><slot/><slot name="footer"/></section>' },
    MemberPlanCard: { template: `<button class="open-plan" @click="$emit('open')"/>` },
    RollingNumber: true, MemberIdentityCard: true, TierEmblem: true, RouterLink: true,
  } } })
}

it('会员开通输入六位密码后直接扣款开通，失败可重试', async () => {
  vi.clearAllMocks()
  getMyMembership.mockResolvedValue({ code: 200, data: null })
  purchaseMembership.mockResolvedValueOnce({ code: 400, message: '支付密码错误' }).mockResolvedValue({ code: 200 })

  const wrapper = mountPage()
  await flushPromises()
  await wrapper.get('.open-plan').trigger('click')
  const input = wrapper.get('input[type=password]')
  for (const password of ['12', '012345', '987654']) {
    await input.setValue(password)
    await input.trigger('keydown.enter')
    await flushPromises()
    if (password === '12') expect(purchaseMembership).not.toHaveBeenCalled()
    if (password === '012345') expect(input.element.value).toBe('')
  }

  expect(purchaseMembership).toHaveBeenCalledTimes(2)
  const [first, second] = purchaseMembership.mock.calls.map(call => call[0])
  expect(first).toMatchObject({ plan_id_wsh: 1, payment_password_wsh: '012345' })
  expect(second).toMatchObject({ plan_id_wsh: 1, payment_password_wsh: '987654' })
  expect(first.request_id_wsh).toMatch(/^member-1-/)
  expect(wrapper.text()).toContain('知道了')
  wrapper.unmount()
})
