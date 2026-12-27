<template>
  <div class="empty-state" role="status">
    <div class="icon" aria-hidden="true">{{ icon || '空' }}</div>
    <h3>{{ title || '暂无内容' }}</h3>
    <p v-if="description">{{ description }}</p>
    <div v-if="$slots.default" class="empty-state__actions">
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({ icon: String, title: String, description: String })
</script>

<style scoped>
.empty-state__actions {
  margin-top: var(--space-3);
}
</style>
