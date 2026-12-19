import request from '@/utils/request'

// 用户后台首页的统计信息
export async function getUserStatistics() {
  const res = await request.get('/api/statistics/user')
  return res.data
}

// 商家后台首页的经营数据，营业额、订单数这些
export async function getMerchantStatistics() {
  const res = await request.get('/api/statistics/merchant')
  return res.data
}

export async function getAdminStatistics() {
  const res = await request.get('/api/statistics/admin')
  return res.data
}
