import request from '@/utils/request'

// 我投诉过的单子，带处理进度
export const getMyComplaints = () => request.get('/complaints')

// 先拉到可投诉的对象，投诉单要挂在这上面，不然提交会失败
export const getComplaintTargets = () => request.get('/complaints/targets')
export const getComplaints = (filters = {}) => request.get('/complaints/all', { params: filters })

// 提交一条投诉，可以带截图当证据
export const createComplaint = (data) => request.post('/complaints', data)
export const getComplaintEvidence = (id) => request.get(`/complaints/${id}/evidence`)

// 投诉里的聊天记录，用户和商家各说各的
export const getComplaintMessages = (id) => request.get(`/complaints/${id}/messages`)
export const sendComplaintMessage = (id, content, fileUrl) =>
  request.post(`/complaints/${id}/messages`, { content_wsh: content, file_url_wsh: fileUrl || null })

// 客服点"我来处理"，接手后这条就归他了
export const acceptComplaint = (id) => request.post(`/complaints/${id}/accept`, {})

// 处理完收尾，得写一句结论给用户看
export const resolveComplaint = (id, result = '投诉已处理') =>
  request.post(`/complaints/${id}/resolve`, { result_wsh: result })

export const rejectComplaint = (id, result = '投诉证据不足，已驳回') =>
  request.post(`/complaints/${id}/reject`, { result_wsh: result })
