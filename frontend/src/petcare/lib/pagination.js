/**
 * 分页页码：7 页以内全部列出；更多时折叠，null 表示省略号。
 * 搬自导出稿 ui/Pagination.tsx 的 pageItems。
 */
export function pageItems(count, current) {
  if (count <= 7) return Array.from({ length: count }, (_, index) => index + 1)
  const pages = new Set([1, count, current - 1, current, current + 1])
  if (current <= 3) [2, 3, 4].forEach((page) => pages.add(page))
  if (current >= count - 2) [count - 1, count - 2, count - 3].forEach((page) => pages.add(page))
  const sorted = [...pages].filter((page) => page >= 1 && page <= count).sort((a, b) => a - b)
  return sorted.flatMap((page, index) => (index && page - sorted[index - 1] > 1 ? [null, page] : [page]))
}
