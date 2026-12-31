import request from '@/utils/request'

// 晒单评价 / 举报内容审核，跟评分是两套东西，这里带图和长文字
export const getReviews = (params) => request.get('/reviews', { params })

// 审核通过，通过了才会显示在商家页面上
export const approveReview = (id) => request.post(`/reviews/${id}/approve`, {})
export const rejectReview = (id) => request.post(`/reviews/${id}/reject`, {})
