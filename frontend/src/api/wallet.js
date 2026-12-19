import request from '@/utils/request'

// 我的钱包余额，能提的和冻结的都在里面
export async function getMyWallet() {
  const res = await request.get('/api/wallet/me')
  return res.data
}

// 后台看所有人的钱包，可按用户或余额筛
export async function getWallets(params) {
  const res = await request.get('/api/wallet', { params })
  return res.data
}

// 后台手工加减余额，客服补偿走这个，必须写清楚原因
export async function adjustWallet(data) {
  const res = await request.post('/api/wallet/admin/adjust', data)
  return res.data
}

// 往钱包里充钱，充完直接能拿来付订单
export async function rechargeWallet(data) {
  const res = await request.post('/api/wallet/recharge', data)
  return res.data
}

export async function getMyWithdrawals() {
  const res = await request.get('/api/withdrawals/me')
  return res.data
}

export async function createWithdrawal(data) {
  const res = await request.post('/api/withdrawals', data)
  return res.data
}

export async function getMyTransactions() {
  const res = await request.get('/api/transactions/me')
  return res.data
}

// 后台查全部流水，对账时按时间和类型筛
export async function getTransactions(params) {
  const res = await request.get('/api/transactions', { params })
  return res.data
}

// 分页流水：后台对账用。流水表无限增长，全量拉取会拖垮页面
export async function getTransactionsPage(params) {
  const res = await request.get('/api/transactions/page', { params })
  return res.data
}
