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
/* 界面9 加载动效：爪印一步一步走，min-h 撑起区域，减少动画时关闭 */
.spinner {
  display: grid;
  width: 56px;
  height: 56px;
  margin: 0 auto var(--space-3);
  place-items: center;
}

.spinner::before,
.spinner::after {
  content: '🐾';
  font-size: 28px;
  animation: paw-step 1.2s var(--ease-out) infinite;
}

.spinner::after {
  animation-delay: 0.3s;
}

@keyframes paw-step {
  0%, 100% {
    opacity: 1;
    transform: translateX(0);
  }
  50% {
    opacity: 0.5;
    transform: translateX(10px);
  }
}
</style>
