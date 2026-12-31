<template>
  <button
    v-if="parent"
    type="button"
    :aria-label="`返回${to}`"
    :title="`返回${to}`"
    :class="`wobble-sm -ml-2 inline-flex h-control shrink-0 items-center gap-1.5 whitespace-nowrap px-2 font-bold text-ink transition-colors duration-150 ease-out hover:bg-sunken ${className}`"
    @click="goBack"
  >
    <ArrowLeftIcon :size="20" :stroke-width="2.5" aria-hidden="true" />
    返回
  </button>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeftIcon } from 'lucide-vue-next'
import { labelOf, parentOf, pathOf } from '../lib/nav'

const props = defineProps({
  path: { type: String, default: '' },
  className: { type: String, default: '' },
})

const route = useRoute()
const router = useRouter()
const currentPath = computed(() => props.path || route.path)
const parent = computed(() => parentOf(pathOf(currentPath.value)))
const to = computed(() => labelOf(parent.value))

function goBack() {
  if (window.history.length > 1) {
    router.back()
    return
  }
  router.push(parent.value)
}
</script>
