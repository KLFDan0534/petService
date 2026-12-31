import { flushPromises, mount } from '@vue/test-utils'
import { reactive } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import AdminLayout from '@/components/layout/AdminLayout.vue'
import { useAuthStore } from '@/stores/auth'
import { getCurrentUser } from '@/api/auth'
vi.mock('vue-router', () => ({ useRouter: () => ({}), useRoute: () => ({ path: '/admin/users' }) }))
vi.mock('@/router', () => ({ resetDynamicRoutes: vi.fn() }))
vi.mock('@/stores/auth', () => ({ useAuthStore: vi.fn() }))
vi.mock('@/api/auth', () => ({ getCurrentUser: vi.fn() }))

it('后台两处头像同步刷新，旧地址走代理，加载失败显示昵称首字', async () => {
  setActivePinia(createPinia())
  const auth = reactive({ isAdmin: true, user: { nickname_wsh: '管理员' } })
  useAuthStore.mockReturnValue(auth)
  getCurrentUser.mockResolvedValue({ code: 200, data: { avatar_wsh: 'http://localhost:9000/pet/avatars/a.jpg' } })
  const w = mount(AdminLayout, { global: { stubs: { MessageIndicator: true, ThemeToggle: true, RouterLink: true } } })
  await flushPromises()
  const images = w.findAll('img')
  expect(images.map(i => i.attributes('src'))).toEqual(['/minio/pet/avatars/a.jpg','/minio/pet/avatars/a.jpg'])
  await images[0].trigger('error')
  expect(w.get('.sidebar-avatar').text()).toBe('管')
  expect(w.get('.user-avatar').text()).toBe('管')
  auth.user.avatar_wsh = '/minio/pet/avatars/b.jpg'
  await flushPromises()
  expect(w.get('.sidebar-avatar img').attributes('src')).toBe('/minio/pet/avatars/b.jpg')
})
