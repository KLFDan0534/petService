import request from '@/utils/request'

export const getMyRefunds = () => request.get('/refunds')

// 商家后台：查看本店订单的退款申请与用户原因
export const getMerchantRefunds = () => request.get('/refunds/merchant')

// 商家后台：提交退款申诉理由，供平台管理员审核时查看（不直接改变退款状态）
export const submitMerchantRejectReason = (id, reason) => request.post(`/refunds/${id}/merchant-reject`, { merchant_reason_wsh: reason })

// 分页版：后台退款审核列表用。原 /all 是全量返回
export const getRefundsPage = (params = {}) => request.get('/refunds/all/page', { params })
export const createRefund = (data) => request.post('/refunds', data)

// 管理员审核通过并立即完成退款：确认后同一事务内转账，退款单直接 completed
export const approveRefund = (id) => request.post(`/refunds/${id}/approve`, {})

// 驳回必须写原因：用户只能从站内信看到这次驳回，没有理由等于没有解释
export const rejectRefund = (id, reason) => request.post(`/refunds/${id}/reject`, { reject_reason_wsh: reason })
