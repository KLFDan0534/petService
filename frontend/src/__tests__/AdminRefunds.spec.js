import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import AdminRefunds from '@/views/admin/AdminRefunds.vue'
import { useAppStore } from '@/stores/app'

const mocks = vi.hoisted(() => ({
  getRefundsPage: vi.fn(),
  approveRefund: vi.fn(),
  rejectRefund: vi.fn(),
}))

vi.mock('@/api/refund', () => ({
  getRefundsPage: mocks.getRefundsPage,
  approveRefund: mocks.approveRefund,
  rejectRefund: mocks.rejectRefund,
}))

const PENDING_ROW = {
  id_wsh: 21,
  order_id_wsh: 100,
  order_no_wsh: 'ORD-REFUND-21',
  amount_wsh: 128.5,
  reason_wsh: '宠物生病需要留院观察',
  merchant_reason_wsh: '宠物已入住并开始照护',
  status_wsh: 'pending',
  order_status_wsh: 'refunding',
  order_status_before_refund_wsh: 'received',
  created_at_wsh: '2026-12-29T10:00:00',
}

const APPROVED_ROW = {
  ...PENDING_ROW,
  id_wsh: 22,
  order_no_wsh: 'ORD-REFUND-22',
  status_wsh: 'approved',
  order_status_wsh: 'refunding',
}

const COMPLETED_ROW = {
  ...PENDING_ROW,
  id_wsh: 23,
  order_no_wsh: 'ORD-REFUND-23',
  status_wsh: 'completed',
  order_status_wsh: 'refunded',
}

function mountPage() {
  const pinia = createPinia()
  setActivePinia(pinia)
  const appStore = useAppStore(pinia)
  const addToast = vi.spyOn(appStore, 'addToast').mockImplementation(() => {})
  const wrapper = mount(AdminRefunds, { global: { plugins: [pinia] } })
  return { wrapper, addToast }
}

function buttonByText(wrapper, selector, text) {
  return wrapper.findAll(selector).find((item) => item.text().includes(text))
}

describe('管理员退款审核页', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.getRefundsPage.mockResolvedValue({
      code: 200,
      data: { list: [PENDING_ROW, APPROVED_ROW, COMPLETED_ROW], total: 3, page: 1 },
    })
  })

  it('只有通过和拒绝按钮，不再出现独立的完成退款按钮', async () => {
    const { wrapper } = mountPage()
    await flushPromises()

    const rows = wrapper.findAll('tbody tr')
    expect(rows[0].text()).toContain('通过')
    expect(rows[0].text()).toContain('拒绝')
    expect(rows[0].text()).not.toContain('完成退款')
    // 历史 approved 记录仍可通过「通过」完成退款
    expect(rows[1].text()).toContain('通过')
    expect(rows[1].text()).not.toContain('完成退款')
    expect(rows[2].findAll('button')).toHaveLength(0)
    expect(wrapper.text()).toContain('商家申诉理由')
    expect(wrapper.text()).toContain('宠物已入住并开始照护')
  })

  it('点击通过弹出二次确认，确认后调用 approve 接口并立即退款', async () => {
    mocks.approveRefund.mockResolvedValue({ code: 200 })
    const { wrapper, addToast } = mountPage()
    await flushPromises()

    const pendingRow = wrapper.findAll('tbody tr')[0]
    await buttonByText({ findAll: (sel) => pendingRow.findAll(sel) }, 'button', '通过').trigger('click')

    expect(wrapper.text()).toContain('通过并立即退款？')
    expect(wrapper.text()).toContain('无需再点「完成退款」')
    expect(mocks.approveRefund).not.toHaveBeenCalled()

    await buttonByText(wrapper, '.app-dialog__footer button', '确认通过并退款').trigger('click')
    await flushPromises()

    expect(mocks.approveRefund).toHaveBeenCalledWith(21)
    expect(addToast).toHaveBeenCalledWith('已通过并完成退款，金额已退回用户余额', 'success')
    expect(mocks.getRefundsPage).toHaveBeenCalledTimes(2)
  })

  it('历史 approved 记录点击通过后确认即可完成退款', async () => {
    mocks.approveRefund.mockResolvedValue({ code: 200 })
    const { wrapper, addToast } = mountPage()
    await flushPromises()

    const approvedRow = wrapper.findAll('tbody tr')[1]
    await buttonByText({ findAll: (sel) => approvedRow.findAll(sel) }, 'button', '通过').trigger('click')

    expect(wrapper.text()).toContain('确认完成这笔退款？')
    await buttonByText(wrapper, '.app-dialog__footer button', '确认退款').trigger('click')
    await flushPromises()

    expect(mocks.approveRefund).toHaveBeenCalledWith(22)
    expect(addToast).toHaveBeenCalledWith('退款完成，金额已退回用户余额', 'success')
  })
})
