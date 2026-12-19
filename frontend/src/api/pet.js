import request from '@/utils/request'

// 我名下的宠物，下单选宠物时从这挑
export const getPets = () => request.get('/pets')
export const getPet = (id) => request.get(`/pets/${id}`)

// 添加一只宠物，品种体重这些填得越全后面越好派单
export const createPet = (data) => request.post('/pets', data)
export const updatePet = (id, data) => request.put(`/pets/${id}`, data)
export const deletePet = (id) => request.delete(`/pets/${id}`)

// 商家这边服务过的宠物档案，分页拉
export const getMerchantPets = (page = 1, size = 100) => request.get(`/pets/merchant?page=${page}&size=${size}`)

// 分页版：后台宠物列表用。原 /admin/all 是全量返回
export const getAdminPetsPage = (params = {}) => request.get('/pets/admin/page', { params })
