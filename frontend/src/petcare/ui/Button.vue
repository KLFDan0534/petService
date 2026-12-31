<template>
  <button
    type="button"
    :disabled="disabled || Boolean(busyLabel)"
    :aria-busy="Boolean(busyLabel) || undefined"
    :class="`${buttonClass(variant, size)} ${className}`"
  >
    <slot>{{ busyLabel }}</slot>
  </button>
</template>

<script setup>
import { buttonClass } from './buttonClass'

defineProps({
  variant: { type: String, default: 'primary' },
  size: { type: String, default: 'md' },
  busyLabel: { type: [String, Boolean], default: false },
  disabled: { type: Boolean, default: false },
  className: { type: String, default: '' },
})
</script>
