import request from '@/utils/request'

// 用户端下单选服务时用的类目，只返回能正常下单的那些
export const getServiceCategoryList = () => request.get('/service-categories/list')

// 后台版能看到已下架的类目，前台版只给正常在用的，两个别混
export const getAdminServiceCategoryList = () => request.get('/service-categories/admin/list')
export const createServiceCategory = (data) => request.post('/service-categories', data)
export const updateServiceCategory = (id, data) => request.put(`/service-categories/${id}`, data)
export const deleteServiceCategory = (id) => request.delete(`/service-categories/${id}`)
