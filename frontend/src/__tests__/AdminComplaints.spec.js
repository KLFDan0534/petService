import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { routeLocationKey } from 'vue-router'
import * as api from '@/api/complaint'
import AdminComplaints from '@/views/admin/AdminComplaints.vue'

vi.mock('@/api/complaint', () => ({
  getComplaints: vi.fn(), getComplaintEvidence: vi.fn(), getComplaintMessages: vi.fn(),
  acceptComplaint: vi.fn(), resolveComplaint: vi.fn(), rejectComplaint: vi.fn(),
}))

const ok = data => ({ code: 200, data })
const order = { order_no_wsh: 'ORD-42', order_status_wsh: 'completed' }
const complaint = {
  id_wsh: 1, owner_id_wsh: 6, status_wsh: 'pending', title_wsh: '寄养员投诉',
  target_type_wsh: 'keeper', target_id_wsh: 8, order_id_wsh: 42, evidence_summary_wsh: order,
  content_wsh: '投诉说明原文', images_wsh: '["/minio/proof.png","javascript:invalid"]',
}
const legacy = { id_wsh: 2, status_wsh: 'resolved', content_wsh: '旧投诉原文', result_wsh: '历史处理结果' }
let wrapper
const button = (name, i = 0) => wrapper.findAll('button').filter(item => item.text() === name)[i]
const dialog = () => wrapper.get('[role="dialog"]')

beforeEach(async () => {
  vi.resetAllMocks()
  api.getComplaints.mockResolvedValue(ok({ list: [complaint, legacy], total: 2 }))
  api.getComplaintMessages.mockResolvedValue(ok([]))
  wrapper = mount(AdminComplaints, { global: {
    plugins: [createPinia()], provide: { [routeLocationKey]: { query: { merchant_id_wsh: '7' } } },
  } })
  await flushPromises()
})

afterEach(() => wrapper.unmount())

it('查看原文、照片、订单双方对话和照护记录，无客服跳转或隐式门店筛选', async () => {
  expect(api.getComplaints.mock.calls[0][0]).not.toHaveProperty('merchant_id_wsh')
  expect(wrapper.text()).not.toContain('回复用户')
  api.getComplaintEvidence.mockResolvedValue(ok({
    summary_wsh: order,
    chat_messages_wsh: [
      { id_wsh: 3, from_user_id_wsh: 6, to_user_id_wsh: 9, content_wsh: '订单咨询' },
      { id_wsh: 4, from_user_id_wsh: 9, to_user_id_wsh: 6, content_wsh: '客服回复' },
    ],
    care_records_wsh: [{ id_wsh: 5, content_wsh: '照护记录内容' }],
  }))
  await button('查看证据').trigger('click')
  await flushPromises()
  for (const text of ['ORD-42', '寄养员 #8', '投诉说明原文', '投诉人', '订单咨询', '客服回复', '照护记录内容']) {
    expect(dialog().text()).toContain(text)
  }
  expect(dialog().findAll('a').map(link => link.attributes('href'))).toEqual(['/minio/proof.png'])
  expect(dialog().get('img').attributes('src')).toBe('/minio/proof.png')
})

it('无订单的旧投诉可查历史留言与结论，上一条投诉的迟到响应不会覆盖当前记录', async () => {
  let finish
  api.getComplaintEvidence.mockReturnValueOnce(new Promise(resolve => { finish = resolve })).mockResolvedValue(ok({}))
  api.getComplaintMessages.mockResolvedValueOnce(ok([])).mockResolvedValue(ok([{ id_wsh: 1, content_wsh: '旧留言' }]))
  await button('查看证据').trigger('click')
  await dialog().get('[aria-label="关闭"]').trigger('click')
  await button('查看证据', 1).trigger('click')
  await flushPromises()
  finish(ok({ summary_wsh: order, chat_messages_wsh: [{ id_wsh: 1, content_wsh: '上一单消息' }] }))
  await flushPromises()
  expect(api.getComplaintMessages).toHaveBeenLastCalledWith(2)
  for (const text of ['旧投诉原文', '旧留言', '历史处理结果']) expect(dialog().text()).toContain(text)
  expect(dialog().text()).not.toMatch(/上一单消息|ORD-42/)
  expect(dialog().find('textarea').exists()).toBe(false)
})

it('证据加载失败时保留原文和成功读取的留言，支持重试', async () => {
  api.getComplaintEvidence.mockResolvedValueOnce({ code: 400 }).mockResolvedValue(ok({ summary_wsh: order }))
  api.getComplaintMessages.mockResolvedValue(ok([{ id_wsh: 2, content_wsh: '保留留言' }]))
  await button('查看证据').trigger('click')
  await flushPromises()
  expect(dialog().get('[role="alert"]').text()).toContain('失败')
  expect(dialog().text()).toContain('投诉说明原文')
  expect(dialog().text()).toContain('保留留言')
  await button('重试').trigger('click')
  await flushPromises()
  expect(dialog().find('[role="alert"]').exists()).toBe(false)
  expect(dialog().text()).toContain('已完成')
})

it.each([['处理', 'resolveComplaint'], ['驳回', 'rejectComplaint']])('%s必须手填意见且防止重复提交', async (action, method) => {
  let finish
  api[method].mockReturnValue(new Promise(resolve => { finish = resolve }))
  await button(action).trigger('click')
  const submit = button('确认' + action)
  expect(submit.element.disabled).toBe(true)
  await dialog().get('textarea').setValue('   ')
  expect(submit.element.disabled).toBe(true)
  await dialog().get('textarea').setValue(' 核实结论 ')
  await submit.trigger('click')
  expect(submit.element.disabled).toBe(true)
  await submit.trigger('click')
  expect(api[method]).toHaveBeenCalledTimes(1)
  expect(api[method]).toHaveBeenCalledWith(1, '核实结论')
  finish(ok({}))
  await flushPromises()
  expect(wrapper.find('[role="dialog"]').exists()).toBe(false)
})
