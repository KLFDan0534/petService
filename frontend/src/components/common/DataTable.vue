<template>
  <div class="table-wrap" :aria-busy="loading || undefined">
    <table>
      <thead>
        <tr>
          <th v-for="col in columns" :key="col.label || col.key || col">{{ col.label || col }}</th>
          <th v-if="$slots.default">操作</th>
        </tr>
      </thead>

      <tbody v-if="loading">
        <tr v-for="row in 4" :key="`loading-${row}`" class="table-skeleton-row">
          <td v-for="col in emptyColumnCount" :key="col">
            <span class="table-skeleton" aria-hidden="true" />
          </td>
        </tr>
      </tbody>

      <tbody v-else-if="errorMessage">
        <tr>
          <td :colspan="emptyColspan" class="table-state">
            <slot name="error" :message="errorMessage" :retry="retry">
              <div class="table-state__content" role="alert">
                <strong>加载失败</strong>
                <p>{{ errorMessage }}</p>
                <button type="button" class="btn btn-sm btn-outline" @click="retry">重试</button>
              </div>
            </slot>
          </td>
        </tr>
      </tbody>

      <tbody v-else>
        <tr v-for="(row, index) in data" :key="resolveRowKey(row, index)">
          <td v-for="(col, columnIndex) in columns" :key="columnKey(col, columnIndex)">
            <span v-if="isBadgeCell(cellValue(row, col))" :class="['badge', cellValue(row, col).badge]">
              {{ cellValue(row, col).label }}
            </span>
            <span v-else class="cell-text">{{ formatCell(cellValue(row, col)) }}</span>
          </td>
          <td v-if="$slots.default"><slot :row="row" :index="index" /></td>
        </tr>

        <tr v-if="data.length === 0">
          <td :colspan="emptyColspan" class="table-state">
            <slot name="empty">
              <div class="table-state__content">
                <strong>{{ emptyText }}</strong>
                <p v-if="emptyDescription">{{ emptyDescription }}</p>
              </div>
            </slot>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script setup>
import { computed, useSlots } from 'vue'

const props = defineProps({
  columns: { type: Array, default: () => [] },
  data: { type: Array, default: () => [] },
  rowKey: { type: [String, Function], default: '' },
  loading: Boolean,
  error: { type: [String, Error, Boolean], default: '' },
  emptyText: { type: String, default: '暂无数据' },
  emptyDescription: { type: String, default: '' },
})

const emit = defineEmits(['retry'])
const slots = useSlots()

const emptyColspan = computed(() => props.columns.length + (slots.default ? 1 : 0))
const emptyColumnCount = computed(() => Math.max(1, emptyColspan.value))
const errorMessage = computed(() => {
  if (!props.error) return ''
  if (typeof props.error === 'string') return props.error
  return props.error instanceof Error ? props.error.message : '请检查网络后重试'
})

const ALLOWED_BADGES = new Set([
  'badge-primary',
  'badge-secondary',
  'badge-success',
  'badge-warning',
  'badge-danger',
  'badge-error',
  'badge-info',
  'badge-disabled',
])

function columnKey(column, index) {
  return column?.key || column?.label || column || index
}

function cellValue(row, column) {
  return row?.[column?.key || column]
}

function resolveRowKey(row, index) {
  if (typeof props.rowKey === 'function') return props.rowKey(row, index)
  if (typeof props.rowKey === 'string' && props.rowKey) return row?.[props.rowKey] ?? index
  return row?.id_wsh ?? row?.id ?? row?.key ?? index
}

function isBadgeCell(value) {
  return value && typeof value === 'object' && ALLOWED_BADGES.has(value.badge)
}

function formatCell(value) {
  if (value == null || value === '') return '—'
  if (typeof value === 'object') return value.label ?? JSON.stringify(value)
  return value
}

function retry() {
  emit('retry')
}
</script>

<style scoped>
.table-state {
  padding: var(--space-8) var(--space-4);
  color: var(--ref-muted);
  text-align: center;
}

.table-state__content {
  display: grid;
  justify-items: center;
  gap: var(--space-2);
}

.table-state__content strong {
  color: var(--ref-ink);
  font-size: var(--text-sm);
}

.table-state__content p {
  max-width: 52ch;
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.cell-text {
  overflow-wrap: anywhere;
  word-break: break-word;
}

.table-skeleton {
  display: block;
  width: min(100%, 160px);
  height: 14px;
  background: linear-gradient(
    90deg,
    var(--ref-sand) 25%,
    color-mix(in srgb, var(--ref-sand) 45%, var(--ref-surface)) 50%,
    var(--ref-sand) 75%
  );
  background-size: 200% 100%;
  border-radius: var(--radius-inline);
  animation: table-skeleton 1.2s linear infinite;
}

@keyframes table-skeleton {
  to {
    background-position: -200% 0;
  }
}
</style>
