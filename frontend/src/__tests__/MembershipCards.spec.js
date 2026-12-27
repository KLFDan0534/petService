import { mount } from '@vue/test-utils'
import { expect, it } from 'vitest'
import MemberIdentityCard from '@/components/membership/MemberIdentityCard.vue'
import MemberPlanCard from '@/components/membership/MemberPlanCard.vue'
import TierLight from '@/components/membership/TierLight.vue'
import { tierOf } from '@/domain/MembershipTier'

const plan = {
  id_wsh: 1,
  name_wsh: '相伴月卡',
  level_wsh: 1,
  price_wsh: 29,
  duration_days_wsh: 30,
  coupon_count_wsh: 1,
  coupon_amount_wsh: 5,
  coupon_threshold_wsh: 50,
}

const cardStubs = {
  RollingNumber: { props: ['value'], template: '<span>{{ value }}</span>' },
  TierEmblem: true,
}

it('套餐卡用边框与“已选”表达选中，不保留侧边轨和特色价放大', async () => {
  const wrapper = mount(MemberPlanCard, {
    props: { plan, featured: true, selected: true },
    global: { stubs: cardStubs },
  })

  expect(wrapper.attributes('role')).toBe('radio')
  expect(wrapper.attributes('aria-checked')).toBe('true')
  expect(wrapper.classes()).toContain('is-selected')
  expect(wrapper.get('.mp-selected').text()).toContain('已选')
  expect(wrapper.find('.mp-rail').exists()).toBe(false)
  expect(wrapper.find('.mp-price.is-featured').exists()).toBe(false)
  expect(wrapper.get('.mp-price').text()).toContain('¥29')

  await wrapper.trigger('keydown', { key: 'Enter' })
  expect(wrapper.emitted('select')).toHaveLength(1)

  await wrapper.get('.mp-cta').trigger('click')
  expect(wrapper.emitted('open')).toHaveLength(1)
  expect(wrapper.emitted('select')).toHaveLength(1)
})

it('身份卡不再渲染指针材质层、颗粒、水印或开通扫光', async () => {
  const wrapper = mount(MemberIdentityCard, {
    props: { membership: null },
    global: { stubs: cardStubs },
  })

  expect(wrapper.find('.mi-sweep').exists()).toBe(false)
  expect(wrapper.find('.mi-grain').exists()).toBe(false)
  expect(wrapper.find('.mi-watermark').exists()).toBe(false)
  expect(wrapper.element.onpointermove).toBeNull()
  expect(wrapper.element.onpointerleave).toBeNull()

  await wrapper.get('.mi-cta').trigger('click')
  expect(wrapper.emitted('browse')).toHaveLength(1)
})

it('身份卡预览仍可回到当前等级或打开套餐', async () => {
  const wrapper = mount(MemberIdentityCard, {
    props: { preview: { ...plan, id_wsh: 2, level_wsh: 2, name_wsh: '守护月卡' } },
    global: { stubs: cardStubs },
  })

  expect(wrapper.text()).toContain('预览 · GUARDIAN Lv2')
  await wrapper.get('.mi-cta').trigger('click')
  await wrapper.get('.mi-quiet').trigger('click')
  expect(wrapper.emitted('open-preview')).toHaveLength(1)
  expect(wrapper.emitted('clear-preview')).toHaveLength(1)
})

it('TierLight 只输出静态金属反光', () => {
  const wrapper = mount(TierLight, { props: { tier: tierOf(2) } })

  expect(wrapper.attributes('aria-hidden')).toBe('true')
  expect(wrapper.attributes('style')).toContain('--tl-high')
  expect(wrapper.element.children).toHaveLength(0)
})
