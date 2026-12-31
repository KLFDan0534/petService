<template>
  <div class="mx-auto w-full max-w-page px-gutter" :class="className">
    <slot />
  </div>
</template>

<script setup>
defineProps({
  className: { type: String, default: '' },
})
</script>
