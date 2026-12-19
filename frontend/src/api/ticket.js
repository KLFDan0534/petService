import request from '@/utils/request'

// 我提过的工单，能看到处理到哪一步了
export const getMyTickets = () => request.get('/tickets/me')

// 客服后台的工单列表，状态、时间这些条件拼在 filters 里
export function getTickets(page = 1, size = 20, filters = {}) {
  const params = { page, size, ...filters }
  return request.get('/tickets', { params })
}

// 用户提工单，把问题描述和截图一起交上去
export const createTicket = (data) => request.post('/tickets', data)

// 工单里的来回沟通，用户和客服在同一个串里
export const getTicketMessages = (id) => request.get(`/tickets/${id}/messages`)
export const sendTicketMessage = (id, data) => request.post(`/tickets/${id}/messages`, data)

// 把工单派给某个客服，不传人就等于自己接
export function assignTicket(id, assigneeId) {
  const data = assigneeId ? { assignee_id_wsh: assigneeId } : {}
  return request.post(`/tickets/${id}/assign`, data)
}

// 工单处理完，写上结论回给用户
export const resolveTicket = (id, result = '工单已处理完成') =>
  request.post(`/tickets/${id}/resolve`, { result_wsh: result })

export const closeTicket = (id) => request.post(`/tickets/${id}/close`, {})
