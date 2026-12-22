// 仅在本次工作台会话中缓存。重复点击共享在途请求，刷新后忽略旧响应。
export function orderCache(fetchRows) {
  const entries = new Map()
  async function read(id, force = false) {
    let entry = entries.get(id)
    if (force || !entry || entry.expires <= Date.now()) {
      entry = { expires: Date.now() + 60000, request: fetchRows(id).catch(() => null) }
      entries.set(id, entry)
    }
    const response = await entry.request
    if (entry !== entries.get(id)) return
    if (response?.code === 200 && Array.isArray(response.data)) return response.data
    entries.delete(id)
    return null
  }
  return { read, delete: id => entries.delete(id), clear: () => entries.clear() }
}
