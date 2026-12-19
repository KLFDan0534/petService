import request from '@/utils/request'

// 分类由运营在后台维护，前端主要拿它做筛选和发布宠物时的选项
export const getCategories = () => request.get('/categories')
export const createCategory = (data) => request.post('/categories', data)
export const updateCategory = (id, data) => request.put(`/categories/${id}`, data)
export const deleteCategory = (id) => request.delete(`/categories/${id}`)
