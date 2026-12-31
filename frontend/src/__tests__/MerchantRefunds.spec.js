import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import MerchantRefunds from '@/views/merchant/MerchantRefunds.vue'
import { useAppStore } from '@/stores/app'

const mocks = vi.hoisted(() => ({
  getMerchantRefunds: vi.fn(),
  submitMerchantRejectReason: vi.fn(),
  push: vi.fn(),
}))

vi.mock('@/api/refund', () => ({
  getMerchantRefunds: mocks.getMerchantRefunds,
  submitMerchantRejectReason: mocks.submitMerchantRejectReason,
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: mocks.push }),
}))

const PENDING_ROW = {
  id_wsh: 21,
  order_id_wsh: 100,
  order_no_wsh: 'ORD-REFUND-21',
  amount_wsh: 128.5,
  reason_wsh: '宠物生病需要留院观察',
  reject_reason_wsh: null,
  merchant_reason_wsh: null,
  status_wsh: 'pending',
  order_status_wsh: 'refunding',
  order_status_before_refund_wsh: 'received',
  created_at_wsh: '2026-12-29T10:00:00',
}

const COMPLETED_ROW = {
  ...PENDING_ROW,
  id_wsh: 22,
  order_no_wsh: 'ORD-REFUND-22',
  status_wsh: 'completed',
  order_status_wsh: 'refunded',
  order_status_before_refund_wsh: 'paid',
  reason_wsh: '行程有变',
}

function mountPage() {
  const pinia = createPinia()
  setActivePinia(pinia)
  const appStore = useAppStore(pinia)
  const addToast = vi.spyOn(appStore, 'addToast').mockImplementation(() => {})
  const wrapper = mount(MerchantRefunds, { global: { plugins: [pinia] } })
  return { wrapper, addToast }
}

function buttonByText(wrapper, selector, text) {
  return wrapper.findAll(selector).find((item) => item.text().includes(text))
}

describe('商家退款处理页', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.getMerchantRefunds.mockResolvedValue({ code: 200, data: [PENDING_ROW, COMPLETED_ROW] })
  })

  it('展示用户退款原因、当前订单状态与退款状态，已直接退款的订单不再显示申诉按钮', async () => {
    const { wrapper } = mountPage()
    await flushPromises()

    const text = wrapper.text()
    expect(text).toContain('ORD-REFUND-21')
    expect(text).toContain('宠物生病需要留院观察')
    expect(text).toContain('退款中')
    expect(text).toContain('已退款')
    expect(text).toContain('待审核')
    expect(buttonByText(wrapper, 'tbody button', '提交申诉')).toBeTruthy()
    // 已完成（未送达门店直接退款）的订单只保留查看订单
    const completedRow = wrapper.findAll('tbody tr')[1]
    expect(completedRow.text()).not.toContain('提交申诉')
  })

  it('商家填写申诉理由并提交，调用接口后提示成功并刷新列表', async () => {
    mocks.submitMerchantRejectReason.mockResolvedValue({ code: 200 })
    const { wrapper, addToast } = mountPage()
    await flushPromises()

    await buttonByText(wrapper, 'tbody button', '提交申诉').trigger('click')
    expect(wrapper.text()).toContain('用户退款原因')

    const textarea = wrapper.find('#merchant-reject-reason')
    await textarea.setValue('宠物已到店并完成交接，已产生实际照护服务')
    await buttonByText(wrapper, '.app-dialog__footer button', '提交申诉').trigger('click')
    await flushPromises()

    expect(mocks.submitMerchantRejectReason).toHaveBeenCalledWith(
      21,
      '宠物已到店并完成交接，已产生实际照护服务',
    )
    expect(addToast).toHaveBeenCalledWith('申诉理由已提交，等待平台管理员审核', 'success')
    expect(mocks.getMerchantRefunds).toHaveBeenCalledTimes(2)
  })

  it('申诉理由为空或过短时不允许提交', async () => {
    const { wrapper } = mountPage()
    await flushPromises()

    await buttonByText(wrapper, 'tbody button', '提交申诉').trigger('click')
    const submit = buttonByText(wrapper, '.app-dialog__footer button', '提交申诉')
    expect(submit.attributes('disabled')).toBeDefined()

    await wrapper.find('#merchant-reject-reason').setValue('a')
    expect(submit.attributes('disabled')).toBeDefined()

    await wrapper.find('#merchant-reject-reason').setValue('已入住')
    expect(submit.attributes('disabled')).toBeUndefined()
  })
})
