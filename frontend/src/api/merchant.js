import request from '@/utils/request'

// 商家列表，用户端首页和搜索页都读它
export const getMerchants = () => request.get('/merchants')
export const getMerchant = (id) => request.get(`/merchants/${id}`)

// 我自己经营的那家店，商家后台进来先拉这个
export const getMyMerchant = () => request.get('/merchants/my')

// 按位置找附近门店，带上经纬度才算得出距离
export const getNearbyMerchants = (params) => request.get('/merchants/nearby', { params })

// 提交开店申请，审核通过前用户是搜不到的
export const createMerchant = (data) => request.post('/merchants', data)
export const updateMerchant = (id, data) => request.put(`/merchants/${id}`, data)
export const deleteMerchant = (id) => request.delete(`/merchants/${id}`)

// 平台审核通过，通过后这家店才对外营业
export const approveMerchant = (id) => request.post(`/merchants/${id}/approve`, {})
export const rejectMerchant = (id) => request.post(`/merchants/${id}/reject`, {})

// 改营业状态，停业后前台不再派单
export const updateMerchantStatus = (id, status) => request.put(`/merchants/${id}/status`, { status_wsh: status })

// 切换自动营业、手动开店或手动停业
export const updateMerchantStoreMode = (id, storeMode) =>
  request.patch(`/merchants/${id}/store-mode`, { store_mode_wsh: storeMode })
