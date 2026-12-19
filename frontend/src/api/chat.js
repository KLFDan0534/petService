import request from '@/utils/request'

export const getConversations = (params) => request.get('/chat/conversation', { params })
export const sendChatMessage = (data) => request.post('/chat/send', data)

// 用户第一次找客服时调它，系统给分一个空闲客服，之后就固定在这个会话里
export const assignCustomerServiceAgent = () => request.post('/chat/assign-agent')

// 打开会话时把里面所有消息一次标已读；只标单条用下面那个
export const markConversationRead = (data) => request.post('/chat/read-conversation', data)

// 当前用户全部未读消息（带 order_id_wsh），订单工作区按订单聚合红点用，一次拿完不用逐单拉会话
export const getUnreadMessages = () => request.get('/chat/unread')

// 未读消息总数，用户端导航「消息」入口的角标用
export const getUnreadMessageCount = () => request.get('/chat/unread-count')
