import request from '@/utils/request'

export const getMyTickets = () => request.get('/tickets/me')
export const getTicketMessages = (id) => request.get(`/tickets/${id}/messages`)

export function getTickets(page = 1, size = 20, filters = {}) {
  return request.get('/tickets', { params: { page, size, ...filters } })
}
