import request from '@/utils/request'

// 后台看会员套餐列表，下架的也能看到
export const getAdminMemberPlans = (params) => request.get('/membership/admin/plans', { params })

// 用户端能买的套餐，只返回在售的那些
export const getActiveMemberPlans = () => request.get('/membership/plans/active')

// 买会员，先出一笔待付款的会员订单
export const createMembershipOrder = (data) => request.post('/membership/orders', data)

// 我买过的会员记录，含没付款和已过期的
export const getMyMembershipOrders = () => request.get('/membership/orders')

// 付这笔会员订单的钱，付完会员立刻生效
export const payMembershipOrder = (orderNo, payment_password_wsh) => request.post(`/membership/orders/${orderNo}/pay`, { payment_password_wsh })
export const cancelMembershipOrder = (orderNo) => request.post(`/membership/orders/${orderNo}/cancel`)

// 后台的会员订单列表，可按用户和时间筛
export const getAdminMembershipOrders = (params) => request.get('/membership/orders/admin/list', { params })

// 后台手工标记成已付款，线下转账收不到回执时用
export const confirmMembershipOrderPaid = (orderNo) => request.post(`/membership/orders/admin/${orderNo}/pay`)

// 看我现在是什么等级会员、什么时候到期
export const getMyMembership = () => request.get('/membership/me')
export const getAdminMembershipUsers = (params) => request.get('/membership/admin/users', { params })
export const expireMembershipsForAdmin = () => request.post('/membership/admin/users/expire')
export const createMemberPlan = (data) => request.post('/membership/admin/plans', data)
export const updateMemberPlan = (id, data) => request.put(`/membership/admin/plans/${id}`, data)

// 改套餐上下架状态，下架后用户就买不到了
export const updateMemberPlanStatus = (id, status) =>
  request.post(`/membership/admin/plans/${id}/status`, { status_wsh: status })

export const deleteMemberPlan = (id) => request.delete(`/membership/admin/plans/${id}`)
