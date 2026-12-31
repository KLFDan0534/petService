import { computed } from 'vue'
import { useAppStore } from '@/stores/app'

/** 搬自导出稿 hooks/useTheme.ts：主题状态仍由项目 app store 持有（同一个 localStorage 键）。 */
export function useTheme() {
  const appStore = useAppStore()
  return computed(() => (appStore.isDarkTheme ? 'dark' : 'light'))
}

export function chooseTheme(theme) {
  const appStore = useAppStore()
  appStore.setTheme(theme === 'dark' ? 'dark' : 'light')
}
