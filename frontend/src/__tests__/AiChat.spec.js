import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import AiChat from '@/views/user/AiChat.vue'

const mocks = vi.hoisted(() => ({
  route: { query: {} },
  aiChat: vi.fn(),
  getAiChatSessions: vi.fn(),
  getAiChatSessionMessages: vi.fn(),
  clearAiChatSession: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRoute: () => mocks.route,
}))

vi.mock('@/api/ai', () => ({
  aiChat: mocks.aiChat,
  getAiChatSessions: mocks.getAiChatSessions,
  getAiChatSessionMessages: mocks.getAiChatSessionMessages,
  clearAiChatSession: mocks.clearAiChatSession,
}))

const ok = data => ({ code: 200, data })

const sessions = [
  { session_id_wsh: 'latest', first_message_wsh: '最近的会话', created_at_wsh: '2026-12-30T10:00:00', message_count_wsh: 4 },
  { session_id_wsh: 'older', first_message_wsh: '更早的会话', created_at_wsh: '2026-12-29T09:00:00', message_count_wsh: 2 },
]

function mountChat() {
  const pinia = createPinia()
  setActivePinia(pinia)
  return mount(AiChat, {
    global: { plugins: [pinia] },
  })
}

describe('AiChat 默认进入新对话', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mocks.route.query = {}
    mocks.getAiChatSessions.mockResolvedValue(ok(sessions))
    mocks.getAiChatSessionMessages.mockImplementation(async sessionId => ok([
      { role_wsh: 'user', content_wsh: `历史消息 ${sessionId}`, sources_wsh: '' },
    ]))
    mocks.aiChat.mockResolvedValue(ok({
      session_id_wsh: 'fresh',
      reply_wsh: '这是新的回答',
      sources_wsh: ['寄养规则'],
    }))
    mocks.clearAiChatSession.mockResolvedValue(ok(null))
  })

  it('进入页面显示新对话界面，不自动打开最近会话', async () => {
    const wrapper = mountChat()
    await flushPromises()

    expect(mocks.getAiChatSessions).toHaveBeenCalledTimes(1)
    expect(mocks.getAiChatSessionMessages).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('今天想了解什么照护问题？')
    expect(wrapper.text()).toContain('最近的会话')
    expect(wrapper.findAll('.ai-session-list li.is-active')).toHaveLength(0)
  })

  it('带 session 参数进入时打开指定会话', async () => {
    mocks.route.query = { session: 'older' }
    const wrapper = mountChat()
    await flushPromises()

    expect(mocks.getAiChatSessionMessages).toHaveBeenCalledWith('older')
    expect(wrapper.text()).toContain('历史消息 older')
    expect(wrapper.findAll('.ai-session-list li.is-active')).toHaveLength(1)
  })

  it('新对话发送首条消息后保留当前对话并刷新历史列表', async () => {
    const wrapper = mountChat()
    await flushPromises()

    mocks.getAiChatSessions.mockResolvedValueOnce(ok([
      { session_id_wsh: 'fresh', first_message_wsh: '新问题', created_at_wsh: '2026-12-30T11:00:00', message_count_wsh: 2 },
      ...sessions,
    ]))
    await wrapper.get('textarea').setValue('新问题')
    await wrapper.get('.ai-composer').trigger('submit')
    await flushPromises()

    expect(mocks.aiChat).toHaveBeenCalledWith(expect.objectContaining({
      message_wsh: '新问题',
      session_id_wsh: undefined,
      history_wsh: [],
    }))
    expect(mocks.getAiChatSessionMessages).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('新问题')
    expect(wrapper.text()).toContain('这是新的回答')
    expect(wrapper.text()).toContain('参考文档：寄养规则')
    expect(wrapper.get('.ai-session-list li.is-active').text()).toContain('新问题')
  })

  it('删除当前会话后回到新对话界面，不自动打开下一条历史', async () => {
    mocks.route.query = { session: 'latest' }
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    const wrapper = mountChat()
    await flushPromises()

    await wrapper.get('.ai-session-delete').trigger('click')
    await flushPromises()

    expect(mocks.clearAiChatSession).toHaveBeenCalledWith('latest')
    expect(mocks.getAiChatSessionMessages).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('今天想了解什么照护问题？')
    expect(wrapper.text()).not.toContain('历史消息 latest')
    expect(wrapper.findAll('.ai-session-list li.is-active')).toHaveLength(0)
  })
})
