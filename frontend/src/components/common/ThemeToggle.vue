<template>
  <button
    class="theme-toggle"
    type="button"
    :aria-label="label"
    :title="label"
    @click="appStore.toggleTheme()"
  >
    <AppIcon aria-hidden="true">
      <Moon v-if="appStore.isDarkTheme" />
      <Sunny v-else />
    </AppIcon>
  </button>
</template>

<script setup>
import { computed } from 'vue'
import { Moon, Sunny } from '@element-plus/icons-vue'
import { useAppStore } from '@/stores/app'

// 主题存在 localStorage 的 pet-service-theme 里，切换时改 html 上的 data-theme 和 .dark
const appStore = useAppStore()
// 提示语跟着当前主题反过来：暗色时提示切回亮色
const label = computed(() => appStore.isDarkTheme ? '切换到日间主题' : '切换到夜间主题')
</script>

<style scoped>
/* 界面9 IconButton：44 圆钮，无描边，悬停 sunken 底 */
.theme-toggle {
  display: grid;
  width: var(--control-height);
  height: var(--control-height);
  place-items: center;
  color: var(--ref-ink);
  background: transparent;
  border: 2px solid transparent;
  border-radius: var(--radius-full);
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast);
}

.theme-toggle:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}
</style>
