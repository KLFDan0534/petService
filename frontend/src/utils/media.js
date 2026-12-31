// 本地 MinIO 的历史绝对地址走同源代理，其他图片保留原地址。
export function normalizeMediaUrl(value) {
  const url = String(value || '').trim()
  return url.replace(/^https?:\/\/(?:localhost|127\.0\.0\.1)(?::\d+)?(?=\/minio\/)/i, '')
    .replace(/^https?:\/\/(?:localhost|127\.0\.0\.1):9000\//i, '/minio/')
}

// 订单历史数据有数组、JSON 和逗号分隔三种格式。只在展示时转换，不修改保存的原件地址。
export function parseImages(value) {
  if (typeof value === 'string' && /^\s*(?:\[|")/.test(value)) {
    try { value = JSON.parse(value) } catch { /* 普通地址 */ }
  }
  const urls = Array.isArray(value) ? value : typeof value === 'string' ? value.split(',') : []
  return urls.map(normalizeMediaUrl).filter(Boolean)
}

export function isImageUrl(value) {
  return /\.(jpe?g|png|gif|webp|bmp|svg|avif)([?#].*)?$/i.test(value || '')
}

export function attachment(value) {
  const url = normalizeMediaUrl(value)
  return /^(https?:\/\/|\/(?!\/))/i.test(url) ? url : ''
}
