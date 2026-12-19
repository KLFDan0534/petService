// 需要直接使用业务数据的页面在这里统一检查状态码。
export function unwrapResult(res) {
  if (!res) throw new Error('无响应')
  if (res.code !== 200) throw new Error(res.message || '请求失败')
  return res.data ?? res
}
