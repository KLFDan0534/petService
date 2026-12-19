import request from '@/utils/request'

export const getCouponTemplates = () => request.get('/coupons/templates')

// 用户能领的券，券中心列表就是它
export const getActiveCouponTemplates = () => request.get('/coupons/templates/active')
export const createCouponTemplate = (data) => request.post('/coupons/templates', data)
export const updateCouponTemplateStatus = (id, status) =>
  request.post(`/coupons/templates/${id}/status`, { status_wsh: status })

// 定向发券，客服安抚用户时常用
export const grantCouponToUser = (id, data) => request.post(`/coupons/templates/${id}/grant`, data)
export const grantCouponToAll = (id, data) => request.post(`/coupons/templates/${id}/grant-all`, data)

// 用户自己点"领取"，领完进我的券包
export const claimCoupon = (id) => request.post(`/coupons/templates/${id}/claim`, {})

// 我券包里所有的券，用过没过期都列出来
export const getMyCoupons = () => request.get('/coupons/my')
export const getAvailableCoupons = (params) => request.get('/coupons/available', { params })
