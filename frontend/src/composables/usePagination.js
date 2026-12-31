import { computed, ref, watch } from 'vue'

/**
 * 客户端分页：列表已在内存时只控制展示条数；数据变化后自动把页码收敛到合法范围。
 */
export function usePagination(source, { pageSize = 10, pageSizes = [10, 20, 50] } = {}) {
  const currentPage = ref(1)
  const size = ref(pageSize)
  const total = computed(() => (Array.isArray(source.value) ? source.value.length : 0))
  const pageCount = computed(() => Math.max(1, Math.ceil(total.value / size.value)))
  const paged = computed(() => {
    const start = (currentPage.value - 1) * size.value
    return (source.value || []).slice(start, start + size.value)
  })
  watch(pageCount, (count) => {
    if (currentPage.value > count) currentPage.value = count
    if (currentPage.value < 1) currentPage.value = 1
  })
  function setPage(page) {
    currentPage.value = Math.min(Math.max(1, Number(page) || 1), pageCount.value)
  }
  function setPageSize(next) {
    size.value = Math.max(1, Number(next) || size.value)
    currentPage.value = 1
  }
  return { currentPage, pageSize: size, pageSizes, total, paged, setPage, setPageSize }
}
