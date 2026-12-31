import { mount } from '@vue/test-utils'
import BannerStrip from '@/petcare/ui/BannerStrip.vue'

it('切换广告时保留正常外链并拒绝不安全的链接', async () => {
  const banners = [
    { id_wsh: 1, title_wsh: '夏日寄养优惠', link_url_wsh: 'https://example.com/summer' },
    { id_wsh: 2, title_wsh: '新客美容体验', link_url_wsh: 'javascript:alert(1)' },
  ]
  const wrapper = mount(BannerStrip, { props: { banners } })
  expect(wrapper.get('a').text()).toBe('夏日寄养优惠')
  expect(wrapper.get('a').attributes('href')).toBe('https://example.com/summer')
  await wrapper.get('button[aria-label="下一条广告"]').trigger('click')
  expect(wrapper.text()).toContain('新客美容体验')
  expect(wrapper.find('a').exists()).toBe(false)
  wrapper.unmount()
})
