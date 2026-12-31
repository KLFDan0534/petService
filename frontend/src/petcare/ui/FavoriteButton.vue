<template>
  <button
    type="button"
    :disabled="toggling"
    :aria-pressed="isFavorited"
    :aria-label="label"
    class="grid size-control shrink-0 place-items-center rounded-full border-2 border-outline bg-surface text-ink transition-colors duration-150 ease-out hover:bg-sunken disabled:text-ink-3"
    @click="toggle"
  >
    <StarIcon :size="20" :stroke-width="2.25" :class="isFavorited ? 'fill-[#f5b301] text-[#f5b301]' : ''" />
  </button>
</template>

<script setup>
import { computed, toRef } from 'vue'
import { StarIcon } from 'lucide-vue-next'
import { useFavoriteState } from '@/composables/useFavoriteState'

const props = defineProps({
  id: { type: [Number, String], required: true },
  name: { type: String, default: '' },
  type: { type: String, default: 'service' },
})

const { isFavorited, toggling, toggle } = useFavoriteState(toRef(props, 'id'), props.type)
const label = computed(() => (isFavorited.value ? `取消收藏：${props.name}` : `收藏：${props.name}`))
</script>
