<template>
  <dialog
    ref="el"
    :aria-labelledby="titleId"
    :class="`border-outline bg-surface text-ink backdrop:bg-on-tint/60 ${PLACE[place]}`"
    @close="$emit('close')"
  >
    <div class="sticky top-0 z-sticky flex items-start justify-between gap-3 bg-surface">
      <h2 :id="titleId" class="pt-1.5 font-cute text-section">{{ title }}</h2>
      <IconButton plain label="关闭" @click="$emit('close')">
        <XIcon :size="20" :stroke-width="2.5" />
      </IconButton>
    </div>
    <slot />
    <div v-if="$slots.footer" class="mt-5 flex flex-col gap-3 sm:flex-row sm:justify-end">
      <slot name="footer" />
    </div>
  </dialog>
</template>

<script setup>
import { nextTick, ref, useId, watch } from 'vue'
import { XIcon } from 'lucide-vue-next'
import IconButton from './IconButton.vue'

const PLACE = {
  center: 'wobble m-auto w-[calc(100%-32px)] max-w-[440px] border-2 p-6 shadow-float',
  left: 'm-0 h-dvh max-h-none w-[min(320px,86vw)] border-r-2 px-4 py-3',
}

const props = defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: '' },
  place: { type: String, default: 'center' },
})
defineEmits(['close'])

const el = ref(null)
const titleId = useId()

watch(
  () => props.open,
  async (open) => {
    await nextTick()
    if (!el.value) return
    if (open && !el.value.open) el.value.showModal()
    if (!open && el.value.open) el.value.close()
  },
  { immediate: true },
)
</script>
