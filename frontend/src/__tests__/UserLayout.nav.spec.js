import { mount, RouterLinkStub } from '@vue/test-utils'
import { createPinia } from 'pinia'
import UserLayout from '@/components/layout/UserLayout.vue'
import { useAuthStore } from '@/stores/auth'

vi.mock('vue-router', () => ({
  useRoute: () => ({ path: '/dashboard', meta: {} }),
  useRouter: () => ({ push: vi.fn() }),
}))

function mountLayout(roles) {
  const pinia = createPinia()
  const auth = useAuthStore(pinia)
  auth.token = roles ? 'test' : null
  auth.user = roles ? { roles_wsh: roles } : null
  return mount(UserLayout, {
    global: {
      plugins: [pinia],
      stubs: { RouterLink: RouterLinkStub, MessageMenu: true, AiMenu: true, ThemeToggle: true },
    },
  })
}

it('主导航标识当前页并只保留一个预约入口', () => {
  const nav = mountLayout().get('nav[aria-label="主导航"]')
  expect(nav.get('[aria-current="page"]').text()).toBe('首页')
  expect(nav.findAllComponents(RouterLinkStub).map(link => [link.text(), link.props('to')])).toEqual([
    ['首页', '/dashboard'], ['预约服务', '/services'], ['找门店', '/merchants'], ['AI 帮忙', '/ai'],
  ])
})

it('退出图标提供读屏名称和悬停提示', () => {
  const button = mountLayout(['OWNER']).get('button[aria-label="退出登录"]')
  expect(button.attributes('title')).toBe('退出登录')
  expect(button.text()).toBe('')
  expect(button.get('svg').attributes('aria-hidden')).toBe('true')
})

it.each([['ROLE_ADMIN', true], ['OWNER', false]])('根据 %s 权限显示桌面和抽屉的管理员入口', (role, show) => {
  const wrapper = mountLayout([role])
  const adminLinks = wrapper.findAllComponents(RouterLinkStub).filter(link => link.props('to') === '/admin/dashboard')
  expect(adminLinks.map(link => link.text())).toEqual(show ? ['管理后台', '管理后台'] : [])
})

it('访客登录链接带有返回地址，隐藏个人资料和退出入口', () => {
  const wrapper = mountLayout()
  const login = wrapper.findAllComponents(RouterLinkStub).find(link => link.text() === '登录')
  expect(login.props('to')).toBe('/login?redirect=%2Fdashboard')
  expect(wrapper.find('[aria-label="我的资料"]').exists()).toBe(false)
  expect(wrapper.find('[aria-label="退出登录"]').exists()).toBe(false)
})

it('窄屏菜单可展开，并在选择导航后关闭', async () => {
  const wrapper = mountLayout(['OWNER'])
  const menu = wrapper.get('[aria-label="打开导航"]')
  const dialog = wrapper.get('dialog').element
  dialog.showModal = () => { dialog.open = true }
  dialog.close = () => { dialog.open = false }
  expect(menu.attributes('aria-expanded')).toBe('false')
  await menu.trigger('click')
  expect(menu.attributes('aria-expanded')).toBe('true')
  await wrapper.get('nav[aria-label="全部导航"] a').trigger('click')
  expect(menu.attributes('aria-expanded')).toBe('false')
})
