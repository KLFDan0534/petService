import { mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import ThemeToggle from '@/petcare/layouts/ThemeToggle.vue'
import { useAppStore } from '@/stores/app'

it('主题按钮切换明暗模式并更新读屏提示', async () => {
  const pinia = createPinia()
  const store = useAppStore(pinia)
  store.setTheme('light')
  const wrapper = mount(ThemeToggle, { global: { plugins: [pinia] } })
  expect(wrapper.attributes('aria-label')).toBe('换成深色')
  await wrapper.trigger('click')
  expect(store.theme).toBe('dark')
  expect(wrapper.attributes('aria-label')).toBe('换成浅色')
  await wrapper.trigger('click')
  expect(store.theme).toBe('light')
  expect(wrapper.attributes('aria-label')).toBe('换成深色')
})
