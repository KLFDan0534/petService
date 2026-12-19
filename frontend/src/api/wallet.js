import request from '@/utils/request'

// 我的钱包余额，能提的和冻结的都在里面
export const getMyWallet = () => request.get('/wallet/me')

// 后台看所有人的钱包，可按用户或余额筛
export const getWallets = (params) => request.get('/wallet', { params })

// 后台手工加减余额，客服补偿走这个，必须写清楚原因
export const adjustWallet = (data) => request.post('/wallet/admin/adjust', data)

// 往钱包里充钱，充完直接能拿来付订单
export const rechargeWallet = (data) => request.post('/wallet/recharge', data)
export const getMyWithdrawals = () => request.get('/withdrawals/me')
export const createWithdrawal = (data) => request.post('/withdrawals', data)
export const getMyTransactions = () => request.get('/transactions/me')

// 分页流水：后台对账用。流水表无限增长，全量拉取会拖垮页面
export const getTransactionsPage = (params) => request.get('/transactions/page', { params })
