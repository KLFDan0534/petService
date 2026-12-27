<template>
  <div class="ticket-detail-page section-stack">
    <nav class="breadcrumb" aria-label="面包屑">
      <router-link to="/dashboard">首页</router-link>
      <span aria-hidden="true">/</span>
      <router-link to="/tickets">我的工单</router-link>
      <span aria-hidden="true">/</span>
      <span>{{ ticket?.title_wsh || `工单 #${ticketId}` }}</span>
    </nav>

    <LoadingSpinner v-if="loading" text="正在加载工单…" />

    <EmptyState
      v-else-if="!ticket"
      icon="单"
      title="找不到这条工单"
      description="它可能已被删除，或不属于当前账号。"
    >
      <router-link to="/tickets" class="btn btn-primary">返回工单列表</router-link>
    </EmptyState>

    <template v-else>
      <PageHeader
        :title="ticket.title_wsh || '工单'"
        :description="ticket.content_wsh || '查看工单进度与沟通记录。'"
      >
        <router-link to="/tickets" class="btn btn-secondary">返回列表</router-link>
        <button v-if="isOpen" type="button" class="btn btn-danger" :disabled="closing" @click="handleClose">
          {{ closing ? '关闭中…' : '关闭工单' }}
        </button>
      </PageHeader>

      <dl class="fact-grid">
        <div>
          <dt>状态</dt>
          <dd><span :class="['badge', statusBadge(ticket.status_wsh)]">{{ statusLabel(ticket.status_wsh) }}</span></dd>
        </div>
        <div>
          <dt>类型</dt>
          <dd>{{ categoryLabel(ticket.category_wsh) }}</dd>
        </div>
        <div>
          <dt>紧急程度</dt>
          <dd>{{ priorityLabel(ticket.priority_wsh) }}</dd>
        </div>
        <div>
          <dt>提交时间</dt>
          <dd class="tabular">{{ formatDateTime(ticket.created_at_wsh) }}</dd>
        </div>
      </dl>

      <section v-if="ticket.result_wsh" class="card result-card" aria-label="处理结论">
        <p class="result-card__label">处理结论</p>
        <p class="result-card__text">{{ ticket.result_wsh }}</p>
      </section>

      <section class="card thread-card" aria-labelledby="thread-title">
        <header class="thread-card__head">
          <h2 id="thread-title">沟通记录</h2>
          <p>{{ isOpen ? '客服的回复会出现在这里，你也可以随时补充说明。' : '该工单已结束，记录保留可随时查看。' }}</p>
        </header>

        <p v-if="!messages.length" class="thread-empty">
          {{ isOpen ? '客服还没有回复，通常会在 2 小时内响应。' : '暂无消息记录。' }}
        </p>
        <div v-else class="thread">
          <article
            v-for="message in messages"
            :key="message.id_wsh"
            class="message"
            :class="{ 'is-mine': message.user_id_wsh === currentUserId }"
          >
            <header>
              <strong>{{ message.user_id_wsh === currentUserId ? '我' : '客服' }}</strong>
              <time>{{ formatDateTime(message.created_at_wsh) }}</time>
            </header>
            <p>{{ message.content_wsh }}</p>
          </article>
        </div>

        <form v-if="isOpen" class="reply-form" @submit.prevent="handleReply">
          <textarea
            v-model="draft"
            rows="3"
            placeholder="补充说明或更多细节…"
            :disabled="sending"
          />
          <div class="reply-form__foot">
            <p>回复将追加到该工单的沟通记录中。</p>
            <button type="submit" class="btn btn-primary" :disabled="sending || !draft.trim()">
              {{ sending ? '发送中…' : '发送' }}
            </button>
          </div>
        </form>
        <p v-else class="thread-closed">该工单已关闭，如需继续沟通请新建一条工单。</p>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import { getMyTickets, getTicketMessages, sendTicketMessage, closeTicket } from '@/api/ticket'
import { TicketStatus, getStatusBadge, getStatusLabel } from '@/constants/statusMaps'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const authStore = useAuthStore()
const appStore = useAppStore()

const ticketId = String(route.params.id ?? '')
const ticket = ref(null)
const messages = ref([])
const loading = ref(true)
const sending = ref(false)
const closing = ref(false)
const draft = ref('')
const currentUserId = authStore.user?.id_wsh

const isOpen = computed(() => ['pending', 'processing'].includes(ticket.value?.status_wsh))

const CATEGORY_MAP = {
  appeal: '订单申诉',
  complaint: '服务投诉',
  question: '使用咨询',
  suggestion: '产品建议',
  other: '其他',
}
const PRIORITY_MAP = { low: '低', medium: '普通', high: '紧急', urgent: '紧急' }

function categoryLabel(category) {
  return CATEGORY_MAP[category] || category || '其他'
}

function priorityLabel(priority) {
  return PRIORITY_MAP[priority] || priority || '普通'
}

function statusLabel(status) {
  return getStatusLabel(TicketStatus, status)
}

function statusBadge(status) {
  return getStatusBadge(TicketStatus, status)
}

onMounted(async () => {
  try {
    const [listRes, msgRes] = await Promise.all([getMyTickets(), getTicketMessages(ticketId)])
    if (listRes.code === 200) {
      const list = Array.isArray(listRes.data) ? listRes.data : []
      ticket.value = list.find((item) => String(item.id_wsh) === ticketId) ?? null
    }
    if (msgRes.code === 200) messages.value = Array.isArray(msgRes.data) ? msgRes.data : []
  } catch (error) {
    appStore.addToast(error?.message || '工单详情加载失败', 'error')
  } finally {
    loading.value = false
  }
})

async function handleReply() {
  if (!draft.value.trim() || sending.value) return
  sending.value = true
  try {
    const res = await sendTicketMessage(ticketId, { content_wsh: draft.value.trim() })
    if (res.code === 200) {
      if (res.data) messages.value = [...messages.value, res.data]
      else messages.value = [...messages.value, {
        id_wsh: Date.now(),
        content_wsh: draft.value.trim(),
        created_at_wsh: new Date().toISOString(),
        user_id_wsh: currentUserId,
      }]
      draft.value = ''
      appStore.addToast('已回复', 'success')
    } else {
      appStore.addToast(res.message || '发送失败', 'error')
    }
  } catch (error) {
    appStore.addToast(error?.message || '发送失败，请稍后重试', 'error')
  } finally {
    sending.value = false
  }
}

async function handleClose() {
  if (!ticket.value || closing.value) return
  closing.value = true
  try {
    const res = await closeTicket(ticketId)
    if (res.code === 200) {
      ticket.value = { ...ticket.value, status_wsh: 'closed' }
      appStore.addToast('工单已关闭', 'success')
    } else {
      appStore.addToast(res.message || '关闭失败', 'error')
    }
  } catch (error) {
    appStore.addToast(error?.message || '关闭失败，请稍后重试', 'error')
  } finally {
    closing.value = false
  }
}
</script>

<style scoped>
.ticket-detail-page {
  width: 100%;
  max-width: var(--layout-max);
  margin-inline: auto;
}

.fact-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-4);
  margin: 0;
  padding: var(--space-5);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.fact-grid dt {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 600;
}

.fact-grid dd {
  margin: var(--space-2) 0 0;
  color: var(--ref-ink);
  font-size: var(--text-sm);
}

.tabular {
  font-variant-numeric: tabular-nums;
}

.result-card__label {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 600;
}

.result-card__text {
  margin-top: var(--space-2);
  color: var(--ref-ink-soft);
  line-height: var(--leading-relaxed);
  overflow-wrap: anywhere;
}

.thread-card {
  display: grid;
  gap: var(--space-4);
}

.thread-card__head h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  line-height: var(--leading-tight);
}

.thread-card__head p {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-sm);
}

.thread {
  display: grid;
  gap: var(--space-3);
}

.thread-empty,
.thread-closed {
  padding: var(--space-4);
  color: var(--ref-muted);
  background: var(--ref-canvas);
  border: 1px dashed var(--ref-line);
  border-radius: var(--radius-control);
  font-size: var(--text-sm);
}

.message {
  max-width: 78%;
  padding: var(--space-3) var(--space-4);
  background: var(--ref-canvas);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
}

.message.is-mine {
  margin-left: auto;
  background: color-mix(in srgb, var(--ref-brand) 8%, var(--ref-surface));
  border-color: color-mix(in srgb, var(--ref-brand) 26%, var(--ref-line));
}

.message header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  margin-bottom: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.message header strong {
  color: var(--ref-ink-soft);
}

.message p {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  overflow-wrap: anywhere;
}

.reply-form {
  display: grid;
  gap: var(--space-3);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.reply-form__foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}

.reply-form__foot p {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

@media (max-width: 900px) {
  .fact-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .message {
    max-width: 100%;
  }
}
</style>
