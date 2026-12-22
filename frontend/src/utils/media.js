// 本地 MinIO 的历史绝对地址走同源代理，其他图片保留原地址。
export function normalizeMediaUrl(value) {
  const url = String(value || '').trim()
  return url.replace(/^https?:\/\/(?:localhost|127\.0\.0\.1)(?::\d+)?(?=\/minio\/)/i, '')
    .replace(/^https?:\/\/(?:localhost|127\.0\.0\.1):9000\//i, '/minio/')
}
