<template>
  <img
    v-if="current"
    :key="current"
    :src="current"
    :alt="alt"
    :loading="eager ? 'eager' : 'lazy'"
    decoding="async"
    class="size-full bg-sunken object-cover"
    @error="failed += 1"
  >
  <span v-else class="grid size-full place-items-center bg-sunken text-ink-3">
    <Paw class-name="size-10" />
    <span class="sr-only">暂无图片</span>
  </span>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { normalizeMediaUrl } from '../lib/media'
import Paw from './Paw.vue'

const props = defineProps({
  src: { type: String, default: '' },
  fallback: { type: String, default: '' },
  alt: { type: String, default: '' },
  eager: { type: Boolean, default: false },
})

/** 依次尝试主图、备用图，都失败才显示占位；两张地址相同时不重复尝试。 */
const sources = computed(() => [...new Set([props.src, props.fallback].map(normalizeMediaUrl).filter(Boolean))])
const key = computed(() => sources.value.join('|'))
const failed = ref(0)
watch(key, () => {
  failed.value = 0
})
const current = computed(() => sources.value[failed.value])
</script>
