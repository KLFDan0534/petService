import request from '@/utils/request'

// 正在展示的公告，首页公告栏用，过期的不会出来
export const getActiveNotices = (params) => request.get('/notices/active', { params })

// 后台公告管理列表，草稿和下线的都能看到
export const getNotices = (params) => request.get('/notices', { params })

// 发一条公告，发完前台就能看到
export const createNotice = (data) => request.post('/notices', data)
export const updateNotice = (id, data) => request.post(`/notices/${id}`, data)
export const deleteNotice = (id) => request.delete(`/notices/${id}`)
export const markNoticeRead = (id) => request.post(`/notices/${id}/read`, {})
export const getNoticeById = (id) => request.get(`/notices/${id}`)

// 进站要弹的公告，一般是大促或者停机通知
export const getPopupNotices = () => request.get('/notices/popup')

// 关掉弹窗要告诉后端，不然下次进站还弹同一个
export const dismissPopup = (id) => request.post(`/notices/${id}/dismiss-popup`, {})
