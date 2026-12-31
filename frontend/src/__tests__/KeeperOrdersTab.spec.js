import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import KeeperOrdersTab from '@/components/keeper/KeeperOrdersTab.vue'

vi.mock('@/composables/useAmapLocation', () => ({
  getCurrentAddress: vi.fn(() => Promise.resolve({ latitude_wsh: 31.2, longitude_wsh: 121.4, address_wsh: '当前位置' })),
}))
vi.mock('@/components/common/AppDialog.vue', () => ({
  // 真实 AppDialog 只在 visible 时渲染插槽；桩必须一致，否则会去读 null 的弹窗数据
  default: {
    name: 'AppDialog',
    props: ['visible'],
    template: '<div v-if="visible"><slot /><slot name="footer" /></div>',
  },
}))

const assignedOrder = {
  id_wsh: 2,
  order_no_wsh: 'ORD-MINE-2',
  status_wsh: 'paid',
  keeper_id_wsh: 9,
  service_name_wsh: '标准寄养',
  pet_name_wsh: '豆豆',
  start_date_wsh: '2026-11-04',
  end_date_wsh: '2026-11-05',
}

function mountTab(props) {
  return mount(KeeperOrdersTab, {
    props: { nowMs: Date.now(), ...props },
  })
}

describe('KeeperOrdersTab 列表状态', () => {
  it('没有订单时给出空态提示', () => {
    const wrapper = mountTab({ activeOrders: [] })
    expect(wrapper.text()).toContain('当前分类暂无订单')
  })

  it('已支付订单只提供「拒单」，不出现抢单按钮', () => {
    const wrapper = mountTab({ activeOrders: [assignedOrder] })
    const texts = wrapper.findAll('button').map(button => button.text())
    expect(texts).toContain('拒单')
    expect(texts).not.toContain('抢单')
  })
})

describe('KeeperOrdersTab 订单上下文操作', () => {
  it('我的订单按卡片渲染 order-extra 插槽，供页面注入发动态/聊天', () => {
    const wrapper = mount(KeeperOrdersTab, {
      props: { nowMs: Date.now(), activeOrders: [assignedOrder] },
      slots: {
        'order-extra': '<template #order-extra="{ order }"><button class="t-extra">{{ order.order_no_wsh }}</button></template>',
      },
    })
    expect(wrapper.get('.t-extra').text()).toBe('ORD-MINE-2')
  })
})

const inProgressOrder = {
  ...assignedOrder,
  id_wsh: 3,
  order_no_wsh: 'ORD-STAY-3',
  status_wsh: 'in_progress',
}

describe('KeeperOrdersTab 确认接走', () => {
  it('服务中订单的按钮是「确认接走」，不再是「完成订单」', () => {
    const wrapper = mountTab({ activeOrders: [inProgressOrder] })
    const texts = wrapper.findAll('button').map(button => button.text())
    expect(texts).toContain('确认接走')
    expect(texts).not.toContain('完成订单')
  })

  it('格式不合法（非 4 位数字）不发请求', async () => {
    const wrapper = mountTab({ activeOrders: [inProgressOrder] })
    await wrapper.findAll('button').find(b => b.text() === '确认接走').trigger('click')

    const input = wrapper.find('[data-testid="pickup-code-input"]')
    await input.setValue('42')
    const submit = wrapper.findAll('button').filter(b => b.text() === '确认接走').at(-1)
    await submit.trigger('click')

    expect(wrapper.emitted('checkout')).toBeFalsy()
  })

  it('4 位码（含前导 0）原样提交，并区分送达码', async () => {
    const wrapper = mountTab({ activeOrders: [inProgressOrder] })
    await wrapper.findAll('button').find(b => b.text() === '确认接走').trigger('click')

    await wrapper.find('[data-testid="pickup-code-input"]').setValue('0007')
    const submit = wrapper.findAll('button').filter(b => b.text() === '确认接走').at(-1)
    await submit.trigger('click')

    const emitted = wrapper.emitted('checkout')
    expect(emitted).toBeTruthy()
    expect(emitted[0][0]).toEqual({ order_no_wsh: 'ORD-STAY-3', pickup_code_wsh: '0007' })
  })
})
