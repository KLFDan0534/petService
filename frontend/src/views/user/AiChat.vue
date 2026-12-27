<template>
  <div class="ai-chat-page">
    <PageHeader
      title="照护助手"
      description="询问寄养准备、饮食与应激处理。回答会附上依据来源，需要时可转接人工客服。"
    >
      <button type="button" class="btn btn-primary" :disabled="loading || sessionLoading" @click="newSession">
        新对话
      </button>
      <router-link to="/chat" class="btn btn-secondary">找人工客服</router-link>
    </PageHeader>

    <div class="ai-chat-workspace">
      <section class="ai-chat-pane" aria-label="照护助手对话" :aria-busy="loading || sessionLoading">
        <div
          ref="messagesRef"
          class="ai-message-list"
          role="log"
          aria-live="polite"
          aria-label="对话记录"
        >
          <div v-if="sessionLoading && !messages.length" class="ai-pane-state" role="status">
            <span class="ai-loader" aria-hidden="true" />
            <p>正在加载会话记录…</p>
          </div>

          <div v-else-if="sessionError && !messages.length" class="ai-pane-state ai-pane-state--error" role="alert">
            <p class="ai-pane-state__title">会话记录加载失败</p>
            <p>{{ sessionError }}</p>
            <button
              type="button"
              class="btn btn-secondary btn-sm"
              :disabled="sessionLoading"
              @click="switchSession(currentSessionId)"
            >
              重新加载
            </button>
          </div>

          <div v-else-if="!messages.length" class="ai-welcome">
            <h2>今天想了解什么照护问题？</h2>
            <p>可以直接提问，也可以从下面的常见问题开始。</p>
            <div class="ai-suggestions">
              <button
                v-for="suggestion in suggestions"
                :key="suggestion"
                type="button"
                class="ai-suggestion"
                :disabled="loading"
                @click="useSuggestion(suggestion)"
              >
                {{ suggestion }}
              </button>
            </div>
          </div>

          <div
            v-for="message in messages"
            :key="message.id"
            class="ai-message-row"
            :class="{ 'is-user': message.role === 'user' }"
          >
            <div class="ai-message-bubble">
              <p>{{ message.content }}</p>
              <div v-if="message.sources && message.sources.length" class="ai-message-sources">
                参考文档：{{ message.sources.join('、') }}
              </div>

              <div v-if="message.needHuman" class="handoff-panel">
                <p class="handoff-panel__text">这个问题需要人工客服协助。</p>
                <div class="handoff-panel__actions">
                  <select
                    v-model="selectedMerchantId"
                    :disabled="handoffLoading || !merchants.length"
                    aria-label="选择要咨询的商家"
                  >
                    <option value="">请选择要咨询的商家</option>
                    <option v-for="merchant in merchants" :key="merchant.id_wsh" :value="merchant.id_wsh">
                      {{ merchant.name_wsh }}
                    </option>
                  </select>
                  <button
                    type="button"
                    class="btn btn-primary btn-sm"
                    :disabled="handoffLoading || !selectedMerchantId"
                    @click="handoffToHuman"
                  >
                    {{ handoffLoading ? '正在接入客服…' : '转人工客服' }}
                  </button>
                </div>
                <p v-if="!merchants.length" class="handoff-panel__hint">暂无可咨询的商家</p>
              </div>
            </div>
          </div>

          <div v-if="loading" class="ai-typing" role="status">
            <span class="ai-typing__dot" />
            <span class="ai-typing__dot" />
            <span class="ai-typing__dot" />
            <span>AI 正在整理回答…</span>
          </div>
        </div>

        <form class="ai-composer" @submit.prevent="send">
          <textarea
            v-model.trim="input"
            rows="2"
            maxlength="500"
            aria-label="输入问题"
            placeholder="输入您的问题，例如：退款规则是什么？"
            :disabled="loading"
            @keydown.enter.exact="handleComposerEnter"
          />
          <button
            type="submit"
            class="btn btn-primary"
            :disabled="loading || sessionLoading || !input"
          >
            {{ loading ? '发送中…' : '发送' }}
          </button>
        </form>
      </section>

      <aside class="ai-history" aria-label="历史会话">
        <header class="ai-history__head">
          <h2>历史会话</h2>
          <span v-if="!sessionsLoading && !sessionsError">{{ sessions.length }}</span>
        </header>

        <div v-if="sessionsLoading" class="ai-history__state" role="status">
          <p>正在加载历史会话…</p>
        </div>

        <div v-else-if="sessionsError" class="ai-history__state" role="alert">
          <p>历史会话加载失败</p>
          <button
            type="button"
            class="btn btn-secondary btn-sm"
            :disabled="sessionsLoading"
            @click="retrySessions"
          >
            重试
          </button>
        </div>

        <div v-else-if="!sessions.length" class="ai-history__state">
          <p>还没有历史会话。发送第一条问题后，会自动保存在这里。</p>
        </div>

        <ul v-else class="ai-session-list">
          <li
            v-for="session in sessions"
            :key="session.session_id_wsh"
            :class="{ 'is-active': currentSessionId === session.session_id_wsh }"
          >
            <button
              type="button"
              class="ai-session-main"
              :aria-current="currentSessionId === session.session_id_wsh ? 'true' : undefined"
              :disabled="sessionLoading || loading"
              @click="switchSession(session.session_id_wsh)"
            >
              <span class="ai-session-title">{{ session.first_message_wsh || '未命名会话' }}</span>
              <span class="ai-session-meta">
                {{ dateTimeText(session.created_at_wsh) }}
                <template v-if="session.message_count_wsh"> · {{ session.message_count_wsh }} 条</template>
              </span>
            </button>
            <button
              type="button"
              class="ai-session-delete"
              :disabled="deletingSessionId === session.session_id_wsh || loading"
              :aria-label="`删除会话 ${session.first_message_wsh || ''}`"
              title="删除该会话"
              @click="deleteSession(session.session_id_wsh)"
            >
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M3 6h18" />
                <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6" />
                <path d="M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2" />
              </svg>
            </button>
          </li>
        </ul>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import {
  aiChat,
  clearAiChatSession,
  getAiChatSessionMessages,
  getAiChatSessions,
  handoffAiToHuman,
} from '@/api/ai'
import { getMerchants } from '@/api/merchant'
import { useAppStore } from '@/stores/app'

const suggestions = [
  '柯基第一次寄养要准备什么？',
  '猫到新环境不吃饭怎么办？',
  '老年犬寄养要盯哪些健康指标？',
  '寄养期间可以自己送粮吗？',
]

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()

const handoffLoading = ref(false)
const messages = ref([])
const input = ref('')
const loading = ref(false)
const messagesRef = ref(null)
const sessions = ref([])
const sessionsLoading = ref(true)
const sessionsError = ref('')
const sessionLoading = ref(false)
const sessionError = ref('')
const currentSessionId = ref('')
const merchants = ref([])
const selectedMerchantId = ref('')
const deletingSessionId = ref('')
let sessionRequestId = 0

onMounted(async () => {
  const targetSession = String(route.query.session || '')
  await loadMerchants()
  await loadSessions(targetSession)
})

async function loadMerchants() {
  try {
    const response = await getMerchants()
    if (response.code !== 200) {
      merchants.value = []
      return
    }
    merchants.value = (response.data || [])
      .filter(merchant => merchant && merchant.id_wsh && merchant.status_wsh === 1)
      .map(merchant => ({
        id_wsh: merchant.id_wsh,
        name_wsh: merchant.name_wsh || `商家#${merchant.id_wsh}`,
      }))
    const routeMerchantId = Number(route.query.merchantId)
    if (
      routeMerchantId
      && merchants.value.some(merchant => Number(merchant.id_wsh) === routeMerchantId)
    ) {
      selectedMerchantId.value = routeMerchantId
    }
  } catch {
    merchants.value = []
  }
}

async function loadSessions(preferredSession = '', { silent = false } = {}) {
  if (!silent) sessionsLoading.value = true
  sessionsError.value = ''
  try {
    const response = await getAiChatSessions()
    if (response.code !== 200) {
      throw new Error(response.message || '历史会话加载失败')
    }
    sessions.value = response.data || []

    if (preferredSession && sessions.value.some(session => session.session_id_wsh === preferredSession)) {
      await switchSession(preferredSession)
    } else if (sessions.value.length > 0 && !currentSessionId.value) {
      await switchSession(sessions.value[0].session_id_wsh)
    } else if (!sessions.value.length && !currentSessionId.value) {
      showWelcome()
    }
  } catch (error) {
    sessionsError.value = error?.response?.data?.message || error?.message || '历史会话加载失败'
    if (!currentSessionId.value) showWelcome()
  } finally {
    if (!silent) sessionsLoading.value = false
  }
}

function retrySessions() {
  return loadSessions(currentSessionId.value)
}

function showWelcome() {
  messages.value = []
  sessionError.value = ''
}

function newSession() {
  sessionRequestId += 1
  currentSessionId.value = ''
  sessionLoading.value = false
  showWelcome()
  scrollToBottom()
}

function useSuggestion(text) {
  if (loading.value || sessionLoading.value) return
  input.value = text
  send()
}

function handleComposerEnter(event) {
  if (event.isComposing || event.repeat) return
  event.preventDefault()
  send()
}

async function switchSession(sessionId) {
  if (!sessionId) return
  const requestId = ++sessionRequestId
  currentSessionId.value = sessionId
  sessionError.value = ''
  sessionLoading.value = true
  messages.value = []
  try {
    const response = await getAiChatSessionMessages(sessionId)
    if (requestId !== sessionRequestId) return
    if (response.code !== 200) {
      throw new Error(response.message || '会话记录加载失败')
    }
    messages.value = (response.data || []).map((message, index) => ({
      id: index,
      role: message.role_wsh === 'assistant' ? 'ai' : message.role_wsh,
      content: message.content_wsh,
      sources: message.sources_wsh ? message.sources_wsh.split(',').filter(Boolean) : [],
      needHuman: !!message.need_human_wsh,
    }))
    scrollToBottom()
  } catch (error) {
    if (requestId !== sessionRequestId) return
    sessionError.value = error?.response?.data?.message || error?.message || '会话记录加载失败'
    appStore.addToast(sessionError.value, 'error')
  } finally {
    if (requestId === sessionRequestId) sessionLoading.value = false
  }
}

async function deleteSession(sessionId) {
  if (!window.confirm('确认删除这条聊天记录？')) return
  deletingSessionId.value = sessionId
  try {
    const response = await clearAiChatSession(sessionId)
    if (response.code !== 200) {
      throw new Error(response.message || '删除失败')
    }
    sessions.value = sessions.value.filter(session => session.session_id_wsh !== sessionId)
    if (currentSessionId.value === sessionId) {
      sessionRequestId += 1
      currentSessionId.value = ''
      sessionLoading.value = false
      sessionError.value = ''
      if (sessions.value.length > 0) {
        await switchSession(sessions.value[0].session_id_wsh)
      } else {
        showWelcome()
      }
    }
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '删除失败', 'error')
  } finally {
    deletingSessionId.value = ''
  }
}

async function send() {
  if (!input.value || loading.value || sessionLoading.value) return
  const text = input.value
  messages.value.push({ id: Date.now(), role: 'user', content: text })
  input.value = ''
  loading.value = true
  scrollToBottom()
  try {
    const history = messages.value
      .filter(message => message.role === 'user' || message.role === 'ai')
      .slice(-10)
      .map(message => ({
        role: message.role === 'ai' ? 'assistant' : message.role,
        content: message.content,
      }))
    const response = await aiChat({
      message_wsh: text,
      session_id_wsh: currentSessionId.value || undefined,
      history_wsh: history.slice(0, -1),
    })
    if (response.code === 200) {
      if (response.data.session_id_wsh && !currentSessionId.value) {
        currentSessionId.value = response.data.session_id_wsh
        void loadSessions('', { silent: true })
      }
      messages.value.push({
        id: Date.now(),
        role: 'ai',
        content: response.data.reply_wsh || '暂无回复',
        sources: response.data.sources_wsh || [],
        needHuman: !!response.data.need_human_wsh,
      })
    } else {
      messages.value.push({
        id: Date.now(),
        role: 'ai',
        content: response.message || '服务暂时不可用，请稍后再试。',
      })
    }
  } catch (error) {
    messages.value.push({
      id: Date.now(),
      role: 'ai',
      content: error?.response?.data?.message || '请求失败，请稍后重试。',
    })
  } finally {
    loading.value = false
    scrollToBottom()
  }
}

async function handoffToHuman() {
  if (handoffLoading.value) return
  if (!selectedMerchantId.value) {
    appStore.addToast('请先选择要咨询的商家', 'error')
    return
  }
  if (!currentSessionId.value) {
    appStore.addToast('当前没有可转接的 AI 对话', 'error')
    return
  }
  handoffLoading.value = true
  try {
    const response = await handoffAiToHuman({
      session_id_wsh: currentSessionId.value,
      merchant_id_wsh: Number(selectedMerchantId.value),
    })
    if (response.code === 200 && response.data?.user_id_wsh) {
      await router.push({
        path: '/chat',
        query: {
          userId: response.data.user_id_wsh,
          name: response.data.name_wsh || '',
          merchantId: selectedMerchantId.value,
        },
      })
    } else {
      appStore.addToast(
        response.message || '该商家当前没有在线客服，请稍后再试或选择其他商家',
        'error',
      )
    }
  } catch (error) {
    appStore.addToast(
      error?.response?.data?.message || '该商家当前没有在线客服，请稍后再试或选择其他商家',
      'error',
    )
  } finally {
    handoffLoading.value = false
  }
}

function dateTimeText(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

function scrollToBottom() {
  nextTick(() => {
    const element = messagesRef.value
    if (element) element.scrollTop = element.scrollHeight
  })
}
</script>

<style scoped>
.ai-chat-page { width: 100%; min-width: 0; }

.ai-chat-workspace {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  height: clamp(500px, calc(100dvh - 236px), 740px);
  min-height: 0;
  overflow: hidden;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-sm);
}

.ai-chat-pane { display: flex; min-width: 0; min-height: 0; flex-direction: column; }

.ai-message-list {
  display: flex;
  min-height: 0;
  flex: 1;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-6);
  overflow-y: auto;
}

.ai-welcome,
.ai-pane-state {
  display: grid;
  max-width: 520px;
  margin: auto;
  justify-items: center;
  gap: var(--space-2);
  padding: var(--space-6) 0;
  color: var(--ref-muted);
  text-align: center;
}

.ai-welcome h2,
.ai-pane-state__title {
  margin: 0;
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 600;
  line-height: var(--leading-tight);
}

.ai-welcome p, .ai-pane-state p { margin: 0; font-size: var(--text-sm); line-height: var(--leading-relaxed); }

.ai-pane-state--error { color: var(--ref-danger); }

.ai-loader {
  width: 22px;
  height: 22px;
  border: 2px solid var(--ref-line);
  border-top-color: var(--ref-brand);
  border-radius: var(--radius-full);
  animation: ai-spin 0.8s linear infinite;
}

.ai-suggestions { display: grid; width: 100%; gap: var(--space-2); margin-top: var(--space-3); }

.ai-suggestion {
  padding: var(--space-3) var(--space-4);
  color: var(--ref-ink-soft);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  font-size: var(--text-sm);
  line-height: var(--leading-normal);
  text-align: left;
  transition: background-color var(--transition-fast), border-color var(--transition-fast);
}

.ai-suggestion:hover:not(:disabled) { background: var(--ref-cream); border-color: color-mix(in srgb, var(--ref-brand) 38%, var(--ref-line)); }

.ai-message-row { display: flex; }

.ai-message-row.is-user { justify-content: flex-end; }

.ai-message-bubble {
  max-width: min(680px, 84%);
  padding: var(--space-3) var(--space-4);
  color: var(--ref-ink-soft);
  background: var(--ref-cream);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.ai-message-row.is-user .ai-message-bubble { color: var(--ref-cream); background: var(--ref-ink); border-color: var(--ref-ink); }

.ai-message-bubble > p {
  margin: 0;
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.ai-message-sources {
  margin-top: var(--space-3);
  padding-top: var(--space-3);
  color: var(--ref-muted);
  border-top: 1px solid var(--ref-line);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.ai-message-row.is-user .ai-message-sources { color: color-mix(in srgb, var(--ref-cream) 68%, transparent); border-top-color: color-mix(in srgb, var(--ref-cream) 18%, transparent); }

.handoff-panel {
  display: grid;
  gap: var(--space-3);
  margin-top: var(--space-3);
  padding: var(--space-3);
  color: var(--ref-ink);
  background: color-mix(in srgb, var(--ref-brand) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-brand) 34%, var(--ref-line));
  border-radius: var(--radius-control);
}

.handoff-panel__text, .handoff-panel__hint { margin: 0; color: var(--ref-ink-soft); font-size: var(--text-xs); }

.handoff-panel__actions { display: flex; flex-wrap: wrap; gap: var(--space-2); }

.handoff-panel select {
  min-width: 0;
  flex: 1 1 180px;
  height: var(--control-height-sm);
  padding: 0 var(--space-3);
  font-size: var(--text-xs);
}

.ai-typing {
  display: inline-flex;
  align-items: center;
  align-self: flex-start;
  gap: var(--space-1);
  padding: var(--space-3) var(--space-4);
  color: var(--ref-muted);
  background: var(--ref-cream);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
  font-size: var(--text-xs);
}

.ai-typing__dot {
  width: 5px;
  height: 5px;
  background: var(--ref-muted);
  border-radius: var(--radius-full);
  animation: ai-blink 1.2s ease-in-out infinite both;
}

.ai-typing__dot:nth-child(2) { animation-delay: 0.15s; }

.ai-typing__dot:nth-child(3) { margin-right: var(--space-1); animation-delay: 0.3s; }

.ai-composer {
  display: flex;
  align-items: flex-end;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  background: color-mix(in srgb, var(--ref-cream) 42%, var(--ref-surface));
  border-top: 1px solid var(--ref-line);
}

.ai-composer textarea { min-width: 0; flex: 1; resize: none; }

.ai-composer .btn { flex: 0 0 auto; }

.ai-history {
  display: flex;
  min-width: 0;
  min-height: 0;
  flex-direction: column;
  background: color-mix(in srgb, var(--ref-cream) 42%, var(--ref-surface));
  border-left: 1px solid var(--ref-line);
}

.ai-history__head {
  display: flex;
  min-height: 56px;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-4);
  border-bottom: 1px solid var(--ref-line);
}

.ai-history__head h2 { margin: 0; color: var(--ref-ink); font-size: var(--text-sm); font-weight: 600; }

.ai-history__head span { color: var(--ref-muted); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }

.ai-history__state {
  display: grid;
  justify-items: center;
  gap: var(--space-3);
  padding: var(--space-8) var(--space-4);
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  text-align: center;
}

.ai-history__state p { margin: 0; }

.ai-session-list {
  min-height: 0;
  flex: 1;
  margin: 0;
  padding: var(--space-2);
  overflow-y: auto;
  list-style: none;
}

.ai-session-list li { display: flex; align-items: stretch; border: 1px solid transparent; border-radius: var(--radius-control); }

.ai-session-list li + li { margin-top: var(--space-1); }

.ai-session-list li.is-active { background: var(--ref-surface); border-color: var(--ref-line); box-shadow: var(--shadow-sm); }

.ai-session-main {
  min-width: 0;
  flex: 1;
  padding: var(--space-3);
  background: transparent;
  border: 0;
  text-align: left;
}

.ai-session-title, .ai-session-meta { display: block; }

.ai-session-title {
  display: -webkit-box;
  overflow: hidden;
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-normal);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.ai-session-list li.is-active .ai-session-title { color: var(--ref-ink); font-weight: 600; }

.ai-session-meta { margin-top: var(--space-1); color: var(--ref-muted); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }

.ai-session-delete {
  display: grid;
  width: 36px;
  flex: 0 0 36px;
  place-items: center;
  padding: 0;
  color: var(--ref-muted);
  background: transparent;
  border: 0;
  border-radius: var(--radius-control);
  opacity: 0.62;
}

.ai-session-list li:hover .ai-session-delete, .ai-session-delete:focus-visible { color: var(--ref-brand-deep); opacity: 1; }

@keyframes ai-spin {to { transform: rotate(360deg); }
}

@keyframes ai-blink {0%, 80%, 100% { opacity: 0.28; }40% { opacity: 1; }
}

@media (max-width: 960px) {.ai-chat-workspace { grid-template-columns: 1fr; height: auto; }

.ai-chat-pane { height: min(68vh, 620px); }

.ai-history { max-height: 280px; border-top: 1px solid var(--ref-line); border-left: 0; }
}

@media (max-width: 640px) {.ai-message-list { padding: var(--space-4); }

.ai-message-bubble { max-width: 92%; }

.ai-composer { padding: var(--space-3); }
}

@media (prefers-reduced-motion: reduce) {.ai-loader, .ai-typing__dot { animation: none; }
}</style>
