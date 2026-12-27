import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import CsChat from '@/views/cs/CsChat.vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'

const mocks = vi.hoisted(() => ({
  getCsThreads: vi.fn(),
  markCsThreadRead: vi.fn(),
  getComplaintMessages: vi.fn(),
  sendComplaintMessage: vi.fn(),
  getComplaintEvidence: vi.fn(),
  getTicketMessages: vi.fn(),
  sendTicketMessage: vi.fn(),
  uploadFileToDirectory: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
}))

vi.mock('@/composables/useChat', async () => {
  const { ref } = await import('vue')
  return {
    chatKey: c => `${c.other_user_id_wsh}/${c.order_id_wsh || ''}`,
    useChat: () => ({
      conversations: ref([]),
      convLoading: ref(false),
      loadConversations: vi.fn(() => Promise.resolve()),
      active: ref(null),
      activeUserName: ref(''),
      openConversation: vi.fn(),
      closeConversation: vi.fn(),
      messages: ref([]),
      messageBox: ref(null),
      scrollToBottom: vi.fn(),
      draft: ref(''),
      sending: ref(false),
      photoUrls: ref([]),
      fileInput: ref(null),
      handlePhoto: vi.fn(),
      send: vi.fn(),
      receive: vi.fn(),
    }),
  }
})

vi.mock('@/api/csWorkbench', () => ({
  getCsThreads: mocks.getCsThreads,
  markCsThreadRead: mocks.markCsThreadRead,
}))

vi.mock('@/api/complaint', () => ({
  getComplaintMessages: mocks.getComplaintMessages,
  sendComplaintMessage: mocks.sendComplaintMessage,
  getComplaintEvidence: mocks.getComplaintEvidence,
}))

vi.mock('@/api/ticket', () => ({
  getTicketMessages: mocks.getTicketMessages,
  sendTicketMessage: mocks.sendTicketMessage,
}))

vi.mock('@/api/file', () => ({
  uploadFileToDirectory: mocks.uploadFileToDirectory,
}))

const ticketThread = {
  type_wsh: 'ticket',
  biz_id_wsh: 8,
  title_wsh: '照护时间有疑问',
  other_user_id_wsh: 5,
  other_user_name_wsh: '宠物主人',
  status_wsh: 'pending',
}

function mountChat() {
  const pinia = createPinia()
  setActivePinia(pinia)
  const authStore = useAuthStore()
  authStore.token = ''
  authStore.user = { id_wsh: 9, nickname_wsh: '客服小王' }
  return mount(CsChat, {
    global: { plugins: [pinia] },
  })
}

function findButton(wrapper, text) {
  return wrapper.findAll('button').find(button => button.text().includes(text))
}

describe('CsChat thread reliability', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
    mocks.getCsThreads.mockResolvedValue({ code: 200, data: [{ ...ticketThread }] })
    mocks.markCsThreadRead.mockResolvedValue({ code: 200 })
    mocks.getTicketMessages.mockResolvedValue({ code: 200, data: [] })
    mocks.uploadFileToDirectory.mockResolvedValue({ code: 200, data: { url_wsh: '/photo.png' } })
  })

  it('shows thread loading and error states, then retries successfully', async () => {
    let rejectMessages
    mocks.getTicketMessages.mockReturnValueOnce(new Promise((resolve, reject) => { rejectMessages = reject }))
    const wrapper = mountChat()
    await flushPromises()

    await wrapper.get('.conv-item').trigger('click')
    expect(wrapper.text()).toContain('正在加载会话')

    rejectMessages(new Error('网络错误'))
    await flushPromises()
    expect(wrapper.text()).toContain('网络错误')
    expect(findButton(wrapper, '重试')).toBeTruthy()

    mocks.getTicketMessages.mockResolvedValueOnce({
      code: 200,
      data: [{ id_wsh: 1, user_id_wsh: 5, content_wsh: '请帮忙确认时间', created_at_wsh: '2026-01-01 10:00:00' }],
    })
    await findButton(wrapper, '重试').trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('请帮忙确认时间')
    expect(wrapper.text()).not.toContain('网络错误')
  })

  it('clears only sent photos and text after a partial send failure', async () => {
    mocks.uploadFileToDirectory
      .mockResolvedValueOnce({ code: 200, data: { url_wsh: '/first.png' } })
      .mockResolvedValueOnce({ code: 200, data: { url_wsh: '/second.png' } })
    mocks.sendTicketMessage.mockImplementation(async (_bizId, payload) => {
      if (payload.file_url_wsh === '/first.png') {
        return { code: 200, data: { id_wsh: 11, content_wsh: '', file_url_wsh: '/first.png' } }
      }
      if (payload.file_url_wsh === '/second.png') {
        return { code: 500, message: '第二张发送失败' }
      }
      return { code: 200, data: { id_wsh: 12, content_wsh: payload.content_wsh, file_url_wsh: null } }
    })

    const wrapper = mountChat()
    await flushPromises()
    await wrapper.get('.conv-item').trigger('click')
    await flushPromises()

    const fileInput = wrapper.get('.chat-file-input')
    Object.defineProperty(fileInput.element, 'files', {
      configurable: true,
      value: [
        new File(['one'], 'one.png', { type: 'image/png' }),
        new File(['two'], 'two.png', { type: 'image/png' }),
      ],
    })
    await fileInput.trigger('change')
    await flushPromises()

    const draft = wrapper.get('.chat-input input.form-control')
    await draft.setValue('文字发送成功')
    await findButton(wrapper, '发送').trigger('click')
    await flushPromises()

    expect(mocks.sendTicketMessage).toHaveBeenCalledTimes(3)
    expect(wrapper.findAll('.photo-preview-item')).toHaveLength(1)
    expect(wrapper.get('.photo-preview-item img').attributes('src')).toBe('/second.png')
    expect(draft.element.value).toBe('')
    expect(wrapper.text()).toContain('文字发送成功')
    expect(useAppStore().toasts.some(toast => toast.message.includes('第二张发送失败'))).toBe(true)
  })
})
