import request from '@/utils/request'

// 传文件时顺手指定放哪个目录，头像、证件各归各的
export const uploadFileToDirectory = (directory, data) =>
  request.post(`/files/upload?directory=${directory}`, data)

// 传商品图，带商家 id 就归到那家店，不带就是平台公共图
export function uploadProductImage(merchantId, data) {
  const params = merchantId != null ? { merchantId } : undefined
  return request.post('/files/product-image', data, { params })
}

// 管理员按文件名筛选上传记录
export const getAdminFiles = (params = {}) => request.get('/files/admin-list', { params })
