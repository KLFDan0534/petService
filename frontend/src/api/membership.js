import request from '@/utils/request'

// 后台看会员套餐列表，下架的也能看到
export const getAdminMemberPlans = (params) => request.get('/membership/admin/plans', { params })

// 用户端能买的套餐，只返回在售的那些
export const getActiveMemberPlans = () => request.get('/membership/plans/active')

// 买会员：输入支付密码直接余额扣款并开通/续费，会员立刻生效（不再先建会员订单）
export const purchaseMembership = (data) => request.post('/membership/purchase', data)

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
