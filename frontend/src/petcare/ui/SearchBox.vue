<template>
  <form role="search" class="relative max-w-[520px]" @submit.prevent="search(text)">
    <SearchIcon :size="20" :stroke-width="2.5" aria-hidden="true" class="absolute left-3.5 top-4 text-ink" />
    <input
      ref="input"
      v-model="text"
      type="search"
      :aria-label="hint || '搜索服务名称或内容'"
      :placeholder="hint || '搜搜看，比如“洗澡”“猫”'"
      autocomplete="off"
      enterkeyhint="search"
      class="search-input h-control-lg w-full appearance-none wobble-sm border-2 border-outline bg-surface pl-11 pr-12 text-item text-ink placeholder:text-ink-3"
      @input="schedule(text)"
      @compositionstart="onCompositionStart"
      @compositionend="onCompositionEnd"
    >
    <button
      v-if="text"
      type="button"
      aria-label="清除搜索"
      class="absolute right-1 top-1 grid size-control place-items-center rounded-full text-ink-2 hover:text-ink"
      @click="clear"
    >
      <XIcon :size="18" />
    </button>
  </form>
</template>

<script setup>
import { onBeforeUnmount, ref, watch } from 'vue'
import { SearchIcon, XIcon } from 'lucide-vue-next'

/** 停顿 300 毫秒后搜索；中文选字期间不触发；清除立即生效。搬自导出稿 ui/SearchBox.tsx。 */
const DEBOUNCE = 300

const props = defineProps({
  value: { type: String, default: '' },
  hint: { type: String, default: '' },
})
const emit = defineEmits(['search'])

const text = ref(props.value)
const input = ref(null)
// 已经发出去的关键词：同一个词不重复触发搜索
const sent = ref(props.value)
let composing = false
let timer = 0

function clearTimer() {
  if (timer) window.clearTimeout(timer)
  timer = 0
}

// 关键词在别处被改掉（重置筛选、地址栏变化）时同步输入框，并丢弃还没触发的搜索
watch(
  () => props.value,
  (value) => {
    if (value === sent.value) return
    clearTimer()
    sent.value = value
    text.value = value
  },
)

function search(next) {
  clearTimer()
  const keyword = String(next || '').trim()
  if (keyword === sent.value) return
  sent.value = keyword
  emit('search', keyword)
}

function schedule(next) {
  clearTimer()
  if (!composing) timer = window.setTimeout(() => search(next), DEBOUNCE)
}

function onCompositionStart() {
  composing = true
  clearTimer()
}

function onCompositionEnd(event) {
  composing = false
  schedule(event.currentTarget.value)
}

function clear() {
  text.value = ''
  search('')
  input.value?.focus()
}

onBeforeUnmount(clearTimer)
</script>

<style scoped>
/* 全局 input 的内边距会覆盖工具类，这里显式给放大镜和清除按钮留出位置 */
.search-input {
  padding-left: 44px;
  padding-right: 48px;
}
</style>
