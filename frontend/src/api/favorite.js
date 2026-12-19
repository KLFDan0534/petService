import request from '@/utils/request'

export const getFavorites = (params = {}) => request.get('/favorites', { params })
export const getFavoritePage = (params = {}) => request.get('/favorites/page', { params })
export const getFavoriteTypes = () => request.get('/favorites/types')

// 查当前用户有没有收藏过这件东西，详情页靠它决定爱心是实心还是空心
export const checkFavorite = (params) => request.get('/favorites/check', { params })

// 收藏和取消收藏共用这一个接口，后端看当前状态自己切，前端别拆成两个调
export const toggleFavorite = (data) => request.post('/favorites/toggle', data)
