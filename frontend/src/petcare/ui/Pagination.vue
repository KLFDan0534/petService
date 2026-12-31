<template>
  <nav
    v-if="shouldRender"
    :aria-label="label"
    class="flex flex-wrap items-center justify-between gap-x-6 gap-y-3 pt-10"
  >
    <label class="flex items-center gap-2 whitespace-nowrap text-ink-2">
      每页
      <select
        :value="safePageSize"
        :disabled="loading"
        aria-label="每页条数"
        class="wobble-sm h-control w-auto border-2 border-outline bg-surface px-2 text-body text-ink hover:bg-page disabled:pointer-events-none disabled:opacity-45"
        @change="$emit('page-size', Number($event.target.value))"
      >
        <option v-for="size in sizes" :key="size" :value="size">{{ size }} 项</option>
      </select>
      <span v-if="loading" role="status">更新中…</span>
    </label>

    <div v-if="count > 1" class="flex items-center">
      <button
        type="button"
        aria-label="上一页"
        :disabled="loading || current <= 1"
        :class="CELL"
        class="hover:bg-sunken disabled:opacity-35"
        @click="$emit('page', current - 1)"
      >
        <ChevronLeftIcon :size="18" />
      </button>

      <template v-for="(item, index) in items" :key="item === null ? `gap-${index}` : item">
        <span v-if="item === null" aria-hidden="true" class="w-6 text-center text-ink-2">…</span>
        <button
          v-else
          type="button"
          :aria-label="`第 ${item} 页`"
          :aria-current="item === current ? 'page' : undefined"
          :disabled="loading"
          :class="[CELL, item === current ? 'border-2 border-outline bg-sun text-on-tint' : 'hover:bg-sunken']"
          @click="item !== current && $emit('page', item)"
        >
          {{ item }}
        </button>
      </template>

      <button
        type="button"
        aria-label="下一页"
        :disabled="loading || current >= count"
        :class="CELL"
        class="hover:bg-sunken disabled:opacity-35"
        @click="$emit('page', current + 1)"
      >
        <ChevronRightIcon :size="18" />
      </button>
    </div>
  </nav>
</template>

<script setup>
import { computed } from 'vue'
import { ChevronLeftIcon, ChevronRightIcon } from 'lucide-vue-next'
import { pageItems } from '../lib/pagination'

/** 分页条：每页条数 + 页码。搬自导出稿 ui/Pagination.tsx。 */
const CELL =
  'wobble-sm grid h-control min-w-control place-items-center px-2 font-bold tabular-nums transition-colors duration-150 ease-out disabled:cursor-default'

const props = defineProps({
  label: { type: String, default: '列表分页' },
  page: { type: Number, default: 1 },
  pageSize: { type: Number, default: 12 },
  pageSizes: { type: Array, default: () => [12, 24, 48] },
  total: { type: Number, default: 0 },
  loading: Boolean,
})
defineEmits(['page', 'page-size'])

const sizes = computed(() => [...new Set([...props.pageSizes, props.pageSize])].sort((a, b) => a - b))
const safePageSize = computed(() => Math.max(1, Number(props.pageSize) || sizes.value[0]))
const count = computed(() => Math.max(1, Math.ceil((Number(props.total) || 0) / safePageSize.value)))
const current = computed(() => Math.min(Math.max(1, Number(props.page) || 1), count.value))
// 只要总数超过最小的每页条数就保留分页，选大之后仍能改回来
const shouldRender = computed(() => (Number(props.total) || 0) > sizes.value[0])
const items = computed(() => pageItems(count.value, current.value))
</script>
