import request from '@/utils/request'

// 看我现在打没打卡，按钮显示"上班"还是"下班"靠它
export const getCurrentAttendance = () => request.get('/keeper-attendance/me/current')

// 今天的考勤小结，打了几次卡、一共待了多久
export const getTodayAttendance = () => request.get('/keeper-attendance/me/today')

// 上班打卡，要带当前位置，商家那边能看到
export const checkIn = (data) => request.post('/keeper-attendance/check-in', data)

// 下班打卡，打完这段工时就算出来了
export const checkOut = (data) => request.post('/keeper-attendance/check-out', data)

// 商家看今天店里谁到了、谁还没来
export const getMerchantTodayAttendance = () => request.get('/keeper-attendance/merchant/today')
export const getAdminAttendance = (params = {}) => request.get('/keeper-attendance/admin-list', { params })
