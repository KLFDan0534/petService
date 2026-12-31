import { nextTick, ref } from 'vue'
import { usePagination } from '@/composables/usePagination'

describe('usePagination', () => {
  it('slices the source list and clamps the page when data shrinks', async () => {
    const list = ref(Array.from({ length: 25 }, (_, i) => i + 1))
    const { currentPage, pageSize, total, paged, setPage, setPageSize } = usePagination(list)

    expect(total.value).toBe(25)
    expect(pageSize.value).toBe(10)
    expect(paged.value).toEqual([1, 2, 3, 4, 5, 6, 7, 8, 9, 10])

    setPage(3)
    expect(paged.value).toEqual([21, 22, 23, 24, 25])

    list.value = list.value.slice(0, 5)
    await nextTick()
    expect(currentPage.value).toBe(1)
    expect(paged.value).toEqual([1, 2, 3, 4, 5])

    setPageSize(20)
    expect(pageSize.value).toBe(20)
  })
})
