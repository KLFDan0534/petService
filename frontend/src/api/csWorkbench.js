import request from '@/utils/request'

export const getCsStats = () => request.get('/cs-workbench/stats')
export const getCsMerchants = () => request.get('/cs-workbench/merchants')
export const getCsConversations = () => request.get('/cs-workbench/conversations')

// threads 是客服自己的待办会话流，conversations 是按商家分组的，两个别搞混
export const getCsThreads = () => request.get('/cs-workbench/threads')

// 客服看过的会话标已读，type 用来区分是商家咨询还是用户咨询
export const markCsThreadRead = (type, bizId) =>
  request.post('/cs-workbench/threads/read', null, { params: { type, bizId } })
