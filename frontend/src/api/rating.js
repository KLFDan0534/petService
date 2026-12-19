import request from '@/utils/request'

// 我给出的评价，用户中心里看自己写过啥
export const getMyRatings = () => request.get('/ratings/my')
export const getMyRatingsByOrder = (orderId) => request.get('/ratings/my', { params: { orderId } })
export const getRatings = (params) => request.get('/ratings', { params })

// 给这单打分，星星加文字，提交后算进商家的评分
export const createRating = (data) => request.post('/ratings', data)

// 商家回一句，用户能在评价下面看到
export const replyToRating = (id, reply) => request.put(`/ratings/${id}/reply`, { reply_wsh: reply })

// 晒单评价，跟评分是两套东西，这里带图和长文字
export const getReviews = (params) => request.get('/reviews', { params })
export const createReview = (data) => request.post('/reviews', data)

// 审核通过，通过了才会显示在商家页面上
export const approveReview = (id) => request.post(`/reviews/${id}/approve`, {})
export const rejectReview = (id) => request.post(`/reviews/${id}/reject`, {})
