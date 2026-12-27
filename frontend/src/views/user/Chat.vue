<template>
  <div class="chat-page">
    <PageHeader title="消息" :description="headerDescription">
      <button
        type="button"
        class="btn btn-secondary"
        :disabled="assigning || sending"
        @click="requestAgent"
      >
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M3 11h18v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" />
          <path d="M7 11V7a5 5 0 0 1 10 0v4" />
        </svg>
        {{ assigning ? '接入中…' : '转人工客服' }}
      </button>
      <router-link to="/ai/chat" class="btn btn-primary">问 AI 助手</router-link>
    </PageHeader>

    <div v-if="convLoading" class="loading chat-loading" role="status">
      正在加载会话…
    </div>

    <div
      v-else-if="convError && !active"
      class="empty-state chat-empty"
      role="alert"
    >
      <span class="icon" aria-hidden="true">
        <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="12" cy="12" r="9" />
          <path d="M12 8v4" />
          <path d="M12 16h.01" />
        </svg>
      </span>
      <h3>会话加载失败</h3>
      <p>{{ convError }}</p>
      <div class="chat-empty__actions">
        <button type="button" class="btn btn-primary" :disabled="convLoading" @click="loadConversations">
          重新加载
        </button>
        <router-link to="/services" class="btn btn-secondary">浏览照护服务</router-link>
      </div>
    </div>

    <div
      v-else-if="!conversations.length && !active"
      class="empty-state chat-empty"
    >
      <span class="icon" aria-hidden="true">
        <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
          <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
        </svg>
      </span>
      <h3>还没有会话</h3>
      <p>下单后照护师会主动联系你，也可以先向客服咨询。</p>
      <div class="chat-empty__actions">
        <router-link to="/services" class="btn btn-secondary">浏览照护服务</router-link>
        <router-link to="/ai/chat" class="btn btn-primary">问 AI 助手</router-link>
      </div>
    </div>

    <div v-else class="chat-workspace">
      <aside class="conversation-list" aria-label="会话列表">
        <div class="conversation-list__head">
          <span>会话</span>
          <span class="conversation-count">{{ conversations.length }}</span>
        </div>
        <div class="conversation-list__scroll">
          <button
            v-for="conversation in conversations"
            :key="chatKey(conversation)"
            type="button"
            class="conversation-item"
            :class="{ 'is-active': active && chatKey(active) === chatKey(conversation) }"
            :aria-current="active && chatKey(active) === chatKey(conversation) ? 'true' : undefined"
            @click="openConversation(conversation)"
          >
            <span class="conversation-avatar" aria-hidden="true">
              <img
                v-if="conversation.other_user_avatar_wsh"
                :src="normalizeMediaUrl(conversation.other_user_avatar_wsh)"
                alt=""
                loading="lazy"
                @error="conversation.other_user_avatar_wsh = null"
              >
              <template v-else>
                {{ String(conversation.other_user_name_wsh || conversation.other_user_id_wsh).slice(0, 1) }}
              </template>
            </span>
            <span class="conversation-copy">
              <span class="conversation-heading">
                <span class="conversation-name">
                  <template v-if="conversation.order_id_wsh">订单 #{{ conversation.order_id_wsh }} · </template>
                  {{ conversation.other_user_name_wsh || `用户 ${conversation.other_user_id_wsh}` }}
                </span>
                <span v-if="conversation.unread_count_wsh > 0" class="conversation-unread">
                  {{ conversation.unread_count_wsh }}
                </span>
              </span>
              <span class="conversation-preview">
                {{ conversation.last_message_wsh || '暂无消息' }}
              </span>
            </span>
          </button>
        </div>
      </aside>

      <section
        class="conversation-pane"
        :aria-label="active ? `与 ${activeUserName} 的会话` : '会话详情'"
      >
        <template v-if="active">
          <header class="conversation-pane__head">
            <div class="conversation-pane__title">
              <h2>
                {{ activeUserName }}
                <template v-if="active.order_id_wsh"> · 订单 #{{ active.order_id_wsh }}</template>
              </h2>
              <p v-if="active.last_time_wsh">
                最近活动 {{ dateTimeText(active.last_time_wsh) }}
              </p>
            </div>
            <button
              type="button"
              class="btn btn-secondary btn-sm"
              :disabled="sending"
              @click="openConversation(active)"
            >
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M21 2v6h-6" />
                <path d="M3 12a9 9 0 0 1 15-6.7L21 8" />
                <path d="M3 22v-6h6" />
                <path d="M21 12a9 9 0 0 1-15 6.7L3 16" />
              </svg>
              刷新
            </button>
          </header>

          <div
            ref="messageBox"
            class="message-list"
            role="log"
            aria-live="polite"
            aria-label="聊天记录"
          >
            <div
              v-for="message in messages"
              :key="message.id_wsh"
              class="message-row"
              :class="{ 'is-mine': message.from_user_id_wsh === currentUserId }"
            >
              <time class="message-time">{{ formatTime(message.created_at_wsh) }}</time>
              <div class="message-bubble">
                <a
                  v-if="message.file_url_wsh"
                  :href="normalizeMediaUrl(message.file_url_wsh)"
                  target="_blank"
                  rel="noreferrer"
                  class="message-photo"
                >
                  <img
                    v-if="message.type_wsh === 'image' || isImageUrl(message.file_url_wsh)"
                    :src="normalizeMediaUrl(message.file_url_wsh)"
                    alt="图片消息"
                    loading="lazy"
                  >
                  <span v-else class="message-file">查看附件</span>
                </a>
                <p v-if="message.content_wsh">{{ message.content_wsh }}</p>
              </div>
            </div>
            <div v-if="!messages.length" class="message-list__empty">
              还没有消息，发一条开始沟通。
            </div>
          </div>

          <div class="message-composer">
            <div v-if="photoUrls.length" class="photo-drafts" aria-label="待发送照片">
              <div
                v-for="(url, index) in photoUrls"
                :key="`${url}-${index}`"
                class="photo-draft"
              >
                <img :src="normalizeMediaUrl(url)" :alt="`待发送照片 ${index + 1}`">
                <button
                  type="button"
                  :disabled="sending"
                  :aria-label="`移除第 ${index + 1} 张照片`"
                  @click="photoUrls.splice(index, 1)"
                >
                  ×
                </button>
              </div>
            </div>

            <div class="message-composer__row">
              <input
                ref="fileInput"
                type="file"
                accept="image/*"
                multiple
                hidden
                @change="handlePhoto"
              >
              <button
                type="button"
                class="btn btn-secondary composer-photo"
                title="发送照片（可多选）"
                aria-label="添加图片"
                :disabled="sending"
                @click="fileInput.click()"
              >
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <rect x="3" y="3" width="18" height="18" rx="2" />
                  <circle cx="8.5" cy="8.5" r="1.5" />
                  <path d="m21 15-5-5L5 21" />
                </svg>
              </button>
              <textarea
                v-model="draft"
                rows="2"
                maxlength="500"
                class="composer-input"
                aria-label="输入消息"
                placeholder="输入消息，Enter 发送，Shift + Enter 换行"
                @keydown.enter.exact="handleComposerEnter"
              />
              <button
                type="button"
                class="btn btn-primary composer-send"
                :disabled="(!draft.trim() && !photoUrls.length) || sending"
                @click="send"
              >
                {{ sending ? '发送中…' : '发送' }}
              </button>
            </div>
          </div>
        </template>

        <div v-else class="pane-empty">
          <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
          </svg>
          <p>选择左侧会话查看聊天记录</p>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import { assignCustomerServiceAgent } from '@/api/chat'
import { getFulfillment } from '@/api/order'
import { chatKey, useChat } from '@/composables/useChat'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { isImageUrl, normalizeMediaUrl } from '@/utils/media'

const route = useRoute()
const authStore = useAuthStore()
const appStore = useAppStore()
const {
  conversations,
  convLoading,
  convError,
  loadConversations,
  active,
  activeUserName,
  openConversation,
  messages,
  messageBox,
  draft,
  sending,
  photoUrls,
  fileInput,
  handlePhoto,
  send,
  receive,
} = useChat()

const assigning = ref(false)
let eventSource = null

const currentUserId = computed(() => authStore.user?.id_wsh)
const token = computed(() => authStore.token || localStorage.getItem('token'))
const unreadTotal = computed(() =>
  conversations.value.reduce((sum, conversation) => sum + (conversation.unread_count_wsh || 0), 0),
)
const headerDescription = computed(() => {
  if (convLoading.value) return '正在加载你的会话。'
  if (!conversations.value.length) return '与照护师、门店和客服的沟通都会集中在这里。'
  return unreadTotal.value
    ? `共 ${conversations.value.length} 个会话，${unreadTotal.value} 条未读。`
    : `共 ${conversations.value.length} 个会话，暂无未读消息。`
})

watch(unreadTotal, (total) => {
  appStore.unread = total
}, { immediate: true })

function handleComposerEnter(event) {
  if (event.isComposing || event.repeat) return
  event.preventDefault()
  send(event)
}

async function requestAgent() {
  if (assigning.value) return
  assigning.value = true
  try {
    const response = await assignCustomerServiceAgent()
    if (response.code === 200 && response.data?.user_id_wsh) {
      await openConversation({
        other_user_id_wsh: response.data.user_id_wsh,
        other_user_name_wsh: response.data.name_wsh,
        other_user_avatar_wsh: response.data.avatar_wsh,
      })
    } else {
      appStore.addToast(response.message || '暂无可用的在线客服，请稍后再试', 'error')
    }
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || '转接失败，请稍后再试', 'error')
  } finally {
    assigning.value = false
  }
}

function formatTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? String(value)
    : date.toLocaleString('zh-CN', { hour12: false })
}

function dateTimeText(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

function connectSse() {
  if (!token.value) return
  try {
    eventSource = new EventSource(`/api/chat-events/stream?token=${encodeURIComponent(token.value)}`)
    eventSource.addEventListener('chat-message', (event) => {
      try {
        receive(JSON.parse(event.data))
      } catch {
        // 单条格式异常不影响后续实时消息。
      }
    })
  } catch {
    // SSE 不可用时，页面仍可通过刷新会话获取消息。
  }
}

onMounted(async () => {
  await loadConversations()
  connectSse()
  const orderId = Number(route.query.orderId) || undefined
  let userId = Number(route.query.userId)
  if (orderId && !userId) {
    const response = await getFulfillment(orderId).catch(() => null)
    if (!response?.data) {
      appStore.addToast('订单对话加载失败', 'error')
      return
    }
    const fulfillment = response.data
    userId = fulfillment.owner_user_id_wsh === currentUserId.value
      ? fulfillment.keeper_user_id_wsh || fulfillment.merchant_user_id_wsh
      : fulfillment.owner_user_id_wsh
    if (!userId) {
      appStore.addToast('订单暂无可联系的人员', 'error')
      return
    }
  }
  if (userId) {
    await openConversation({
      other_user_id_wsh: userId,
      other_user_name_wsh: route.query.name,
      order_id_wsh: orderId,
    })
  }
})

onBeforeUnmount(() => {
  if (eventSource) eventSource.close()
})
</script>

<style scoped>
.chat-page { width: 100%; min-width: 0; }

.chat-workspace {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  height: clamp(500px, calc(100dvh - 236px), 740px);
  min-height: 0;
  overflow: hidden;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-sm);
}

.conversation-list {
  display: flex;
  min-width: 0;
  min-height: 0;
  flex-direction: column;
  border-right: 1px solid var(--ref-line);
  background: color-mix(in srgb, var(--ref-cream) 42%, var(--ref-surface));
}

.conversation-list__head {
  display: flex;
  min-height: 56px;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-4);
  color: var(--ref-ink-soft);
  border-bottom: 1px solid var(--ref-line);
  font-size: var(--text-xs);
  font-weight: 600;
}

.conversation-count {
  min-width: 24px;
  padding: 2px var(--space-2);
  color: var(--ref-muted);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-full);
  text-align: center;
  font-variant-numeric: tabular-nums;
}

.conversation-list__scroll { min-height: 0; flex: 1; padding: var(--space-2); overflow-y: auto; }

.conversation-item {
  display: flex;
  width: 100%;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-3);
  color: var(--ref-ink);
  background: transparent;
  border: 1px solid transparent;
  border-radius: var(--radius-control);
  text-align: left;
  transition: background-color var(--transition-fast), border-color var(--transition-fast);
}

.conversation-item:hover { background: color-mix(in srgb, var(--ref-cream) 70%, var(--ref-surface)); }

.conversation-item.is-active { background: var(--ref-surface); border-color: var(--ref-line); box-shadow: var(--shadow-sm); }

.conversation-avatar {
  display: grid;
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  place-items: center;
  overflow: hidden;
  color: var(--ref-brand-deep);
  background: color-mix(in srgb, var(--ref-brand) 12%, var(--ref-surface));
  border-radius: var(--radius-full);
  font-size: var(--text-sm);
  font-weight: 700;
}

.conversation-avatar img { width: 100%; height: 100%; object-fit: cover; }

.conversation-copy { min-width: 0; flex: 1; }

.conversation-heading { display: flex; align-items: center; justify-content: space-between; gap: var(--space-2); }

.conversation-name, .conversation-preview { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.conversation-name { color: var(--ref-ink); font-size: var(--text-sm); font-weight: 600; }

.conversation-preview { margin-top: var(--space-1); color: var(--ref-muted); font-size: var(--text-xs); }

.conversation-unread {
  display: inline-grid;
  min-width: 18px;
  height: 18px;
  padding: 0 var(--space-1);
  place-items: center;
  color: #FFFFFF;
  background: var(--ref-danger);
  border-radius: var(--radius-full);
  font-size: 10px;
  font-weight: 700;
  line-height: 1;
}

.conversation-pane {
  display: flex;
  min-width: 0;
  min-height: 0;
  flex-direction: column;
  background: var(--ref-surface);
}

.conversation-pane__head {
  display: flex;
  min-height: 56px;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-2) var(--space-4);
  border-bottom: 1px solid var(--ref-line);
}

.conversation-pane__title { min-width: 0; }

.conversation-pane__title h2 {
  margin: 0;
  overflow: hidden;
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conversation-pane__title p { margin: var(--space-1) 0 0; color: var(--ref-muted); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }

.message-list {
  display: grid;
  min-height: 120px;
  flex: 1;
  align-content: start;
  gap: var(--space-4);
  padding: var(--space-5);
  overflow-y: auto;
}

.message-row { display: flex; flex-direction: column; align-items: flex-start; gap: var(--space-1); }

.message-row.is-mine { align-items: flex-end; }

.message-time { color: var(--ref-muted); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }

.message-bubble {
  max-width: min(680px, 82%);
  padding: var(--space-3) var(--space-4);
  color: var(--ref-ink-soft);
  background: var(--ref-cream);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.message-row.is-mine .message-bubble { color: var(--ref-cream); background: var(--ref-ink); border-color: var(--ref-ink); }

.message-bubble p {
  margin: 0;
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.message-photo { display: block; margin-bottom: var(--space-2); }

.message-photo img {
  width: auto;
  max-width: 220px;
  max-height: 220px;
  border-radius: var(--radius-control);
  object-fit: cover;
}

.message-file { color: inherit; font-size: var(--text-sm); text-decoration: underline; }

.message-list__empty, .pane-empty { color: var(--ref-muted); font-size: var(--text-sm); text-align: center; }

.message-list__empty { padding: var(--space-8) var(--space-4); }

.pane-empty {
  display: grid;
  flex: 1;
  place-content: center;
  justify-items: center;
  gap: var(--space-3);
}

.pane-empty svg { color: var(--ref-line); }

.pane-empty p { margin: 0; }

.message-composer { flex: 0 0 auto; background: color-mix(in srgb, var(--ref-cream) 42%, var(--ref-surface)); border-top: 1px solid var(--ref-line); }

.photo-drafts { display: flex; gap: var(--space-2); padding: var(--space-3) var(--space-4) 0; overflow-x: auto; }

.photo-draft { position: relative; flex: 0 0 auto; }

.photo-draft img {
  width: 64px;
  height: 64px;
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  object-fit: cover;
}

.photo-draft button {
  position: absolute;
  top: -6px;
  right: -6px;
  display: grid;
  width: 20px;
  height: 20px;
  place-items: center;
  padding: 0;
  color: #FFFFFF;
  background: var(--ref-danger);
  border: 0;
  border-radius: var(--radius-full);
  font-size: var(--text-xs);
  line-height: 1;
}

.message-composer__row { display: flex; align-items: flex-end; gap: var(--space-2); padding: var(--space-3) var(--space-4); }

.composer-photo { width: var(--control-height); flex: 0 0 var(--control-height); padding: 0; }

.composer-input { min-width: 0; flex: 1; resize: none; }

.composer-send { flex: 0 0 auto; }

.chat-empty {
  min-height: 360px;
  align-content: center;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.chat-loading { min-height: 360px; background: var(--ref-surface); border: 1px solid var(--ref-line); border-radius: var(--radius-card); }

.chat-empty__actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: var(--space-2);
  margin-top: var(--space-3);
}

@media (max-width: 900px) {.chat-workspace { grid-template-columns: 1fr; height: auto; }

.conversation-list { border-right: 0; border-bottom: 1px solid var(--ref-line); }

.conversation-list__scroll {
  display: flex;
  max-height: 164px;
  gap: var(--space-2);
  overflow-x: auto;
  overflow-y: hidden;
}

.conversation-item { width: 240px; flex: 0 0 240px; }

.conversation-pane { height: min(62vh, 560px); }
}

@media (max-width: 640px) {.message-list { padding: var(--space-4); }

.message-bubble { max-width: 90%; }

.message-composer__row { padding: var(--space-3); }
}</style>
