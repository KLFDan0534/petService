import request from '@/utils/request'

export const getMyComplaints = () => request.get('/complaints')

export const getComplaintTargets = () => request.get('/complaints/targets')
export const getComplaints = (filters = {}) => request.get('/complaints/all', { params: filters })

export const createComplaint = (data) => request.post('/complaints', data)
export const getComplaintEvidence = (id) => request.get(`/complaints/${id}/evidence`)

export const getComplaintMessages = (id) => request.get(`/complaints/${id}/messages`)
export const acceptComplaint = (id) => request.post(`/complaints/${id}/accept`, {})

export const resolveComplaint = (id, result) =>
  request.post(`/complaints/${id}/resolve`, { result_wsh: result })

export const rejectComplaint = (id, result) =>
  request.post(`/complaints/${id}/reject`, { result_wsh: result })
