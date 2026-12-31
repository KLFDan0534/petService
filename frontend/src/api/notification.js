import request from '@/utils/request'

// 顶部小红点上的数字，页面轮询它来刷新
export const getUnreadCount = () => request.get('/notifications/unread-count')
export const getNotifications = () => request.get('/notifications')
export const markAsRead = (id) => request.post(`/notifications/${id}/read`, {})
// 聚合列表里一组（同一会话的多条通知）一次性标已读
export const markBatchAsRead = (ids) => request.post('/notifications/read-batch', ids)

// 一键把消息全标成已读，进消息页时常用
export const markAllAsRead = () => request.post('/notifications/read-all', {})
export const getAdminNotifications = (params = {}) => request.get('/notifications/admin-list', { params })
