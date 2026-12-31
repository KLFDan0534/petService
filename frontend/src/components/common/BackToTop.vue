<template>
  <button
    v-if="visible"
    type="button"
    class="back-to-top"
    :aria-label="`回到顶部（已浏览 ${percent}%）`"
    :title="`回到顶部（${percent}%）`"
    @click="toTop"
  >
    <svg class="back-to-top__ring" viewBox="0 0 44 44" aria-hidden="true">
      <circle class="back-to-top__track" cx="22" cy="22" r="19" />
      <circle
        class="back-to-top__progress"
        cx="22"
        cy="22"
        r="19"
        :stroke-dasharray="CIRCUMFERENCE"
        :stroke-dashoffset="CIRCUMFERENCE * (1 - progress)"
      />
    </svg>
    <AppIcon aria-hidden="true"><Top /></AppIcon>
  </button>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { Top } from '@element-plus/icons-vue'
import AppIcon from '@/components/common/AppIcon.vue'

const RADIUS = 19
const CIRCUMFERENCE = 2 * Math.PI * RADIUS

const progress = ref(0)
const visible = ref(false)
let ticking = false

const percent = computed(() => Math.round(progress.value * 100))

function update() {
  ticking = false
  const doc = document.documentElement
  const scrollTop = window.scrollY || doc.scrollTop || 0
  const max = Math.max(0, doc.scrollHeight - window.innerHeight)
  progress.value = max > 0 ? Math.min(1, Math.max(0, scrollTop / max)) : 0
  // 下滑足够距离（约 3/4 屏，至少 360px）才出现，避免刚滚动就弹出
  const minScroll = Math.max(360, window.innerHeight * 0.75)
  visible.value = max > minScroll && scrollTop > minScroll
}

function onScroll() {
  if (ticking) return
  ticking = true
  window.requestAnimationFrame(update)
}

function toTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('resize', onScroll)
  update()
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('resize', onScroll)
})
</script>

<style scoped>
.back-to-top {
  position: fixed;
  right: var(--space-6);
  bottom: var(--space-6);
  z-index: var(--z-fixed, 40);
  display: grid;
  width: 48px;
  height: 48px;
  place-items: center;
  padding: 0;
  color: var(--ref-ink);
  background: var(--ref-surface);
  border: 0;
  border-radius: 50%;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.16);
  cursor: pointer;
  transition: transform 160ms ease, color 160ms ease;
}

.back-to-top:hover {
  color: var(--ref-brand);
  transform: translateY(-2px);
}

.back-to-top__ring {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  transform: rotate(-90deg);
}

.back-to-top__track,
.back-to-top__progress {
  fill: none;
  stroke-width: 3;
}

.back-to-top__track {
  stroke: var(--ref-line);
}

.back-to-top__progress {
  stroke: var(--ref-brand);
  stroke-linecap: round;
  transition: stroke-dashoffset 80ms linear;
}

.back-to-top :deep(.app-icon),
.back-to-top :deep(svg:not(.back-to-top__ring)) {
  position: relative;
  z-index: 1;
  font-size: 18px;
}

@media (max-width: 720px) {
  .back-to-top {
    right: var(--space-4);
    bottom: var(--space-4);
  }
}
</style>
