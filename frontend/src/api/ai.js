import request from '@/utils/request'

// 问 AI 要一份照护建议，按宠物品种年龄这些信息生成
export const getCareSuggestion = (data) => request.post('/ai/care-suggestion', data)

// 生成一份寄养总结报告，把这段时间的吃喝拉撒整理成文字
export const getBoardingReport = (data) => request.post('/ai/boarding-report', data)

// 跟 AI 对话，一轮一问一答，聊天记录挂在会话下
export const aiChat = (data) => request.post('/ai/chat', data, { timeout: 60000 })

// AI 对话转人工：按当前商家分配在线客服，并把当前 AI 会话原文带入普通客服会话
export const handoffAiToHuman = (data) => request.post('/ai/handoff', data)

// 一只宠物历次寄养的全部报告，按时间倒着排
export const getPetReports = (petId) => request.get(`/ai/reports/pet/${petId}`)

export const getOrderReport = (orderId) => request.get(`/ai/reports/order/${orderId}`)

// 我聊过的会话列表，侧边栏那串历史就是它
export const getAiChatSessions = () => request.get('/ai/history/sessions')
export const getAiChatSessionMessages = (sessionId) => request.get(`/ai/history/sessions/${sessionId}`)

// 删掉一整个会话，连同里面的消息一起清
export const clearAiChatSession = (sessionId) => request.delete(`/ai/history/sessions/${sessionId}`)
