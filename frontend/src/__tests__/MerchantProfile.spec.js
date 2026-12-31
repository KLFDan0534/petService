import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import MerchantProfile from '@/views/merchant/MerchantProfile.vue'
import request from '@/utils/request'

vi.mock('@/utils/request', () => ({ default: { get: vi.fn(), put: vi.fn(), post: vi.fn() } }))
vi.mock('vue-router', () => ({ useRouter: () => ({}) }))
vi.mock('@/composables/useAmapLocation', () => ({
  searchAmapAddress: async () => [], getCurrentAddress: vi.fn(), loadAmap: vi.fn(), reverseGeocodeDetail: vi.fn(),
}))

it('编辑门店时保留原坐标，改地址后不能提交旧坐标', async () => {
  const store = { id_wsh: 3, name_wsh: '门店', phone_wsh: '010-0000', address_wsh: '原址', latitude_wsh: 31, longitude_wsh: 120 }
  request.get.mockResolvedValue({ code: 200, data: store })
  request.put.mockResolvedValue({ code: 200 })
  const page = mount(MerchantProfile, { global: { plugins: [createPinia()], stubs: { AppIcon: true } } })
  await flushPromises()
  const submit = () => page.get('form').trigger('submit')
  await submit()
  await flushPromises()
  expect(request.put).toHaveBeenCalledWith('/merchants/3', expect.objectContaining({ latitude_wsh: 31, longitude_wsh: 120 }))
  await page.get('#merchant-address').setValue('新址')
  await submit()
  expect(request.put).toHaveBeenCalledTimes(1)
  expect(page.get('[role=alert]').text()).toContain('经纬度')
  await page.get('#merchant-latitude').setValue('32')
  await page.get('#merchant-longitude').setValue('121')
  await submit()
  expect(request.put).toHaveBeenLastCalledWith('/merchants/3', expect.objectContaining({
    address_wsh: '新址', latitude_wsh: 32, longitude_wsh: 121,
  }))
  await flushPromises()
  page.unmount()
})
