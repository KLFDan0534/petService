import request from '@/utils/request'

export const getMyRefunds = () => request.get('/refunds')

// 分页版：后台退款审核列表用。原 /all 是全量返回
export const getRefundsPage = (params = {}) => request.get('/refunds/all/page', { params })
export const createRefund = (data) => request.post('/refunds', data)

// 商家点头同意退款；同意不等于到账，后面还得走 completeRefund 才真退钱
export const approveRefund = (id) => request.post(`/refunds/${id}/approve`, {})

// 驳回必须写原因：用户只能从站内信看到这次驳回，没有理由等于没有解释
export const rejectRefund = (id, reason) => request.post(`/refunds/${id}/reject`, { reject_reason_wsh: reason })

// 钱真的退回用户账户了，退款单到这一步才算走完
export const completeRefund = (id) => request.post(`/refunds/${id}/complete`, {})
