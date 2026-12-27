<template>
  <div class="tl" :style="vars" aria-hidden="true" />
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  tier: { type: Object, required: true },
})

// 只保留一层静态金属反光，不再跟随指针或叠加颗粒。
const vars = computed(() => {
  const [high = '#FFFFFF', mid = '#D8D8D8', shade = '#8A8A8A'] = props.tier?.metal || []
  return {
    '--tl-high': high,
    '--tl-mid': mid,
    '--tl-shade': shade,
  }
})
</script>

<style scoped>
.tl {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  pointer-events: none;
  background:
    linear-gradient(
      135deg,
      color-mix(in srgb, var(--tl-high) 42%, transparent) 0%,
      color-mix(in srgb, var(--tl-mid) 14%, transparent) 34%,
      transparent 56%,
      color-mix(in srgb, var(--tl-shade) 16%, transparent) 100%
    );
  box-shadow:
    inset 0 1px 0 color-mix(in srgb, var(--tl-high) 72%, transparent),
    inset 0 -1px 0 color-mix(in srgb, var(--tl-shade) 24%, transparent);
}
</style>
