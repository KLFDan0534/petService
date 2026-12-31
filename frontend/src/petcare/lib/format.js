/** 搬自导出稿 lib/format.ts：价格、单位、距离、分类名。 */
const UNITS = { night: '按夜', session: '按次', hour: '按小时' }

/** 历史旧单位只按原值标注，不换算成标准单位。 */
export function unitLabel(value) {
  const raw = String(value ?? '').trim()
  if (!raw) return ''
  return UNITS[raw.toLowerCase()] || `${raw}（历史计价单位）`
}

export function formatPrice(value) {
  if (value == null || value === '') return '--'
  const amount = Number(value)
  if (!Number.isFinite(amount)) return '--'
  return amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

export function formatDistance(meters) {
  if (meters == null || !Number.isFinite(meters) || meters < 0) return ''
  return meters < 1000 ? `${Math.max(1, Math.round(meters))}m` : `${(meters / 1000).toFixed(1)}km`
}

export function categoryLabel(service, categories) {
  return (
    service?.category_name_wsh ||
    (categories || []).find((item) => String(item.id_wsh) === String(service?.category_id_wsh))?.name_wsh ||
    '宠物服务'
  )
}
