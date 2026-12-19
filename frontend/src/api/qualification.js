import request from '@/utils/request'

// 后台待审的资质列表，商家和护工上传的证照都进这里
export const getPendingQualifications = () => request.get('/qualifications/pending')
export const approveQualification = (id, reviewerId) =>
  request.post(`/qualifications/${id}/approve?reviewerId=${reviewerId}`)

// 驳回要带理由，用户能看到为什么没过；remark 走 URL 编码免得中文乱掉
export const rejectQualification = (id, reviewerId, remark) =>
  request.post(`/qualifications/${id}/reject?reviewerId=${reviewerId}${remark != null ? '&remark=' + encodeURIComponent(remark) : ''}`)
