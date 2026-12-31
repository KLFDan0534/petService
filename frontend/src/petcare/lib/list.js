export function normalizeList(data) {
  if (Array.isArray(data)) return data
  if (Array.isArray(data?.items_wsh)) return data.items_wsh
  if (Array.isArray(data?.list_wsh)) return data.list_wsh
  if (Array.isArray(data?.list)) return data.list
  return []
}

/** 列表总数：优先 total_wsh，缺省退回当前这一页的条数。 */
export function readTotal(data, fallback = 0) {
  if (!data || Array.isArray(data)) return fallback
  return Number(data.total_wsh ?? fallback) || 0
}
