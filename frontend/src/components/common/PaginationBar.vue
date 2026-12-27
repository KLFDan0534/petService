<template>
  <nav v-if="shouldRender" class="pagination-bar" :aria-label="label">
    <p class="pagination-bar__summary">
      <span>共 {{ safeTotal }} 条</span>
      <span v-if="pageCount > 1" aria-hidden="true">·</span>
      <span v-if="pageCount > 1">第 {{ currentPage }} / {{ pageCount }} 页</span>
    </p>

    <div class="pagination-bar__controls">
      <label v-if="showPageSize" class="pagination-bar__size">
        <span>每页</span>
        <select
          :value="safePageSize"
          :disabled="isDisabled"
          aria-label="每页条数"
          @change="changePageSize"
        >
          <option v-for="size in normalizedPageSizes" :key="size" :value="size">{{ size }} 条</option>
        </select>
      </label>

      <div v-if="pageCount > 1" class="pagination-bar__pages">
        <button
          type="button"
          class="pagination-bar__button"
          :disabled="isDisabled || currentPage <= 1"
          aria-label="上一页"
          @click="goTo(currentPage - 1)"
        >
          <AppIcon aria-hidden="true"><ArrowLeft /></AppIcon>
        </button>

        <template v-for="item in pageItems" :key="item.key">
          <span v-if="item.ellipsis" class="pagination-bar__ellipsis" aria-hidden="true">…</span>
          <button
            v-else
            type="button"
            class="pagination-bar__button"
            :class="{ 'is-active': item.page === currentPage }"
            :aria-current="item.page === currentPage ? 'page' : undefined"
            :disabled="isDisabled"
            @click="goTo(item.page)"
          >
            {{ item.page }}
          </button>
        </template>

        <button
          type="button"
          class="pagination-bar__button"
          :disabled="isDisabled || currentPage >= pageCount"
          aria-label="下一页"
          @click="goTo(currentPage + 1)"
        >
          <AppIcon aria-hidden="true"><ArrowRight /></AppIcon>
        </button>
      </div>

      <span v-if="loading" class="pagination-bar__loading" role="status">更新中…</span>
    </div>
  </nav>
</template>

<script setup>
import { computed, watch } from 'vue'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import AppIcon from '@/components/common/AppIcon.vue'

const props = defineProps({
  page: { type: Number, default: 1 },
  pageSize: { type: Number, default: 20 },
  total: { type: Number, default: 0 },
  pageSizes: { type: Array, default: () => [20, 50, 100] },
  loading: Boolean,
  disabled: Boolean,
  hideOnSinglePage: { type: Boolean, default: true },
  showPageSize: { type: Boolean, default: true },
  label: { type: String, default: '列表分页' },
})

const emit = defineEmits(['update:page', 'update:pageSize'])

const safeTotal = computed(() => Math.max(0, Number(props.total) || 0))
const safePageSize = computed(() => Math.max(1, Number(props.pageSize) || 20))
const pageCount = computed(() => Math.max(1, Math.ceil(safeTotal.value / safePageSize.value)))
const currentPage = computed(() => Math.min(Math.max(1, Number(props.page) || 1), pageCount.value))
const isDisabled = computed(() => props.disabled || props.loading)
const shouldRender = computed(() => safeTotal.value > 0 && (!props.hideOnSinglePage || pageCount.value > 1))
const normalizedPageSizes = computed(() => {
  const values = props.pageSizes.map(Number).filter((size) => Number.isFinite(size) && size > 0)
  return [...new Set([...values, safePageSize.value])].sort((a, b) => a - b)
})

const pageItems = computed(() => {
  const count = pageCount.value
  const current = currentPage.value
  if (count <= 7) {
    return Array.from({ length: count }, (_, index) => ({ key: index + 1, page: index + 1 }))
  }

  const pages = new Set([1, count, current - 1, current, current + 1])
  if (current <= 3) pages.add(2).add(3).add(4)
  if (current >= count - 2) pages.add(count - 1).add(count - 2).add(count - 3)

  const sorted = [...pages].filter((page) => page >= 1 && page <= count).sort((a, b) => a - b)
  const items = []
  sorted.forEach((page, index) => {
    const previous = sorted[index - 1]
    if (previous && page - previous > 1) {
      items.push({ key: `ellipsis-${previous}-${page}`, ellipsis: true })
    }
    items.push({ key: page, page })
  })
  return items
})

function goTo(page) {
  if (isDisabled.value) return
  const next = Math.min(Math.max(1, page), pageCount.value)
  if (next !== currentPage.value) emit('update:page', next)
}

function changePageSize(event) {
  if (isDisabled.value) return
  const nextSize = Math.max(1, Number(event.target.value) || safePageSize.value)
  if (nextSize === safePageSize.value) return
  emit('update:pageSize', nextSize)
  emit('update:page', 1)
}

watch(
  () => [props.page, pageCount.value],
  ([page, count]) => {
    if (page > count) emit('update:page', count)
    else if (page < 1) emit('update:page', 1)
  },
  { immediate: true },
)
</script>

<style scoped>
.pagination-bar {
  display: flex;
  min-height: 48px;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-3) 0 0;
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.pagination-bar__summary,
.pagination-bar__controls,
.pagination-bar__pages,
.pagination-bar__size {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.pagination-bar__summary {
  white-space: nowrap;
}

.pagination-bar__size select {
  width: auto;
  min-height: var(--control-height-xs);
  padding: 4px var(--space-2);
  font-size: var(--text-xs);
}

.pagination-bar__button {
  display: inline-grid;
  min-width: var(--control-height-xs);
  height: var(--control-height-xs);
  padding: 0 var(--space-2);
  place-items: center;
  color: var(--ref-ink-soft);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast),
    border-color var(--transition-fast);
}

.pagination-bar__button:hover:not(:disabled) {
  color: var(--ref-brand-deep);
  background: var(--ref-cream);
  border-color: color-mix(in srgb, var(--ref-brand) 42%, var(--ref-line));
}

.pagination-bar__button.is-active {
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border-color: var(--ref-brand);
}

.pagination-bar__button:disabled {
  cursor: not-allowed;
  opacity: 0.45;
}

.pagination-bar__ellipsis {
  display: inline-grid;
  width: var(--space-6);
  place-items: center;
}

.pagination-bar__loading {
  color: var(--ref-muted);
  white-space: nowrap;
}

@media (max-width: 720px) {
  .pagination-bar {
    align-items: flex-start;
    flex-direction: column;
  }

  .pagination-bar__controls {
    width: 100%;
    flex-wrap: wrap;
  }
}
</style>
