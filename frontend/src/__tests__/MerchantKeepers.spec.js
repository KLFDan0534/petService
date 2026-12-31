import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import MerchantKeepers from '@/views/merchant/MerchantKeepers.vue'
import request from '@/utils/request'

vi.mock('@/utils/request', () => ({ default: { get: vi.fn(), put: vi.fn() } }))

async function mountPage() {
  const data = {
    '/merchants/my': { id_wsh: 3, default_max_pets_wsh: 10 },
    '/keepers/merchant/3': [{ id_wsh: 1, max_pets_wsh: 4, status_wsh: 1 }, { id_wsh: 2, max_pets_wsh: 10, status_wsh: 1 }],
    '/keeper-attendance/merchant/today': [
      { keeper_id_wsh: 1 }, { keeper_id_wsh: 1, check_out_at_wsh: '12:00' },
      { keeper_id_wsh: 2, check_out_at_wsh: '15:00' },
    ],
  }
  request.get.mockImplementation(async url => ({ code: 200, data: data[url] || [] }))
  request.put.mockReset().mockResolvedValue({ code: 200 })
  const page = mount(MerchantKeepers, { global: { plugins: [createPinia()] } })
  await flushPromises()
  return page
}

const inputs = page => page.findAll('input[type="number"]')
const values = page => inputs(page).map(input => input.element.value)

it('修改默认上限保留现有人员的值，拒绝小数并在保存失败时还原', async () => {
  const page = await mountPage()
  await inputs(page)[0].setValue('8')
  await flushPromises()
  expect(request.put).toHaveBeenCalledWith('/merchants/3', { default_max_pets_wsh: 8 })
  await inputs(page)[0].setValue('2.5')
  expect(request.put).toHaveBeenCalledTimes(1)
  request.put.mockResolvedValueOnce({ code: 400 })
  await inputs(page)[1].setValue('7')
  await flushPromises()
  expect(values(page)).toEqual(['8', '4', '10'])
})

it('连续修改两人时分别保存，先发出的请求可以后完成', async () => {
  const page = await mountPage()
  const [, first, second] = inputs(page)
  const pending = Promise.withResolvers()
  request.put.mockReturnValueOnce(pending.promise)
  await first.setValue('5')
  await second.setValue('6')
  await flushPromises()
  expect(values(page)).toEqual(['10', '5', '6'])
  const editing = inputs(page)[2]
  editing.element.value = '7'
  await editing.trigger('input')
  pending.resolve({ code: 200 })
  await flushPromises()
  expect(request.put.mock.calls).toEqual([
    ['/keepers/1/max-pets', { max_pets_wsh: 5 }],
    ['/keepers/2/max-pets', { max_pets_wsh: 6 }],
  ])
  expect(values(page)).toEqual(['10', '5', '7'])
})

it('调额后采用服务端返回的最新状态，已签退的人不显示可接单', async () => {
  const page = await mountPage()
  const status = () => page.findAll('[aria-label="本店寄养员"] tbody td:nth-child(5)').map(cell => cell.text())
  expect(status()).toEqual(['在线', '已下班不可接单'])
  request.put.mockResolvedValueOnce({ code: 200, data: { max_pets_wsh: 2, status_wsh: 4 } })
  await inputs(page)[1].setValue('2')
  await flushPromises()
  expect(status()[0]).toBe('忙碌')
  request.put.mockResolvedValueOnce({ code: 200, data: { max_pets_wsh: 5, status_wsh: 1 } })
  await inputs(page)[1].setValue('5')
  await flushPromises()
  expect(status()[0]).toBe('在线')
})
