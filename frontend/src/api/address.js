import request from '@/utils/request'

// 沿用原接口路径，只管理当前用户的预约联系人和电话
export const getAddresses = () => request.get('/addresses')
export const createAddress = (data) => request.post('/addresses', data)
export const updateAddress = (id, data) => request.put(`/addresses/${id}`, data)
export const deleteAddress = (id) => request.delete(`/addresses/${id}`)

// 切换默认联系人
export const setDefaultAddress = (id) => request.post(`/addresses/${id}/default`, {})
