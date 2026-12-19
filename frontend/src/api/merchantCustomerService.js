import request from '@/utils/request'

// 用户申请当某商家的客服，提交后进待审核队列，这时还不能接待
export const applyMerchantCustomerService = (data) => request.post('/merchant-customer-service/applications', data)
export const getMyCustomerServiceApplications = () => request.get('/merchant-customer-service/applications/me')

// 商家后台拉待审的申请；这步只是看列表，通过/拒绝要调下面两个接口
export const getPendingCustomerServiceApplications = () =>
  request.get('/merchant-customer-service/merchant/applications/pending')

export const getMerchantCustomerServiceStaff = () => request.get('/merchant-customer-service/merchant/staff')

// 审核通过后人直接进商家客服名单；拒绝走下面的 reject，两个接口别混着用
export function approveCustomerServiceApplication(id, reviewNote = '') {
  return request.post(`/merchant-customer-service/merchant/applications/${id}/approve`, {
    review_note_wsh: reviewNote,
  })
}

export function rejectCustomerServiceApplication(id, reviewNote = '') {
  return request.post(`/merchant-customer-service/merchant/applications/${id}/reject`, {
    review_note_wsh: reviewNote,
  })
}
