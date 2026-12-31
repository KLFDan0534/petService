import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises, RouterLinkStub } from '@vue/test-utils'
import MyReviews from '@/views/user/MyReviews.vue'
import { parentOf } from '@/petcare/lib/nav'

const state = vi.hoisted(() => ({ response: { code: 200, data: [] } }))

vi.mock('@/api/service', () => ({
  getMyServiceComments: vi.fn(() => Promise.resolve(state.response)),
}))

function mountMyReviews() {
  return mount(MyReviews, {
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
}

describe('MyReviews page', () => {
  beforeEach(() => {
    state.response = { code: 200, data: [] }
  })

  it('shows score, content, merchant reply and related links', async () => {
    state.response = {
      code: 200,
      data: [{
        id_wsh: 11,
        order_id_wsh: 20,
        service_id_wsh: 5,
        service_name_wsh: '宠物寄养',
        score_wsh: 4,
        content_wsh: '照护细心',
        reply_wsh: '谢谢支持',
        created_at_wsh: '2026-12-28T10:00:00',
      }],
    }
    const wrapper = mountMyReviews()
    await flushPromises()

    expect(wrapper.text()).toContain('宠物寄养')
    expect(wrapper.text()).toContain('4 分')
    expect(wrapper.text()).toContain('照护细心')
    expect(wrapper.text()).toContain('商家回复')
    expect(wrapper.text()).toContain('谢谢支持')
    const links = wrapper.findAllComponents(RouterLinkStub).map(link => link.props('to'))
    expect(links).toContain('/services/5')
    expect(links).toContain('/orders/20')
  })

  it('shows empty state pointing to orders', async () => {
    const wrapper = mountMyReviews()
    await flushPromises()

    expect(wrapper.text()).toContain('这里还没有评价')
    const links = wrapper.findAllComponents(RouterLinkStub).map(link => link.props('to'))
    expect(links).toContain('/orders')
  })

  it('belongs to orders so the shared layout renders the back button', () => {
    expect(parentOf('/my-reviews')).toBe('/orders')
  })
})
