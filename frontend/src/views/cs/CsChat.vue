<template>
  <div class="cs-chat">
    <aside class="conv-sidebar" aria-label="会话列表">
      <div class="conv-sidebar__head">
        <h3>会话</h3>
        <button class="btn btn-sm btn-outline" type="button" @click="loadConversations">刷新</button>
      </div>

      <div v-if="convLoading" class="loading small">加载中...</div>
      <div v-else-if="convError" class="empty-inline" role="alert">{{ convError }}</div>
      <div v-else-if="!conversations.length" class="empty-inline">
        暂无会话，用户可从订单或商家页发起咨询
      </div>
      <button
        v-for="c in conversations"
        :key="chatKey(c)"
        class="conv-item"
        :class="{ active: active && chatKey(active) === chatKey(c) }"
        type="button"
        @click="selectChat(c)"
      >
        <div class="conv-head">
          <strong>{{ c.other_user_name_wsh || `用户#${c.other_user_id_wsh}` }}<template v-if="c.order_id_wsh"> · 订单 #{{ c.order_id_wsh }}</template></strong>
          <span v-if="c.unread_count_wsh > 0" class="badge badge-danger">{{ c.unread_count_wsh }}</span>
        </div>
        <span class="conv-preview">{{ c.last_message_wsh || '(空)' }}</span>
      </button>
    </aside>

    <section class="chat-main">
      <template v-if="active">
        <header class="chat-header">
          <strong>{{ activeUserName }}<template v-if="active.order_id_wsh"> · 订单 #{{ active.order_id_wsh }}</template></strong>
        </header>
        <div ref="messageBox" class="message-box">
          <div v-for="m in messages" :key="m.id_wsh" class="msg" :class="{ mine: m.from_user_id_wsh === currentUserId }">
            <div class="msg-bubble">
              <span class="msg-meta">{{ m.from_user_id_wsh === currentUserId ? '我' : activeUserName }}</span>
              <a
                v-if="m.file_url_wsh"
                :href="normalizeMediaUrl(m.file_url_wsh)"
                target="_blank"
                rel="noreferrer"
                class="chat-photo"
              >
                <img v-if="m.type_wsh === 'image' || isImageUrl(m.file_url_wsh)" :src="normalizeMediaUrl(m.file_url_wsh)" alt="图片消息" loading="lazy">
                <span v-else>查看附件</span>
              </a>
              <p v-if="m.content_wsh">{{ m.content_wsh }}</p>
              <time>{{ formatTime(m.created_at_wsh) }}</time>
            </div>
          </div>
          <div v-if="!messages.length" class="empty-inline">开始对话吧</div>
        </div>
        <div class="chat-composer">
          <div v-if="photoUrls.length" class="photo-preview">
            <div v-for="(url, i) in photoUrls" :key="`${url}-${i}`" class="photo-preview-item">
              <img :src="normalizeMediaUrl(url)" :alt="`待发送照片 ${i + 1}`">
              <button class="photo-preview-remove" type="button" :disabled="sending" aria-label="移除照片" @click="photoUrls.splice(i, 1)">✕</button>
            </div>
          </div>
          <footer class="chat-input">
            <input
              ref="fileInput"
              type="file"
              accept="image/*"
              multiple
              class="chat-file-input"
              hidden
              @change="handlePhoto"
            >
            <button class="btn btn-outline chat-photo-btn" type="button" title="发送照片（可多选）" :disabled="sending" @click="fileInput.click()">
              📷
            </button>
            <input
              v-model="draft"
              class="form-control"
              placeholder="输入消息，Enter 发送"
              @keyup.enter="send"
            >
            <button class="btn btn-primary" type="button" :disabled="(!draft.trim() && !photoUrls.length) || sending" @click="send">
              {{ sending ? '发送中...' : '发送' }}
            </button>
          </footer>
        </div>
      </template>

      <div v-else class="chat-empty">
        <div class="chat-empty-inner">
          <div class="chat-empty-icon">💬</div>
          <p>选择会话开始沟通</p>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useCsChatStore } from '@/stores/csChat'
import { getCsConversations } from '@/api/csWorkbench'
import { chatKey, useChat } from '@/composables/useChat'
import { normalizeMediaUrl, isImageUrl } from '@/utils/media'

const route = useRoute()
const authStore = useAuthStore()
const csChatStore = useCsChatStore()
const currentUserId = computed(() => authStore.user?.id_wsh)
const { conversations, convLoading, convError, loadConversations, active, activeUserName, openConversation,
  messages, messageBox, draft, sending, photoUrls, fileInput, handlePhoto, send, receive } = useChat(getCsConversations)

function selectChat(c) {
  if (sending.value) return
  csChatStore.setActive(chatKey(c))
  return openConversation(c)
}

function formatTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString()
}

function openFromRoute() {
  const { userId, orderId, name, bizType, bizId } = route.query
  // 旧业务链接中的用户编号不能当作私聊目标。
  if (!Number(userId) || bizType || bizId) return
  selectChat({ other_user_id_wsh: Number(userId), other_user_name_wsh: name, order_id_wsh: Number(orderId) || null })
}
watch(() => route.query, openFromRoute)

let unsubscribeChat
onMounted(async () => {
  csChatStore.resetUnread()
  unsubscribeChat = csChatStore.onMessage(receive)
  csChatStore.connect()
  await loadConversations()
  if (unsubscribeChat) openFromRoute()
})

onBeforeUnmount(() => {
  unsubscribeChat()
  unsubscribeChat = null
  csChatStore.clearActive()
  csChatStore.resetUnread()
})
</script>

<style scoped>
.cs-chat {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 16px;
  height: calc(100vh - 180px);
  min-height: 420px;
}
@media (max-width: 800px) {
  .cs-chat {
    grid-template-columns: 1fr;
    grid-template-rows: minmax(0, 30%) minmax(0, 1fr);
    height: calc(100vh - 200px);
    min-height: 480px;
  }
  .conv-sidebar {
    overflow-y: auto;
  }
  .chat-main {
    min-height: 0;
  }
}
.conv-sidebar {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: var(--color-card);
  overflow-y: auto;
  padding: 12px;
}
.conv-sidebar__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.conv-sidebar__head h3 {
  margin: 0;
}
.conv-item {
  display: grid;
  gap: 4px;
  width: 100%;
  text-align: left;
  padding: 10px;
  border: 1px solid transparent;
  border-radius: var(--radius-sm);
  background: transparent;
  cursor: pointer;
  color: var(--color-foreground);
}
.conv-item:hover,
.conv-item.active {
  background: var(--color-muted);
  border-color: var(--color-border);
}
.conv-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 6px;
}
.conv-preview {
  font-size: 12px;
  color: var(--color-muted-foreground);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.chat-main {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: var(--color-card);
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}
.chat-header {
  flex: 0 0 auto;
  padding: 12px 16px;
  border-bottom: 1px solid var(--color-border);
}
.message-box {
  flex: 1 1 auto;
  min-height: 120px;
  overflow-y: auto;
  padding: 16px;
  display: grid;
  gap: 10px;
  align-content: start;
}
.msg {
  display: flex;
  justify-content: flex-start;
}
.msg.mine {
  justify-content: flex-end;
}
.msg-bubble {
  max-width: 70%;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  padding: 8px 12px;
  background: var(--color-muted);
  color: var(--color-foreground);
}
.msg.mine .msg-bubble {
  background: color-mix(in srgb, var(--color-primary) 12%, var(--color-card));
}
.msg-meta {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-primary);
}
.msg-bubble p {
  margin: 4px 0;
}
.msg-bubble time {
  font-size: 11px;
  color: var(--color-muted-foreground);
}
.chat-composer {
  border-top: 1px solid var(--color-border);
  flex: 0 0 auto;
  margin-top: auto;
}
.photo-preview {
  display: flex;
  gap: 10px;
  padding: 10px 12px 2px;
  overflow-x: auto;
}
.photo-preview-item {
  position: relative;
  flex: 0 0 auto;
}
.photo-preview-item img {
  display: block;
  width: 64px;
  height: 64px;
  object-fit: cover;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border);
}
.photo-preview-remove {
  position: absolute;
  top: -7px;
  right: -7px;
  display: grid;
  width: 20px;
  height: 20px;
  place-items: center;
  padding: 0;
  color: #fff;
  background: var(--color-danger, #ef4444);
  border: none;
  border-radius: 50%;
  font-size: 12px;
  line-height: 1;
  cursor: pointer;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.3);
}
.photo-preview-remove:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.chat-input {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  height: 56px;
  flex: 0 0 56px;
  box-sizing: border-box;
}
.chat-input input {
  flex: 1;
  min-width: 0;
  height: 36px;
  padding: 0 12px;
  font-size: 14px;
}
.chat-input .btn {
  height: 36px;
  min-height: 0;
  padding: 0 18px;
  flex: 0 0 auto;
}
.chat-photo-btn {
  width: 36px;
  height: 36px;
  min-height: 0;
  padding: 0;
  flex: 0 0 36px;
  font-size: 17px;
  line-height: 1;
}
.chat-photo {
  display: block;
  margin: 4px 0;
}
.chat-photo img {
  max-width: 220px;
  max-height: 220px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border);
  display: block;
}
.chat-empty {
  flex: 1 1 auto;
  min-height: 120px;
  display: grid;
  place-items: center;
  color: var(--color-muted-foreground);
}
.chat-empty-inner {
  text-align: center;
}
.chat-empty-icon {
  font-size: 36px;
  margin-bottom: 8px;
}
.loading.small {
  font-size: 13px;
  padding: 8px 0;
}
.empty-inline {
  color: var(--color-muted-foreground);
  font-size: 13px;
  padding: 12px 0;
  line-height: 1.6;
}
</style>
