import request from '@/utils/request'

// 跟 AI 对话，一轮一问一答，聊天记录挂在会话下
export const aiChat = (data) => request.post('/ai/chat', data, { timeout: 60000 })

// 一只宠物历次寄养的全部报告，按时间倒着排
export const getPetReports = (petId) => request.get(`/ai/reports/pet/${petId}`)

export const getOrderReport = (orderId) => request.get(`/ai/reports/order/${orderId}`)

// 我聊过的会话列表，侧边栏那串历史就是它
export const getAiChatSessions = () => request.get('/ai/history/sessions')
export const getAiChatSessionMessages = (sessionId) => request.get(`/ai/history/sessions/${sessionId}`)

// 删掉一整个会话，连同里面的消息一起清
export const clearAiChatSession = (sessionId) => request.delete(`/ai/history/sessions/${sessionId}`)
