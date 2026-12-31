<template>
  <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" :class="className">
    <ellipse cx="5" cy="11" rx="2.2" ry="2.9" transform="rotate(-24 5 11)" />
    <ellipse cx="9.4" cy="6.4" rx="2.2" ry="3.1" transform="rotate(-8 9.4 6.4)" />
    <ellipse cx="14.8" cy="6.4" rx="2.2" ry="3.1" transform="rotate(8 14.8 6.4)" />
    <ellipse cx="19" cy="11" rx="2.2" ry="2.9" transform="rotate(24 19 11)" />
    <path d="M12 11.5c3 0 5.8 3.6 5.8 6 0 2-1.6 2.8-3 2.6-1-.1-1.800-.5-2.800-.5s-1.800.4-2.800.5c-1.400.2-3-.6-3-2.600 0-2.400 2.800-6 5.800-6z" />
  </svg>
</template>

<script setup>
defineProps({
  className: { type: String, default: 'size-5' },
})
</script>
