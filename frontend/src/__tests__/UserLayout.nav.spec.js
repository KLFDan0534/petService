import { readFileSync } from 'fs'
import { resolve } from 'path'
import { mount, RouterLinkStub } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import UserLayout from '@/components/layout/UserLayout.vue'
import { useAuthStore } from '@/stores/auth'

const mocks = vi.hoisted(() => ({
  routerPush: vi.fn(),
  routerReplace: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({
    push: mocks.routerPush,
    replace: mocks.routerReplace,
    currentRoute: { value: { name: 'Dashboard', fullPath: '/dashboard' } },
  }),
}))

function createAuthenticatedPinia(roles) {
  const pinia = createPinia()
  setActivePinia(pinia)
  const authStore = useAuthStore()
  authStore.token = 'test-token'
  authStore.user = {
    id_wsh: 1,
    username_wsh: 'owner',
    nickname_wsh: '宠物主人',
    roles_wsh: roles || ['ROLE_USER', 'ROLE_ADMIN', 'ROLE_KEEPER'],
  }
  return pinia
}

function mountLayout(roles) {
  const pinia = createAuthenticatedPinia(roles)
  return mount(UserLayout, {
    global: {
      plugins: [pinia],
      stubs: {
        MessageIndicator: true,
        RouterLink: RouterLinkStub,
        ThemeToggle: true,
        AppIcon: { template: '<span class="el-icon-stub"><slot /></span>' },
        'el-icon': { template: '<span class="el-icon-stub"><slot /></span>' },
      },
    },
  })
}

// 这一组看的是顶部导航的取舍：哪些入口被拿掉了、哪些还留着，以及无障碍有没有落下
describe('UserLayout 顶部导航栏', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.clearAllMocks()
  })

  it('不渲染「附近商户」导航链接', () => {
    const wrapper = mountLayout()
    const links = wrapper.findAll('.user-nav a')
    expect(links.map(l => l.text())).not.toContain('附近商户')
  })

  it('不渲染顶部「预约服务」按钮', () => {
    const wrapper = mountLayout()
    expect(wrapper.find('.header-booking').exists()).toBe(false)
  })

  // 退出按钮现在只剩一个图标，光看图标不知道是啥，所以要另外挂 aria-label 和 title 让人能认出来
  it('退出按钮只保留图标,不包含「退出」文字', () => {
    const wrapper = mountLayout()
    const logoutBtn = wrapper.find('.header-logout')
    expect(logoutBtn.exists()).toBe(true)
    expect(logoutBtn.text()).not.toContain('退出')
    expect(logoutBtn.find('.el-icon-stub').exists()).toBe(true)
  })

  it('退出按钮带 aria-label 与 title 保持可访问性', () => {
    const wrapper = mountLayout()
    const logoutBtn = wrapper.find('.header-logout')
    expect(logoutBtn.attributes('aria-label')).toBe('退出登录')
    expect(logoutBtn.attributes('title')).toBe('退出登录')
  })

  it('导航链接(首页/预约服务等)仍然保留', () => {
    const wrapper = mountLayout()
    const links = wrapper.findAll('.user-nav a')
    const texts = links.map(l => l.text().trim())
    expect(texts).toContain('首页')
    expect(texts).toContain('预约服务')
    expect(texts).toContain('管理后台')
  })

  // 这条其实只确认了外壳元素在不在，真正的三列布局在下面读 CSS 的那组里查
  it('shell 使用三列 grid 布局(grid-template-columns 三列),中间列绝对居中', () => {
    const wrapper = mountLayout()
    const shell = wrapper.get('.user-header-shell')
    expect(shell.exists()).toBe(true)
  })

  it('未登录时展示登录/注册按钮', () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const authStore = useAuthStore()
    authStore.token = null
    authStore.user = null
    const wrapper = mount(UserLayout, {
      global: {
        plugins: [pinia],
        stubs: {
          MessageIndicator: true,
          RouterLink: RouterLinkStub,
          ThemeToggle: true,
          AppIcon: { template: '<span class="el-icon-stub"><slot /></span>' },
          'el-icon': { template: '<span class="el-icon-stub"><slot /></span>' },
        },
      },
    })
    const login = wrapper.findAll('.user-header-end a').map(l => l.text())
    expect(login).toContain('登录')
    expect(login).toContain('注册')
  })
})

// 导航外壳应保持稳定、可预测，不再依赖滚动测量和玻璃胶囊动画。
describe('UserLayout 导航样式规则', () => {
  let css
  beforeAll(() => {
    const file = resolve(__dirname, '../components/layout/UserLayout.vue')
    css = readFileSync(file, 'utf8').split('<style scoped>')[1].split('</style>')[0]
  })

  it('使用稳定的 sticky 顶栏和项目暖色画布', () => {
    expect(css).toMatch(/\.user-header \{[\s\S]*?position: sticky;[\s\S]*?top: 0;/)
    expect(css).toMatch(/\.user-header \{[\s\S]*?background: var\(--ref-canvas\);/)
    expect(css).toMatch(/\.user-header \{[\s\S]*?border-bottom: 1px solid var\(--ref-line\);/)
  })

  it('不再使用滚动触发的悬浮胶囊和玻璃拟态', () => {
    expect(css).not.toContain('user-header-scrolled')
    expect(css).not.toContain('backdrop-filter: blur(20px)')
    expect(css).not.toMatch(/\.user-header-shell \{[^}]*border-radius: 999px/)
  })

  it('桌面布局使用对称三列 grid', () => {
    expect(css).toMatch(/\.user-header-shell \{[\s\S]*?grid-template-columns: minmax\(0, 1fr\) auto minmax\(0, 1fr\);/)
    expect(css).toMatch(/\.user-nav \{[\s\S]*?grid-column: 2;/)
    expect(css).toMatch(/\.user-logo \{[\s\S]*?grid-column: 1;/)
    expect(css).toMatch(/\.user-header-right \{[\s\S]*?grid-column: 3;/)
  })

  it('脚本不测量滚动位置或导航宽度', () => {
    const script = readFileSync(resolve(__dirname, '../components/layout/UserLayout.vue'), 'utf8')
    expect(script).not.toContain('window.scrollY')
    expect(script).not.toContain('MutationObserver')
    expect(script).not.toContain('getBoundingClientRect')
  })

  it('窄屏使用简单菜单切换', () => {
    expect(css).toMatch(/@media \(max-width: 960px\) \{[\s\S]*?\.user-nav \{[\s\S]*?display: none;/)
    expect(css).toMatch(/@media \(max-width: 960px\) \{[\s\S]*?\.header-menu-toggle \{[\s\S]*?display: grid;/)
  })
})
