import request from '@/utils/request'

export const getMyConversations = () => request.get('/chat/conversations')
export const getConversations = (params) => request.get('/chat/conversation', { params })
export const sendChatMessage = (data) => request.post('/chat/send', data)

// 从订单/商家页联系商家客服：分配该商家客服并返回客服与商家信息
export const contactMerchantCs = (merchantId) =>
  request.post('/chat/merchant-cs', { merchant_id_wsh: merchantId })

// 打开会话时把里面所有消息一次标已读；只标单条用下面那个
export const markConversationRead = (data) => request.post('/chat/read-conversation', data)

// 当前用户全部未读消息（带 order_id_wsh），订单工作区按订单聚合红点用，一次拿完不用逐单拉会话
export const getUnreadMessages = () => request.get('/chat/unread')
