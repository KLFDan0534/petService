import request from '@/utils/request'

// 宠托师列表，用户挑人时用，只出通过审核的
export const getKeepers = params => request.get('/keepers', { params })
export const getKeeper = (id) => request.get(`/keepers/${id}`)

// 我自己作为宠托师的那份资料，工作台首页读它
export const getMyKeeperInfo = () => request.get('/keepers/me')

// 提交宠托师入驻申请，交完得等平台审
export const createKeeper = (data) => request.post('/keepers', data)
// 商家给名下寄养员单独设置最大接待宠物数（寄养员本人不能改）
export const updateKeeperMaxPets = (id, maxPets) =>
  request.put(`/keepers/${id}/max-pets`, { max_pets_wsh: maxPets })
export const getKeepersByMerchant = (merchantId) => request.get(`/keepers/merchant/${merchantId}`)

export const getMyKeeperApplication = () => request.get('/keepers/my-application')

// 商家名下还没审的人，商家自己得先过一遍
export const getMerchantPendingKeepers = () => request.get('/keepers/merchant/pending')

// 商家同意收人，商家这边通过后平台那边才算数
export const merchantApproveKeeper = (id) => request.post(`/keepers/${id}/merchant-approve`, {})
export const merchantRejectKeeper = (id) => request.post(`/keepers/${id}/merchant-reject`, {})
