import request from '@/utils/request'

// 只返回当前登录用户自己的收货地址，不用传用户 id
export const getAddresses = () => request.get('/addresses')
export const getAddress = (id) => request.get(`/addresses/${id}`)
export const createAddress = (data) => request.post('/addresses', data)
export const updateAddress = (id, data) => request.put(`/addresses/${id}`, data)
export const deleteAddress = (id) => request.delete(`/addresses/${id}`)

// 设成默认收货地址，后端会把其它地址上的默认标记清掉
export const setDefaultAddress = (id) => request.post(`/addresses/${id}/default`, {})
