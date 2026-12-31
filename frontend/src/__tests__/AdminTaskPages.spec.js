import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { routeLocationKey } from 'vue-router'
import AdminTickets from '@/views/admin/AdminTickets.vue'
import AdminDashboard from '@/views/admin/AdminDashboard.vue'
import AdminUsers from '@/views/admin/AdminUsers.vue'
import AdminMerchants from '@/views/admin/AdminMerchants.vue'
import AdminOrders from '@/views/admin/AdminOrders.vue'
import AdminCoupons from '@/views/admin/AdminCoupons.vue'
import AdminMemberPlans from '@/views/admin/AdminMemberPlans.vue'
import { useAppStore } from '@/stores/app'

/**
 * 管理端高频页面统一重构后的回归测试：
 * 覆盖分页与筛选回第一页、提交防重复、确认弹窗、失败状态与重试。
 */
const mocks = vi.hoisted(() => ({
  getTickets: vi.fn(),
  getTicketMessages: vi.fn(),
  getAdminStatistics: vi.fn(),
  getUsers: vi.fn(),
  updateUserStatus: vi.fn(),
  getMerchants: vi.fn(),
  approveMerchant: vi.fn(),
  rejectMerchant: vi.fn(),
  updateMerchantStatus: vi.fn(),
  deleteMerchant: vi.fn(),
  pageAdminOrders: vi.fn(),
  getOrder: vi.fn(),
  updateOrderStatus: vi.fn(),
  deleteOrder: vi.fn(),
  createCouponTemplate: vi.fn(),
  getCouponTemplates: vi.fn(),
  grantCouponToAll: vi.fn(),
  grantCouponToUser: vi.fn(),
  updateCouponTemplateStatus: vi.fn(),
  createMemberPlan: vi.fn(),
  deleteMemberPlan: vi.fn(),
  getAdminMemberPlans: vi.fn(),
  updateMemberPlan: vi.fn(),
  updateMemberPlanStatus: vi.fn(),
}))

vi.mock('@/api/ticket', () => ({ getTickets: mocks.getTickets, getTicketMessages: mocks.getTicketMessages }))
vi.mock('@/api/statistics', () => ({ getAdminStatistics: mocks.getAdminStatistics }))
vi.mock('@/api/admin', () => ({ getUsers: mocks.getUsers, updateUserStatus: mocks.updateUserStatus }))
vi.mock('@/api/merchant', () => ({
  getMerchants: mocks.getMerchants,
  approveMerchant: mocks.approveMerchant,
  rejectMerchant: mocks.rejectMerchant,
  updateMerchantStatus: mocks.updateMerchantStatus,
  deleteMerchant: mocks.deleteMerchant,
}))
vi.mock('@/api/order', () => ({
  pageAdminOrders: mocks.pageAdminOrders,
  getOrder: mocks.getOrder,
  updateOrderStatus: mocks.updateOrderStatus,
  deleteOrder: mocks.deleteOrder,
}))
vi.mock('@/api/coupon', () => ({
  createCouponTemplate: mocks.createCouponTemplate,
  getCouponTemplates: mocks.getCouponTemplates,
  grantCouponToAll: mocks.grantCouponToAll,
  grantCouponToUser: mocks.grantCouponToUser,
  updateCouponTemplateStatus: mocks.updateCouponTemplateStatus,
}))
vi.mock('@/api/membership', () => ({
  createMemberPlan: mocks.createMemberPlan,
  deleteMemberPlan: mocks.deleteMemberPlan,
  getAdminMemberPlans: mocks.getAdminMemberPlans,
  updateMemberPlan: mocks.updateMemberPlan,
  updateMemberPlanStatus: mocks.updateMemberPlanStatus,
}))

function mountPage(component) {
  const pinia = createPinia()
  setActivePinia(pinia)
  const appStore = useAppStore(pinia)
  const addToast = vi.spyOn(appStore, 'addToast').mockImplementation(() => {})
  const wrapper = mount(component, { global: { plugins: [pinia] } })
  return { wrapper, addToast }
}

function buttonByText(wrapper, selector, text) {
  const button = wrapper.findAll(selector).find(item => item.text().includes(text))
  expect(button, `找不到按钮：${text}`).toBeTruthy()
  return button
}

const ORDER = {
  id_wsh: 11,
  order_no_wsh: 'ORD-11',
  owner_name_wsh: '张三',
  service_name_wsh: '上门喂养',
  total_amount_wsh: 99,
  status_wsh: 'confirmed',
  created_at_wsh: '2026-01-01 10:00',
}

beforeEach(() => {
  vi.clearAllMocks()
})

describe('AdminTickets', () => {
  it('历史工单只读，保留原文、处理结果和留言', async () => {
    const row = { id_wsh: 7, user_id_wsh: 6, title_wsh: '历史咨询', content_wsh: '原始问题', result_wsh: '处理结论', status_wsh: 'pending' }
    mocks.getTickets.mockResolvedValue({ code: 200, data: { list: [row], total: 1 } })
    mocks.getTicketMessages.mockResolvedValue({ code: 200, data: [{ id_wsh: 1, user_id_wsh: 6, content_wsh: '补充说明', file_url_wsh: '/minio/archive.jpg' }] })
    const wrapper = mount(AdminTickets, { global: { plugins: [createPinia()], provide: { [routeLocationKey]: { query: {} } } } })
    await flushPromises()
    expect(wrapper.findAll('tbody button').map(b => b.text())).toEqual(['查看详情'])
    await wrapper.get('tbody button').trigger('click')
    await flushPromises()
    expect(mocks.getTicketMessages).toHaveBeenCalledWith(7)
    const detail = wrapper.get('[role="dialog"]')
    expect(detail.text()).toContain('原始问题')
    expect(detail.text()).toContain('处理结论')
    expect(detail.text()).toContain('补充说明')
    expect(detail.get('a').attributes('href')).toBe('/minio/archive.jpg')
    expect(detail.find('textarea').exists()).toBe(false)
    wrapper.unmount()
  })
})

describe('AdminDashboard', () => {
  it('加载失败显示错误态，重试成功后恢复数据', async () => {
    mocks.getAdminStatistics.mockRejectedValueOnce(new Error('network'))
    const { wrapper } = mountPage(AdminDashboard)
    await flushPromises()
    expect(wrapper.text()).toContain('统计数据加载失败')

    mocks.getAdminStatistics.mockResolvedValueOnce({
      code: 200,
      data: { total_users_wsh: 12, total_orders_wsh: 4, completed_orders_wsh: 1, total_revenue_wsh: 100 },
    })
    await wrapper.find('.dashboard-error button').trigger('click')
    await flushPromises()
    expect(wrapper.text()).not.toContain('统计数据加载失败')
    expect(wrapper.text()).toContain('12')
    expect(wrapper.text()).toContain('25%')
  })
})

describe('AdminUsers', () => {
  it('确认弹窗提交禁用，提交期间连点只发一次请求并刷新列表', async () => {
    mocks.getUsers.mockResolvedValue({
      code: 200,
      data: { list: [{ id_wsh: 1, username_wsh: 'alice', status_wsh: 1, roles_wsh: ['ROLE_ADMIN'] }], total: 1, page: 1 },
    })
    let resolveToggle
    mocks.updateUserStatus.mockReturnValue(new Promise(resolve => { resolveToggle = resolve }))

    const { wrapper } = mountPage(AdminUsers)
    await flushPromises()
    await wrapper.find('tbody tr button').trigger('click')
    expect(wrapper.text()).toContain('确认禁用')

    const confirm = buttonByText(wrapper, '.app-dialog__footer button', '确认禁用')
    await confirm.trigger('click')
    await confirm.trigger('click')
    expect(mocks.updateUserStatus).toHaveBeenCalledTimes(1)
    expect(mocks.updateUserStatus).toHaveBeenCalledWith(1, 0)

    resolveToggle({ code: 200 })
    await flushPromises()
    expect(mocks.getUsers).toHaveBeenCalledTimes(2)
  })
})

describe('AdminMerchants', () => {
  it('状态下拉先回退原值，确认后才提交并刷新', async () => {
    mocks.getMerchants.mockResolvedValue({
      code: 200,
      data: [{ id_wsh: 5, name_wsh: '宠乐', status_wsh: 0 }],
    })
    mocks.updateMerchantStatus.mockResolvedValue({ code: 200 })

    const { wrapper } = mountPage(AdminMerchants)
    await flushPromises()
    const select = wrapper.find('tbody select')
    await select.setValue('1')
    expect(select.element.value).toBe('0')
    expect(wrapper.text()).toContain('变更商家状态')

    await buttonByText(wrapper, '.app-dialog__footer button', '确认变更').trigger('click')
    await flushPromises()
    expect(mocks.updateMerchantStatus).toHaveBeenCalledWith(5, 1)
    expect(mocks.getMerchants).toHaveBeenCalledTimes(2)
  })

  it('通过按钮直接调用审核接口', async () => {
    mocks.getMerchants.mockResolvedValue({
      code: 200,
      data: [{ id_wsh: 5, name_wsh: '宠乐', status_wsh: 0 }],
    })
    mocks.approveMerchant.mockResolvedValue({ code: 200 })

    const { wrapper } = mountPage(AdminMerchants)
    await flushPromises()
    await buttonByText(wrapper, 'tbody button', '通过').trigger('click')
    await flushPromises()
    expect(mocks.approveMerchant).toHaveBeenCalledWith(5)
  })
})

describe('AdminOrders', () => {
  it('页码切换带当前条件请求，查询回第一页，Tab 切换回第一页', async () => {
    mocks.pageAdminOrders.mockResolvedValue({ code: 200, data: { list: [ORDER], total: 45, page: 1 } })

    const { wrapper } = mountPage(AdminOrders)
    await flushPromises()
    expect(mocks.pageAdminOrders).toHaveBeenLastCalledWith({ page: 1, size: 20 })

    await buttonByText(wrapper, '.pagination-bar__pages button', '2').trigger('click')
    await flushPromises()
    expect(mocks.pageAdminOrders).toHaveBeenLastCalledWith({ page: 2, size: 20 })

    await wrapper.find('.order-keyword').setValue('ORD-11')
    await buttonByText(wrapper, '.order-filters button', '查询').trigger('click')
    await flushPromises()
    expect(mocks.pageAdminOrders).toHaveBeenLastCalledWith({ page: 1, size: 20, keyword: 'ORD-11' })

    await buttonByText(wrapper, '.order-tabs button', '已支付').trigger('click')
    await flushPromises()
    expect(mocks.pageAdminOrders).toHaveBeenLastCalledWith({ page: 1, size: 20, keyword: 'ORD-11', status: 'paid' })
  })

  it('状态下拉只允许当前状态与下一步，修改成功只更新本地行', async () => {
    mocks.pageAdminOrders.mockResolvedValue({ code: 200, data: { list: [ORDER], total: 1, page: 1 } })
    mocks.updateOrderStatus.mockResolvedValue({ code: 200 })

    const { wrapper } = mountPage(AdminOrders)
    await flushPromises()
    const select = wrapper.find('.order-status-select')
    expect(select.findAll('option').map(option => option.element.value)).toEqual(['confirmed', 'received'])

    await select.setValue('received')
    await flushPromises()
    expect(mocks.updateOrderStatus).toHaveBeenCalledWith(11, { status_wsh: 'received' })
    expect(wrapper.text()).toContain('已接收')
    expect(mocks.pageAdminOrders).toHaveBeenCalledTimes(1)
  })

  it('末页最后一条删除后回到上一页重新查询', async () => {
    mocks.pageAdminOrders
      .mockResolvedValueOnce({ code: 200, data: { list: [ORDER], total: 21, page: 1 } })
      .mockResolvedValueOnce({ code: 200, data: { list: [ORDER], total: 21, page: 2 } })
      .mockResolvedValue({ code: 200, data: { list: [], total: 20, page: 1 } })
    mocks.deleteOrder.mockResolvedValue({ code: 200 })

    const { wrapper } = mountPage(AdminOrders)
    await flushPromises()
    expect(mocks.pageAdminOrders).toHaveBeenLastCalledWith({ page: 1, size: 20 })

    await buttonByText(wrapper, '.pagination-bar__pages button', '2').trigger('click')
    await flushPromises()
    expect(mocks.pageAdminOrders).toHaveBeenLastCalledWith({ page: 2, size: 20 })

    await buttonByText(wrapper, 'tbody button', '删除').trigger('click')
    await buttonByText(wrapper, '.app-dialog__footer button', '确认删除').trigger('click')
    await flushPromises()
    expect(mocks.deleteOrder).toHaveBeenCalledWith(11)
    expect(mocks.pageAdminOrders).toHaveBeenLastCalledWith({ page: 1, size: 20 })
  })
})

describe('AdminCoupons', () => {
  const TEMPLATE = {
    id_wsh: 1,
    name_wsh: '新人券',
    scope_type_wsh: 'platform',
    threshold_amount_wsh: 100,
    discount_amount_wsh: 10,
    total_quantity_wsh: 0,
    issued_quantity_wsh: 3,
    valid_from_wsh: '2026-01-01T00:00:00',
    valid_to_wsh: '2026-02-01T00:00:00',
    status_wsh: 1,
  }

  it('启停只更新本地行，不重新拉取整表', async () => {
    mocks.getCouponTemplates.mockResolvedValue({ code: 200, data: [TEMPLATE] })
    mocks.updateCouponTemplateStatus.mockResolvedValue({ code: 200 })

    const { wrapper } = mountPage(AdminCoupons)
    await flushPromises()
    await buttonByText(wrapper, 'tbody button', '停用').trigger('click')
    await flushPromises()
    expect(mocks.updateCouponTemplateStatus).toHaveBeenCalledWith(1, 0)
    expect(mocks.getCouponTemplates).toHaveBeenCalledTimes(1)
    expect(buttonByText(wrapper, 'tbody button', '启用')).toBeTruthy()
  })

  it('新建表单校验失败不提交，补全后提交并刷新', async () => {
    mocks.getCouponTemplates.mockResolvedValue({ code: 200, data: [] })
    mocks.createCouponTemplate.mockResolvedValue({ code: 200 })
    const { wrapper, addToast } = mountPage(AdminCoupons)
    await flushPromises()

    await buttonByText(wrapper, '.page-header button', '新建优惠券').trigger('click')
    await buttonByText(wrapper, '.app-dialog__footer button', '保存').trigger('click')
    expect(addToast).toHaveBeenCalledWith('请填写优惠券名称', 'warning')
    expect(mocks.createCouponTemplate).not.toHaveBeenCalled()

    await wrapper.find('.app-dialog input[maxlength="100"]').setValue('新人券')
    await buttonByText(wrapper, '.app-dialog__footer button', '保存').trigger('click')
    await flushPromises()
    expect(mocks.createCouponTemplate).toHaveBeenCalledTimes(1)
    expect(mocks.createCouponTemplate.mock.calls[0][0]).toMatchObject({
      name_wsh: '新人券',
      threshold_amount_wsh: 100,
      discount_amount_wsh: 10,
      scope_type_wsh: 'platform',
    })
    expect(mocks.getCouponTemplates).toHaveBeenCalledTimes(2)
  })
})

describe('AdminMemberPlans', () => {
  const PLAN = {
    id_wsh: 3,
    code_wsh: 'GOLD_MONTH',
    name_wsh: '月度黄金会员',
    level_wsh: 2,
    price_wsh: 29.9,
    duration_days_wsh: 30,
    coupon_template_id_wsh: 9,
    coupon_count_wsh: 1,
    coupon_threshold_wsh: 100,
    coupon_amount_wsh: 10,
    status_wsh: 1,
    updated_at_wsh: '2026-01-01T10:00:00',
  }

  it('删除走统一确认弹窗，后端拒绝时原样提示', async () => {
    mocks.getAdminMemberPlans.mockResolvedValue({ code: 200, data: [PLAN] })
    mocks.getCouponTemplates.mockResolvedValue({ code: 200, data: [] })
    mocks.deleteMemberPlan.mockResolvedValue({ code: 500, message: '已有会员引用，无法删除' })

    const { wrapper, addToast } = mountPage(AdminMemberPlans)
    await flushPromises()
    expect(wrapper.text()).toContain('GOLD_MONTH')

    await buttonByText(wrapper, 'tbody button', '删除').trigger('click')
    expect(wrapper.text()).toContain('已有会员引用时后端会拒绝删除')
    await buttonByText(wrapper, '.app-dialog__footer button', '确认删除').trigger('click')
    await flushPromises()
    expect(mocks.deleteMemberPlan).toHaveBeenCalledWith(3)
    expect(addToast).toHaveBeenCalledWith('已有会员引用，无法删除', 'error')
  })

  it('启停只更新本地状态徽章', async () => {
    mocks.getAdminMemberPlans.mockResolvedValue({ code: 200, data: [PLAN] })
    mocks.getCouponTemplates.mockResolvedValue({ code: 200, data: [] })
    mocks.updateMemberPlanStatus.mockResolvedValue({ code: 200 })

    const { wrapper } = mountPage(AdminMemberPlans)
    await flushPromises()
    await buttonByText(wrapper, 'tbody button', '停用').trigger('click')
    await flushPromises()
    expect(mocks.updateMemberPlanStatus).toHaveBeenCalledWith(3, 0)
    expect(mocks.getAdminMemberPlans).toHaveBeenCalledTimes(1)
    expect(buttonByText(wrapper, 'tbody button', '启用')).toBeTruthy()
  })
})
