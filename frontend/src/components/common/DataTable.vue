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
          <td
            v-for="(col, columnIndex) in columns"
            :key="columnKey(col, columnIndex)"
            :data-label="col.label || col.key || col"
          >
            <span v-if="isBadgeCell(cellValue(row, col))" :class="['badge', cellValue(row, col).badge]">
              {{ cellValue(row, col).label }}
            </span>
            <span v-else class="cell-text">{{ formatCell(cellValue(row, col)) }}</span>
          </td>
          <td v-if="$slots.default" data-label="操作" class="cell-actions"><slot :row="row" :index="index" /></td>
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

/* 界面9 DataTable：桌面为表格（上下 2px 墨线、sunken 表头）；手机每行变「列名：内容」分段 */
@media (max-width: 720px) {
  .table-wrap {
    overflow-x: visible;
    border: 0;
    border-radius: 0;
    background: transparent;
  }

  .table-wrap table {
    min-width: 0;
    display: block;
  }

  .table-wrap thead {
    position: absolute;
    width: 1px;
    height: 1px;
    overflow: hidden;
    clip: rect(0 0 0 0);
    white-space: nowrap;
  }

  .table-wrap tbody {
    display: block;
  }

  .table-wrap tbody tr {
    display: block;
    padding: var(--space-3);
    margin-bottom: var(--space-3);
    background: var(--ref-surface);
    border: 2px solid var(--ink-outline);
    border-radius: var(--radius-wobble);
  }

  .table-wrap tbody td {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: var(--space-4);
    padding: var(--space-1) 0;
    border-bottom: 0;
    text-align: right;
  }

  .table-wrap tbody td::before {
    content: attr(data-label);
    flex: 0 0 auto;
    color: var(--ref-ink-soft);
    font-size: var(--text-note);
    text-align: left;
  }

  .table-wrap tbody td.cell-actions {
    justify-content: flex-end;
    flex-wrap: wrap;
    gap: var(--space-2);
    padding-top: var(--space-2);
  }

  .table-wrap tbody td.cell-actions::before {
    content: none;
  }

  .table-wrap tbody td.table-state {
    display: block;
    text-align: center;
  }

  .table-wrap tbody td.table-state::before {
    content: none;
  }
}
</style>
