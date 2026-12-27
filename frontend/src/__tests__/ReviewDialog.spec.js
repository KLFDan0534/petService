import { flushPromises, mount } from '@vue/test-utils'
import ReviewDialog from '@/components/order/ReviewDialog.vue'
import { createRating, getMyRatingsByOrder } from '@/api/rating'

vi.mock('@/api/rating', () => ({ createRating: vi.fn(), getMyRatingsByOrder: vi.fn() }))
const order = { id_wsh: 100, merchant_id_wsh: 1, keeper_id_wsh: 2, service_id_wsh: 3 }
async function open(existing = [], data = order) {
  vi.resetAllMocks()
  getMyRatingsByOrder.mockResolvedValue({ code: 200, data: existing })
  createRating.mockResolvedValue({ code: 200 })
  const wrapper = mount(ReviewDialog, { props: { order: data } })
  await flushPromises()
  return wrapper
}
async function submit(wrapper) {
  await wrapper.get('.app-btn--primary').trigger('click')
  await flushPromises()
}

it('服务在上、照护师在下，独立打星和留言；部分失败只重试未成功的一项', async () => {
  const w = await open()
  const rows = w.findAll('.review-row')
  expect(rows.map(r => r.attributes('data-type'))).toEqual(['service', 'keeper'])
  await submit(w)
  expect(createRating).not.toHaveBeenCalled()
  for (const [i, row] of rows.entries()) {
    await row.findAll('.star')[i + 3].trigger('click')
    await row.get('textarea').setValue(['环境好', '很细心'][i])
  }
  createRating.mockResolvedValueOnce({ code: 200 }).mockResolvedValueOnce({ code: 400, message: '请重试' })
  await submit(w)
  expect(w.text()).toContain('请重试')
  expect(w.emitted('close')).toBeUndefined()
  expect(rows[0].get('.star').attributes('disabled')).toBeDefined()
  await submit(w)
  const service = { order_id_wsh: 100, target_id_wsh: 3, target_type_wsh: 'service', score_wsh: 4, content_wsh: '环境好' }
  const keeper = { order_id_wsh: 100, target_id_wsh: 2, target_type_wsh: 'keeper', score_wsh: 5, content_wsh: '很细心' }
  expect(createRating.mock.calls).toEqual([[service], [keeper], [keeper]])
  expect(w.emitted('reviewed')).toHaveLength(1)
})

it('已评项目回显原文，只补评照护师', async () => {
  const w = await open([{ target_type_wsh: 'service', score_wsh: 5, content_wsh: '环境很好' }])
  expect(w.text()).toContain('环境很好')
  await w.get('[data-type=keeper] .star').trigger('click')
  await submit(w)
  expect(createRating).toHaveBeenCalledTimes(1)
  expect(createRating.mock.calls[0][0].target_type_wsh).toBe('keeper')
})

it('没有照护师时只显示服务评价', async () => {
  const w = await open([], { ...order, keeper_id_wsh: null })
  expect(w.findAll('.review-row')).toHaveLength(1)
  await w.get('.star').trigger('click')
  await submit(w)
  expect(w.emitted('close')).toHaveLength(1)
})

it('同时有服务和照护师时，不会只评一项就静默关闭', async () => {
  const w = await open()
  const rows = w.findAll('.review-row')

  await rows[0].get('.star').trigger('click')
  await submit(w)

  expect(createRating).not.toHaveBeenCalled()
  expect(w.emitted('close')).toBeUndefined()
  expect(w.text()).toContain('请先为照护师打星')

  await rows[1].get('.star').trigger('click')
  await submit(w)

  expect(createRating).toHaveBeenCalledTimes(2)
  expect(w.emitted('close')).toHaveLength(1)
})
