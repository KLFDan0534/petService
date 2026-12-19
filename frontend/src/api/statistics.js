import request from '@/utils/request'

// 用户后台首页的统计信息
export const getUserStatistics = () => request.get('/statistics/user')

// 商家后台首页的经营数据，营业额、订单数这些
export const getMerchantStatistics = () => request.get('/statistics/merchant')
export const getAdminStatistics = () => request.get('/statistics/admin')
