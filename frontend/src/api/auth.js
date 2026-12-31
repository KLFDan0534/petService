import axios from 'axios'
import request from '@/utils/request'

// 登录失败的 401 要保留密码错误提示，不能触发登录态刷新。
export async function login(data) {
  const res = await axios.post('/api/auth/login', data)
  return res.data
}

export const register = (data) => request.post('/auth/register', data)

// 先要一条短信验证码，拿到了才能往下填注册表单
export const requestRegisterCaptcha = (data) => request.post('/auth/register/captcha', data)

// 忘记密码：输入注册邮箱，后端生成临时密码并返回
export const forgotPassword = (data) => request.post('/auth/forgot-password', data)

// 取当前登录人的资料，刷新页面后靠它恢复登录态
export const getCurrentUser = () => request.get('/users/me')
export const updateCurrentUser = (data) => request.put('/users/me', data)
export const deleteCurrentUser = () => request.delete('/users/me')

// 退出登录：通知后端把当前 token 加入黑名单（前端本地状态由 store 负责清理）
export const logout = () => request.post('/auth/logout')

// 更改绑定手机号
export const updatePhone = (data) => request.put('/users/me/phone', data)

// 更改绑定邮箱
export const updateEmail = (data) => request.put('/users/me/email', data)

// 提交实名认证
export const updateRealName = (data) => request.put('/users/me/real-name', data)

// 设置/重置支付密码
export const updatePaymentPassword = (data) => request.put('/users/me/payment-password', data)
