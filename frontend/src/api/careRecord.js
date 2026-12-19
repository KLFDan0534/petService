import request from '@/utils/request'

// 一个订单寄养期间的全部照护记录，用户看"今天喂了几次、遛没遛"就靠它
export const getCareRecordsByOrder = (orderId) => request.get(`/care-records/order/${orderId}`)
export const createCareRecord = (data) => request.post('/care-records', data)
