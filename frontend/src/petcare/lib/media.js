export { coverForService, photoForServiceType } from '@/data/localPhotos'
export { normalizeMediaUrl } from '@/utils/media'

/** 只放行 http、https，拦截 javascript: 等地址。 */
export function toSafeUrl(value) {
  const raw = String(value || '').trim()
  if (!raw) return ''
  try {
    const url = new URL(raw, window.location.href)
    return ['http:', 'https:'].includes(url.protocol) ? raw : ''
  } catch {
    return ''
  }
}
