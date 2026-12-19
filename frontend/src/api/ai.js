import request from '@/utils/request'

// 问 AI 要一份照护建议，按宠物品种年龄这些信息生成
export async function getCareSuggestion(data) {
  const res = await request.post('/api/ai/care-suggestion', data)
  return res.data
}

// 生成一份寄养总结报告，把这段时间的吃喝拉撒整理成文字
export async function getBoardingReport(data) {
  const res = await request.post('/api/ai/boarding-report', data)
  return res.data
}

// 跟 AI 对话，一轮一问一答，聊天记录挂在会话下
export async function aiChat(data) {
  const res = await request.post('/api/ai/chat', data, { timeout: 60000 })
  return res.data
}

// 一只宠物历次寄养的全部报告，按时间倒着排
export async function getPetReports(petId) {
  const res = await request.get(`/api/ai/reports/pet/${petId}`)
  return res.data
}

// 我聊过的会话列表，侧边栏那串历史就是它
export async function getAiChatSessions() {
  const res = await request.get('/ai/history/sessions')
  return res.data
}

export async function getAiChatSessionMessages(sessionId) {
  const res = await request.get(`/ai/history/sessions/${sessionId}`)
  return res.data
}

// 删掉一整个会话，连同里面的消息一起清
export async function clearAiChatSession(sessionId) {
  const res = await request.delete(`/ai/history/sessions/${sessionId}`)
  return res.data
}
