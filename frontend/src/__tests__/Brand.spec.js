import { mount, RouterLinkStub } from '@vue/test-utils'
import Brand from '@/petcare/layouts/Brand.vue'

describe('Brand.vue', () => {
  it('把左上角 logo 图标和名字合并成返回首页的单个链接', () => {
    const wrapper = mount(Brand, {
      global: { stubs: { RouterLink: RouterLinkStub } },
    })

    const link = wrapper.getComponent(RouterLinkStub)
    expect(link.props('to')).toBe('/dashboard')
    expect(link.attributes('aria-label')).toBe('返回栖屿宠护首页')
    expect(link.find('img').attributes('src')).toBe('/logo.svg')
    expect(link.text()).toContain('栖屿宠护')
  })
})
