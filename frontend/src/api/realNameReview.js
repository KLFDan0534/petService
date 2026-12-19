import request from '@/utils/request'

// 后台实名审核列表，params 里可以按状态筛出待审的那批
export const getRealNameReviews = (params) => request.get('/admin/real-name-reviews', { params })
export const approveRealNameReview = (userId, data) =>
  request.post(`/admin/real-name-reviews/${userId}/approve`, data)

export const rejectRealNameReview = (userId, data) =>
  request.post(`/admin/real-name-reviews/${userId}/reject`, data)
