import request from '@/utils/request'

/**
 * 公开服务列表（分页 / 筛选 / 排序 / 距离）。
 * 平台唯一的分页列表入口，替代已下线的 GET /api/services。
 */
export const getPublicServices = (params = {}) => request.get('/services/public', { params })
export const getServiceDetail = (id) => request.get(`/services/${id}/detail`)
export const getServiceComments = (id) => request.get(`/services/${id}/comments`)
export const createServiceComment = (id, data) => request.post(`/services/${id}/comments`, data)
export const isServiceCommentRated = (id, orderId) => request.get(`/services/${id}/comments/rated`, { params: { orderId } })
export const getMyServiceComments = () => request.get('/services/comments/mine')
export const getServicesByMerchant = (merchantId) => request.get(`/services/merchant/${merchantId}`)
export const getMerchantServices = (merchantId) => request.get(`/services/merchant/${merchantId}/manage`)
export const getServiceManageDetail = (id) => request.get(`/services/${id}/manage`)
export const createService = (data) => request.post('/services', data)
export const updateService = (id, data) => request.put(`/services/${id}`, data)
export const deleteService = (id) => request.delete(`/services/${id}`)
export const toggleServiceStatus = (id) => request.post(`/services/${id}/toggle-status`)

export function getServiceAvailability(serviceId, from, to, keeperId) {
  const params = { from, to }
  if (keeperId) params.keeperId = keeperId
  return request.get(`/services/${serviceId}/availability`, { params })
}
