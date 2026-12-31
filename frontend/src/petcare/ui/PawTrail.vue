<template>
  <p class="flex items-center gap-3 font-cute text-item">
    <span class="flex gap-1.5" aria-hidden="true">
      <span
        v-for="step in 4"
        :key="step"
        class="paw-step"
        :class="step % 2 === 0 ? 'mt-2' : ''"
        :style="{ animationDelay: `${(step - 1) * 150}ms` }"
      >
        <Paw class-name="size-5 rotate-90" />
      </span>
    </span>
    {{ label }}
  </p>
</template>

<script setup>
import Paw from './Paw.vue'

defineProps({
  label: { type: String, default: '' },
})
</script>
