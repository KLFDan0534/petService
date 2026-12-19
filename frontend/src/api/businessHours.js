import request from '@/utils/request'

export const getBusinessHours = (merchantId) => request.get(`/merchants/${merchantId}/hours`)

// 新增和修改共用一个接口：带 id 就是改那条，不带 id 就是新加
export const upsertBusinessHours = (merchantId, data) => request.post(`/merchants/${merchantId}/hours`, data)
export const deleteBusinessHour = (merchantId, id) => request.delete(`/merchants/${merchantId}/hours/${id}`)
