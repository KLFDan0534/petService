import request from '@/utils/request'

// 后台用户列表，按手机号、状态这些条件筛着看
export const getUsers = (params) => request.get('/users', { params })

// 封号或解封，封了这人就登不上了
export const updateUserStatus = (id, status) => request.put(`/users/${id}/status`, { status_wsh: status })

// 系统里所有角色，分配权限时选人用
export const getRoles = () => request.get('/roles')
export const createRole = (data) => request.post('/roles', data)
export const updateRole = (id, data) => request.put(`/roles/${id}`, data)
export const deleteRole = (id) => request.delete(`/roles/${id}`)

// 操作日志，谁在什么时候改了啥，出问题时靠它查
export const getOperationLogs = (params) => request.get('/operation-logs', { params })
