<template>
  <div class="loading" role="status" aria-live="polite" :aria-label="text || '加载中...'">
    <div class="spinner"></div>
    <p>{{ text || '加载中...' }}</p>
  </div>
</template>

<script setup>
defineProps({ text: String })
</script>

<style scoped>
.spinner {
  width: 24px;
  height: 24px;
  margin: 0 auto var(--space-2);
  border: 2px solid var(--ref-line);
  border-top-color: var(--ref-brand);
  border-radius: var(--radius-full);
  animation: spin 0.7s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
