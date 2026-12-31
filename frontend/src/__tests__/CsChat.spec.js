import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import CsChat from '@/views/cs/CsChat.vue'
import { useAuthStore } from '@/stores/auth'
import { useCsChatStore } from '@/stores/csChat'
import { getCsConversations } from '@/api/csWorkbench'
import { getConversations, sendChatMessage, markConversationRead } from '@/api/chat'
import { uploadFileToDirectory } from '@/api/file'

const route = vi.hoisted(() => ({ query: {} }))
vi.mock('vue-router', () => ({ useRoute: () => route }))
vi.mock('@/api/csWorkbench', () => ({ getCsConversations: vi.fn() }))
vi.mock('@/api/chat', () => ({
  getMyConversations: vi.fn(), getConversations: vi.fn(), sendChatMessage: vi.fn(), markConversationRead: vi.fn(),
}))
vi.mock('@/api/file', () => ({ uploadFileToDirectory: vi.fn() }))

const ok = data => ({ code: 200, data })
const chat = { other_user_id_wsh: 5, order_id_wsh: 42, other_user_name_wsh: '宠物主人' }
let wrapper, stream

beforeEach(() => {
  vi.clearAllMocks()
  route.query = {}
  setActivePinia(createPinia())
  const auth = useAuthStore()
  auth.user = { id_wsh: 9, roles_wsh: ['CUSTOMER_SERVICE'] }
  auth.token = 'test'
  vi.stubGlobal('EventSource', class extends EventTarget {
    constructor() { super(); stream = this }
    close() {}
  })
  getCsConversations.mockResolvedValue(ok([{ ...chat }]))
  getConversations.mockResolvedValue(ok([]))
  markConversationRead.mockResolvedValue(ok(null))
})

afterEach(() => {
  wrapper.unmount()
  useCsChatStore().disconnect()
  vi.unstubAllGlobals()
})

it('旧业务链接不打开投诉、工单或私人对话，客服只接收会话提醒', async () => {
  route.query = { bizType: 'complaint', bizId: '3', userId: '5' }
  wrapper = mount(CsChat)
  await flushPromises()
  expect(getCsConversations).toHaveBeenCalledOnce()
  expect(getConversations).not.toHaveBeenCalled()
  expect(wrapper.text()).not.toMatch(/投诉|工单|证据/)
  expect(wrapper.find('.chat-input').exists()).toBe(false)

  const data = JSON.stringify({ from_user_id_wsh: 5, to_user_id_wsh: 9, order_id_wsh: 42, content_wsh: '你好' })
  stream.dispatchEvent(new MessageEvent('thread-message', { data }))
  expect(useCsChatStore().incomingNotice).toBeNull()
  stream.dispatchEvent(new MessageEvent('chat-message', { data }))
  expect(useCsChatStore().incomingNotice).toMatchObject({ userId: 5, orderId: 42, preview: '你好' })
})

it('当前订单的会话直接已读，同一用户另一单的消息单独提醒', async () => {
  route.query = { userId: '5', orderId: '42' }
  wrapper = mount(CsChat)
  await flushPromises()
  const sendEvent = order => stream.dispatchEvent(new MessageEvent('chat-message', {
    data: JSON.stringify({ from_user_id_wsh: 5, to_user_id_wsh: 9, order_id_wsh: order, content_wsh: `消息${order}` }),
  }))
  sendEvent(42)
  expect(useCsChatStore().incomingNotice).toBeNull()
  sendEvent(43)
  await flushPromises()
  expect(markConversationRead).toHaveBeenCalledOnce()
  expect(markConversationRead).toHaveBeenCalledWith({ other_user_id_wsh: 5, order_id_wsh: 42 })
  expect(useCsChatStore().incomingNotice).toMatchObject({ userId: 5, orderId: 43 })
  expect(wrapper.get('.message-box').text()).toContain('消息42')
  expect(wrapper.get('.message-box').text()).not.toContain('消息43')
})

it('客服通过会话发送图片和文字，保留订单号', async () => {
  uploadFileToDirectory.mockResolvedValue(ok({ url_wsh: '/photo.png' }))
  sendChatMessage.mockImplementation(async body => ok({ ...body, id_wsh: body.type_wsh === 'image' ? 1 : 2 }))
  wrapper = mount(CsChat)
  await flushPromises()
  await wrapper.get('.conv-item').trigger('click')
  await flushPromises()
  expect(getConversations).toHaveBeenCalledWith({ otherUserId: 5, orderId: 42 })
  const input = wrapper.get('.chat-file-input')
  Object.defineProperty(input.element, 'files', { value: [new File(['one'], 'one.png', { type: 'image/png' })] })
  await input.trigger('change')
  await flushPromises()
  await wrapper.get('.chat-input input.form-control').setValue('请查收')
  await wrapper.get('.chat-input .btn-primary').trigger('click')
  await flushPromises()
  const to = { order_id_wsh: 42, to_user_id_wsh: 5 }
  expect(sendChatMessage.mock.calls.map(([body]) => body)).toMatchObject([
    { ...to, type_wsh: 'image', file_url_wsh: '/photo.png' },
    { ...to, type_wsh: 'text', content_wsh: '请查收' },
  ])
  expect(wrapper.get('.message-box').text()).toContain('请查收')
})
