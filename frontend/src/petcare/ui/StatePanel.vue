<template>
  <div
    :role="art === 'error' ? 'alert' : undefined"
    :class="`wobble grid overflow-hidden border-2 border-outline text-on-tint sm:grid-cols-2 sm:items-center ${
      art === 'error' ? 'bg-sun' : 'bg-leaf'
    }`"
  >
    <img :src="ART[art]" alt="" class="aspect-[3/2] w-full object-cover">
    <div class="px-6 pb-8 sm:py-8 sm:pl-4 sm:pr-10">
      <h3 class="font-cute text-section">{{ title }}</h3>
      <p class="mb-5 mt-2 max-w-[34ch]"><slot /></p>
      <slot name="action" />
    </div>
  </div>
</template>

<script setup>
import { ART } from '../art'

defineProps({
  art: { type: String, default: 'empty' },
  title: { type: String, default: '' },
})
</script>
