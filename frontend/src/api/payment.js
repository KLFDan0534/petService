import request from '@/utils/request'

export const getPayments = () => request.get('/payments')
export const getPaymentByOrder = (orderNo) => request.get(`/payments/order/${orderNo}`)

// 先建支付单拿到支付参数，这一步还没扣钱
export const createPayment = (data) => request.post('/payments/create', data)

// 用户点"确认支付"后才调这个，钱是从这一步开始扣的
export const executePayment = ({ pay_no_wsh, payment_password_wsh }) =>
  request.post('/payments/pay', { pay_no_wsh, payment_password_wsh })

export const getAdminPayments = (params = {}) => request.get('/payments/admin-list', { params })
