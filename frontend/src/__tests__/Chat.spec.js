import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import { useCsChatStore } from '@/stores/csChat'
import { useChat } from '@/composables/useChat'
import { useMerchantCs } from '@/composables/useMerchantCs'
import { getCsConversations } from '@/api/csWorkbench'
import { contactMerchantCs, getMyConversations, getConversations, markConversationRead, sendChatMessage } from '@/api/chat'
import { parseImages } from '@/utils/media'

const push = vi.fn()
vi.mock('vue-router', () => ({ useRoute: () => ({}), useRouter: () => ({ push }) }))
vi.mock('@/api/chat', () => ({ contactMerchantCs: vi.fn(), getMyConversations: vi.fn(), getConversations: vi.fn(), markConversationRead: vi.fn(), sendChatMessage: vi.fn() }))
vi.mock('@/api/csWorkbench', () => ({ getCsConversations: vi.fn() }))

const ok = data => ({ code: 200, data })
const contact = order => ({ other_user_id_wsh: 2, order_id_wsh: order })
const incoming = (order, id) => ({ order_id_wsh: order, message_id_wsh: id, from_user_id_wsh: 2, to_user_id_wsh: 1 })

beforeEach(() => {
  setActivePinia(createPinia())
  useAuthStore().user = { id_wsh: 1 }
  vi.clearAllMocks()
  getMyConversations.mockResolvedValue(ok([]))
  getCsConversations.mockImplementation(async () => ok([]))
  getConversations.mockResolvedValue(ok([]))
  markConversationRead.mockResolvedValue(ok(null))
  sendChatMessage.mockImplementation(async data => ok({ ...data, id_wsh: 99 }))
})

it('商家个人会话只请求自己的列表，客服台使用独立接口', async () => {
  useAuthStore().user = { id_wsh: 1, roles_wsh: ['MERCHANT'] }
  await useChat().loadConversations()
  expect(getMyConversations).toHaveBeenCalledOnce()
  expect(getCsConversations).not.toHaveBeenCalled()
  useAuthStore().user = { id_wsh: 2, roles_wsh: ['CUSTOMER_SERVICE'] }
  await useChat(getCsConversations).loadConversations()
  expect(getMyConversations).toHaveBeenCalledOnce()
  expect(getCsConversations).toHaveBeenCalledOnce()
})

it('从订单联系商家客服同时带入订单与分配的客服', async () => {
  useAuthStore().token = 'test'
  contactMerchantCs.mockResolvedValue(ok({ user_id_wsh: 2 }))
  await useMerchantCs().contactMerchantService(5, 42)
  expect(contactMerchantCs).toHaveBeenCalledWith(5)
  expect(push).toHaveBeenCalledWith({ path: '/chat', query: expect.objectContaining({ userId: 2, orderId: 42 }) })
})

it('首次接入客服，空会话刷新后仍可只发文字', async () => {
  const chat = useChat()
  await chat.openConversation(contact())
  await chat.loadConversations()
  chat.draft.value = '你好'
  await chat.send()
  expect(chat.conversations.value).toHaveLength(1)
  expect(chat.messages.value[0]).toMatchObject({ to_user_id_wsh: 2, type_wsh: 'text', content_wsh: '你好' })
  expect(chat.draft.value).toBe('')
})

it('同一联系人切单，慢响应、实时消息、未读数和发送各自对应订单', async () => {
  const chat = useChat()
  let resolve
  getConversations.mockReturnValueOnce(new Promise(done => { resolve = done }))
  const first = chat.openConversation(contact(42))
  await chat.openConversation(contact(43))
  resolve(ok([{ id_wsh: 1 }]))
  await first
  expect(getConversations).toHaveBeenLastCalledWith({ otherUserId: 2, orderId: 43 })
  chat.receive(incoming(42, 2))
  expect(chat.conversations.value[0]).toMatchObject({ order_id_wsh: 42, unread_count_wsh: 1 })
  expect(markConversationRead).not.toHaveBeenCalled()
  chat.receive(incoming(43, 3))
  chat.receive(incoming(43, 3))
  expect(chat.messages.value.map(m => m.id_wsh)).toEqual([3])
  expect(markConversationRead).toHaveBeenCalledWith(contact(43))
  chat.draft.value = '收到'
  await chat.send()
  expect(sendChatMessage).toHaveBeenCalledWith(expect.objectContaining({ order_id_wsh: 43, to_user_id_wsh: 2 }))
})

it('刷新时只合并请求期间收到的新消息，去重并去掉已删除的记录', async () => {
  const chat = useChat()
  await chat.openConversation(contact())
  chat.receive(incoming(null, 1))
  getConversations.mockResolvedValueOnce(ok([{ id_wsh: 2 }]))
  const refresh = chat.openConversation(contact())
  chat.receive(incoming(null, 2))
  chat.receive(incoming(null, 3))
  await refresh
  expect(chat.messages.value.map(m => m.id_wsh)).toEqual([2, 3])
})

it('多图部分失败只重发剩余图片', async () => {
  const chat = useChat()
  await chat.openConversation(contact())
  chat.photoUrls.value = ['a.jpg', 'b.jpg']
  sendChatMessage.mockResolvedValueOnce(ok({ id_wsh: 1 })).mockRejectedValueOnce(new Error('发送失败'))
  await chat.send()
  expect(chat.photoUrls.value).toEqual(['b.jpg'])
  await chat.send()
  expect(sendChatMessage.mock.calls.map(([m]) => m.file_url_wsh)).toEqual(['a.jpg', 'b.jpg', 'b.jpg'])
  expect(chat.photoUrls.value).toEqual([])
})

it('兼容旧图集及本地 MinIO 地址，保留外部地址和查询参数', () => {
  const urls = ['http://127.0.0.1:9000/pet/a.jpg', 'http://localhost:8080/minio/pet/b.png', 'https://example.org/c.jpg?v=2']
  for (const input of [urls, JSON.stringify(urls), urls.join(', ')]) {
    expect(parseImages(input)).toEqual(['/minio/pet/a.jpg', '/minio/pet/b.png', urls[2]])
  }
})

it('商家不订阅客服提醒，退出客服身份时清除旧提醒', () => {
  const auth = useAuthStore()
  auth.user = { id_wsh: 1, roles_wsh: ['MERCHANT'] }
  auth.token = 'test'
  const store = useCsChatStore()
  const streams = []
  vi.stubGlobal('EventSource', class extends EventTarget {
    constructor() { super(); streams.push(this) }
    close = vi.fn()
  })
  try {
    store.connect()
    expect(streams).toHaveLength(0)

    auth.user.roles_wsh.push('CUSTOMER_SERVICE')
    store.connect()
    expect(streams).toHaveLength(1)
    store.incomingNotice = { name: '会话提醒' }
    store.unreadCount = 1
    auth.user.roles_wsh = ['MERCHANT']
    store.disconnect()
    expect(streams[0].close).toHaveBeenCalledOnce()
    expect(store.incomingNotice).toBeNull()
    expect(store.unreadCount).toBe(0)
  } finally {
    store.disconnect()
    vi.unstubAllGlobals()
  }
})
