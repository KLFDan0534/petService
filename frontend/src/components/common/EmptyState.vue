<template>
  <div class="empty-state" :class="{ 'empty-state--error': tone === 'error' }" role="status">
    <div class="icon" aria-hidden="true">{{ icon || '空' }}</div>
    <h3>{{ title || '暂无内容' }}</h3>
    <p v-if="description">{{ description }}</p>
    <div v-if="$slots.default" class="empty-state__actions">
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({ icon: String, title: String, description: String, tone: { type: String, default: 'empty' } })
</script>

<style scoped>
/* 界面9 StatePanel：整块色板 + 插画，色板与画的底色一致 */
.empty-state {
  display: grid;
  justify-items: center;
  gap: var(--space-2);
  padding: var(--space-10) var(--space-6);
  color: var(--on-tint);
  background: var(--tint-leaf);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble);
  text-align: center;
}

.empty-state--error {
  background: var(--tint-sun);
}

.empty-state .icon {
  display: grid;
  width: 56px;
  height: 56px;
  margin-bottom: var(--space-1);
  place-items: center;
  color: var(--on-tint);
  background: rgba(36, 28, 20, 0.08);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-full);
  font-size: var(--text-2xl);
}

.empty-state h3 {
  color: var(--on-tint);
  font-family: var(--font-cute);
  font-size: var(--text-section);
  font-weight: 400;
  line-height: 1.33;
}

.empty-state p {
  max-width: 56ch;
  color: var(--on-tint);
  font-size: var(--text-body);
  line-height: var(--leading-relaxed);
}

.empty-state__actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: var(--space-3);
  margin-top: var(--space-3);
}
</style>
