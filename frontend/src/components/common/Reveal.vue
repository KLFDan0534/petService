<template>
  <component :is="tag" class="reveal">
    <slot />
  </component>
</template>

<script setup>
// Kept as a compatibility wrapper for the editorial home page.
// Content is visible immediately; reveal motion must never gate readability.
defineProps({
  tag: { type: String, default: 'div' },
  delay: Number,
  y: Number,
  blur: Boolean,
  once: Boolean,
})
</script>

<style scoped>
.reveal {
  display: block;
}
</style>
