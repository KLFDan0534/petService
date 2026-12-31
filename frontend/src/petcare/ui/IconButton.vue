<template>
  <button
    type="button"
    :aria-label="label"
    :class="`grid size-control shrink-0 place-items-center rounded-full border-2 text-ink transition-colors duration-150 ease-out hover:bg-sunken disabled:pointer-events-none disabled:opacity-45 ${
      plain ? 'border-transparent' : 'border-outline bg-surface'
    } ${className}`"
  >
    <slot />
  </button>
</template>

<script setup>
defineProps({
  label: { type: String, required: true },
  plain: { type: Boolean, default: false },
  className: { type: String, default: '' },
})
</script>
