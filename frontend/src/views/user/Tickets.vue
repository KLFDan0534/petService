<template>
  <div class="tickets-page section-stack">
    <PageHeader title="我的工单" :description="summaryText">
      <button class="btn btn-primary" type="button" @click="openCreate">提交工单</button>
    </PageHeader>

    <LoadingSpinner v-if="loading && !tickets.length" text="正在加载工单…" />

    <EmptyState v-else-if="loadError && !tickets.length" icon="!" title="工单加载失败" :description="loadError">
      <button class="btn btn-primary" type="button" @click="loadTickets">重新加载</button>
    </EmptyState>

    <EmptyState
      v-else-if="!tickets.length"
      icon="单"
      title="还没有提交过工单"
      description="遇到订单或使用上的问题，提交工单后客服会在这里回复。"
    >
      <button class="btn btn-primary" type="button" @click="openCreate">提交工单</button>
    </EmptyState>

    <template v-else>
      <div v-if="loadError" class="inline-alert" role="alert">
        <span>{{ loadError }}</span>
        <button class="btn btn-sm btn-secondary" type="button" @click="loadTickets">重试</button>
      </div>
      <div class="ticket-list" aria-label="工单列表">
        <button v-for="ticket in tickets" :key="ticket.id_wsh" type="button" class="card ticket-card" @click="openTicket(ticket)">
          <span class="ticket-card__top">
            <span class="ticket-card__title">
              <strong>{{ ticket.title_wsh }}</strong>
              <span :class="['badge', statusBadge(ticket.status_wsh)]">{{ statusLabel(ticket.status_wsh) }}</span>
            </span>
            <span class="ticket-card__meta">#{{ ticket.id_wsh ?? '-' }} · {{ formatDateTime(ticket.created_at_wsh) }}</span>
          </span>
          <span class="ticket-card__tags">
            <span class="badge">{{ categoryLabel(ticket.category_wsh) }}</span>
            <span :class="['badge', priorityBadge(ticket.priority_wsh)]">{{ priorityLabel(ticket.priority_wsh) }}</span>
          </span>
          <span v-if="ticket.content_wsh" class="ticket-card__content">{{ ticket.content_wsh }}</span>
          <span v-if="ticket.result_wsh" class="ticket-card__result"><strong>处理结论</strong>{{ ticket.result_wsh }}</span>
          <span class="ticket-card__action">查看沟通记录 →</span>
        </button>
      </div>
    </template>

    <AppDialog
      :visible="showCreate"
      title="提交工单"
      description="说明发生了什么、涉及哪家门店以及希望如何处理。"
      :width="560"
      :show-close="!creating"
      :close-on-overlay="!creating"
      @close="closeCreate"
    >
      <form id="ticket-create-form" class="ticket-form" @submit.prevent="createTicket">
        <div class="form-group">
          <label for="ticket-title">问题标题</label>
          <input id="ticket-title" v-model.trim="form.title_wsh" required placeholder="例如：寄养期间监控画面无法查看">
        </div>
        <div class="form-row">
          <div class="form-group">
            <label for="ticket-category">工单类型</label>
            <select id="ticket-category" v-model="form.category_wsh" required>
              <option value="appeal">订单申诉</option>
              <option value="complaint">服务投诉</option>
              <option value="other">其他</option>
            </select>
          </div>
          <div class="form-group">
            <label for="ticket-priority">紧急程度</label>
            <select id="ticket-priority" v-model="form.priority_wsh" required>
              <option value="low">低</option>
              <option value="medium">普通</option>
              <option value="high">紧急</option>
            </select>
          </div>
        </div>
        <div class="form-group">
          <label for="ticket-merchant">关联门店</label>
          <select id="ticket-merchant" v-model="form.merchant_id_wsh" required :disabled="merchantsLoading">
            <option :value="null" disabled>{{ merchantsLoading ? '正在加载门店…' : '请选择商家' }}</option>
            <option v-for="merchant in approvedMerchants" :key="merchant.id_wsh" :value="merchant.id_wsh">{{ merchant.name_wsh }}</option>
          </select>
          <p v-if="merchantError" class="field-error" role="alert">
            {{ merchantError }}
            <button type="button" @click="loadMerchants">重试</button>
          </p>
        </div>
        <div class="form-group">
          <label for="ticket-content">详细说明</label>
          <textarea id="ticket-content" v-model.trim="form.content_wsh" rows="4" required placeholder="请描述经过、涉及订单和期望处理方式" />
        </div>
      </form>
      <template #footer>
        <button class="btn btn-secondary" type="button" :disabled="creating" @click="closeCreate">取消</button>
        <button class="btn btn-primary" type="submit" form="ticket-create-form" :disabled="creating || merchantsLoading || !approvedMerchants.length">
          {{ creating ? '提交中…' : '提交工单' }}
        </button>
      </template>
    </AppDialog>

    <AppDialog
      :visible="!!selectedTicket"
      :title="selectedTicket?.title_wsh || '工单详情'"
      :width="680"
      @close="closeTicket"
    >
      <div v-if="selectedTicket" class="ticket-detail">
        <div class="ticket-detail__badges">
          <span :class="['badge', statusBadge(selectedTicket.status_wsh)]">{{ statusLabel(selectedTicket.status_wsh) }}</span>
          <span class="badge">{{ categoryLabel(selectedTicket.category_wsh) }}</span>
          <span :class="['badge', priorityBadge(selectedTicket.priority_wsh)]">{{ priorityLabel(selectedTicket.priority_wsh) }}</span>
          <span class="ticket-detail__time">{{ formatDateTime(selectedTicket.created_at_wsh) }}</span>
        </div>
        <p class="ticket-detail__content">{{ selectedTicket.content_wsh }}</p>
        <p v-if="selectedTicket.result_wsh" class="ticket-detail__result">
          <strong>处理结果</strong>{{ selectedTicket.result_wsh }}
        </p>

        <section class="ticket-thread" aria-labelledby="ticket-thread-title">
          <h3 id="ticket-thread-title">沟通记录</h3>
          <div v-if="messagesLoading" class="loading">正在加载消息…</div>
          <div v-else-if="messagesError" class="inline-alert" role="alert">
            <span>{{ messagesError }}</span>
            <button class="btn btn-sm btn-secondary" type="button" @click="retryMessages">重试</button>
          </div>
          <p v-else-if="!messages.length" class="ticket-thread__empty">暂无消息</p>
          <div v-else class="ticket-messages">
            <article v-for="message in messages" :key="message.id_wsh" class="ticket-message" :class="{ 'is-mine': isMine(message) }">
              <header>
                <strong>{{ isMine(message) ? '我' : '客服' }}</strong>
                <time>{{ formatDateTime(message.created_at_wsh) }}</time>
              </header>
              <p>{{ message.content_wsh }}</p>
            </article>
          </div>
        </section>

        <div v-if="editing" class="form-group">
          <label for="ticket-evidence">补充回复</label>
          <textarea id="ticket-evidence" v-model.trim="evidenceContent" rows="3" placeholder="补充问题经过或说明" />
        </div>
        <div class="ticket-detail__actions">
          <button v-if="!editing" class="btn btn-secondary" type="button" @click="editing = true">补充回复</button>
          <template v-else>
            <button class="btn btn-secondary" type="button" :disabled="evidenceSubmitting" @click="cancelEvidence">取消</button>
            <button class="btn btn-primary" type="button" :disabled="evidenceSubmitting || !evidenceContent" @click="submitEvidence">
              {{ evidenceSubmitting ? '提交中…' : '提交回复' }}
            </button>
          </template>
        </div>
      </div>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { getMyTickets, createTicket as apiCreateTicket, getTicketMessages, sendTicketMessage } from '@/api/ticket'
import { getMerchants } from '@/api/merchant'
import { TicketStatus, TicketCategoryMap, getStatusLabel, getStatusBadge } from '@/constants/statusMaps'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { formatDateTime } from '@/utils/format'

const authStore = useAuthStore()
const appStore = useAppStore()
const tickets = ref([])
const loading = ref(true)
const loadError = ref('')
const showCreate = ref(false)
const creating = ref(false)
const approvedMerchants = ref([])
const merchantsLoading = ref(false)
const merchantError = ref('')
const selectedTicket = ref(null)
const messages = ref([])
const messagesLoading = ref(false)
const messagesError = ref('')
const editing = ref(false)
const evidenceContent = ref('')
const evidenceSubmitting = ref(false)
const form = reactive({ title_wsh: '', content_wsh: '', category_wsh: 'appeal', priority_wsh: 'medium', merchant_id_wsh: null })
let messageRequestSequence = 0

const currentUserId = computed(() => authStore.user?.id_wsh)
const openCount = computed(() => tickets.value.filter(ticket => ['pending', 'processing'].includes(ticket.status_wsh)).length)
const summaryText = computed(() => {
  if (loading.value && !tickets.value.length) return '正在加载你的工单记录…'
  return tickets.value.length ? `共 ${tickets.value.length} 个工单，其中 ${openCount.value} 个尚未结案。` : '订单申诉、使用问题与建议都可以在这里提交并跟进。'
})

const PRIORITY_LABELS = { high: '紧急', medium: '普通', low: '低' }
const PRIORITY_BADGES = { high: 'badge-warning', medium: 'badge-info', low: 'badge-secondary' }
function categoryLabel(value) { return getStatusLabel(TicketCategoryMap, value) }
function statusLabel(value) { return getStatusLabel(TicketStatus, value) }
function statusBadge(value) { return getStatusBadge(TicketStatus, value) }
function priorityLabel(value) { return PRIORITY_LABELS[value] || value || '普通' }
function priorityBadge(value) { return PRIORITY_BADGES[value] || 'badge-secondary' }
function isMine(message) { return String(message.user_id_wsh) === String(currentUserId.value) }
function errorText(error, fallback) { return error?.response?.data?.message || error?.message || fallback }

function resetForm() {
  Object.assign(form, { title_wsh: '', content_wsh: '', category_wsh: 'appeal', priority_wsh: 'medium', merchant_id_wsh: null })
}

async function loadTickets() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await getMyTickets()
    if (response.code !== 200) throw new Error(response.message || '工单加载失败')
    tickets.value = Array.isArray(response.data) ? response.data : []
  } catch (error) {
    loadError.value = errorText(error, '工单加载失败')
  } finally {
    loading.value = false
  }
}

async function loadMerchants() {
  if (merchantsLoading.value) return
  merchantsLoading.value = true
  merchantError.value = ''
  try {
    const response = await getMerchants()
    if (response.code !== 200) throw new Error(response.message || '门店加载失败')
    approvedMerchants.value = (response.data || []).filter(merchant => merchant.status_wsh === 1)
  } catch (error) {
    merchantError.value = errorText(error, '门店加载失败')
  } finally {
    merchantsLoading.value = false
  }
}

function openCreate() {
  resetForm()
  showCreate.value = true
  if (!approvedMerchants.value.length) loadMerchants()
}

function closeCreate() {
  if (!creating.value) showCreate.value = false
}

async function createTicket() {
  if (creating.value || !form.merchant_id_wsh) return
  creating.value = true
  try {
    const response = await apiCreateTicket({ ...form })
    if (response.code !== 200) throw new Error(response.message || '创建失败')
    tickets.value = [response.data, ...tickets.value]
    showCreate.value = false
    resetForm()
    appStore.addToast('工单已提交', 'success')
  } catch (error) {
    appStore.addToast(errorText(error, '创建失败'), 'error')
  } finally {
    creating.value = false
  }
}

async function openTicket(ticket) {
  selectedTicket.value = ticket
  editing.value = false
  evidenceContent.value = ''
  await loadMessages(ticket.id_wsh)
}

function closeTicket() {
  messageRequestSequence += 1
  selectedTicket.value = null
  messages.value = []
  messagesError.value = ''
  editing.value = false
  evidenceContent.value = ''
}

async function loadMessages(ticketId) {
  const requestId = ++messageRequestSequence
  messagesLoading.value = true
  messagesError.value = ''
  messages.value = []
  try {
    const response = await getTicketMessages(ticketId)
    if (requestId !== messageRequestSequence) return
    if (response.code !== 200) throw new Error(response.message || '消息加载失败')
    messages.value = Array.isArray(response.data) ? response.data : []
  } catch (error) {
    if (requestId === messageRequestSequence) messagesError.value = errorText(error, '消息加载失败')
  } finally {
    if (requestId === messageRequestSequence) messagesLoading.value = false
  }
}

function retryMessages() {
  if (selectedTicket.value) loadMessages(selectedTicket.value.id_wsh)
}

async function submitEvidence() {
  if (!selectedTicket.value || evidenceSubmitting.value || !evidenceContent.value.trim()) return
  evidenceSubmitting.value = true
  try {
    const response = await sendTicketMessage(selectedTicket.value.id_wsh, { content_wsh: evidenceContent.value.trim() })
    if (response.code !== 200) throw new Error(response.message || '提交失败')
    messages.value = [...messages.value, response.data]
    evidenceContent.value = ''
    editing.value = false
    appStore.addToast('回复已提交', 'success')
  } catch (error) {
    appStore.addToast(errorText(error, '提交失败'), 'error')
  } finally {
    evidenceSubmitting.value = false
  }
}

function cancelEvidence() {
  editing.value = false
  evidenceContent.value = ''
}

onMounted(() => loadTickets())
</script>

<style scoped>
.tickets-page { width: 100%; }
.ticket-list { display: grid; gap: var(--space-3); }
.ticket-card { display: grid; width: 100%; gap: var(--space-3); color: var(--ref-ink); text-align: left; }
.ticket-card:hover { border-color: color-mix(in srgb, var(--ref-brand) 42%, var(--ref-line)); background: color-mix(in srgb, var(--ref-cream) 35%, var(--ref-surface)); }
.ticket-card__top { display: flex; align-items: flex-start; justify-content: space-between; gap: var(--space-4); }
.ticket-card__title { display: flex; flex-wrap: wrap; align-items: center; gap: var(--space-2); }
.ticket-card__title strong { font-size: var(--text-base); }
.ticket-card__meta, .ticket-card__action { color: var(--ref-muted); font-size: var(--text-xs); }
.ticket-card__tags { display: flex; flex-wrap: wrap; gap: var(--space-2); }
.ticket-card__content { color: var(--ref-ink-soft); line-height: var(--leading-relaxed); }
.ticket-card__result { padding: var(--space-3); color: var(--ref-ink-soft); background: var(--ref-cream); border-radius: var(--radius-control); font-size: var(--text-xs); }
.ticket-card__result strong { margin-right: var(--space-2); color: var(--ref-ink); }
.ticket-card__action { color: var(--ref-brand-deep); font-weight: 600; }
.ticket-form { display: grid; }
.field-error { display: flex; align-items: center; gap: var(--space-2); margin-top: var(--space-2); color: var(--ref-danger); font-size: var(--text-xs); }
.field-error button { padding: 0; color: var(--ref-brand-deep); background: transparent; border: 0; text-decoration: underline; }
.ticket-detail { display: grid; gap: var(--space-4); }
.ticket-detail__badges { display: flex; flex-wrap: wrap; align-items: center; gap: var(--space-2); }
.ticket-detail__time { margin-left: auto; color: var(--ref-muted); font-size: var(--text-xs); }
.ticket-detail__content { color: var(--ref-ink-soft); line-height: var(--leading-relaxed); white-space: pre-wrap; }
.ticket-detail__result { padding: var(--space-3); color: var(--ref-success); background: color-mix(in srgb, var(--ref-success) 8%, var(--ref-surface)); border: 1px solid color-mix(in srgb, var(--ref-success) 24%, var(--ref-line)); border-radius: var(--radius-control); }
.ticket-detail__result strong { display: block; margin-bottom: var(--space-1); color: var(--ref-ink); }
.ticket-thread { display: grid; gap: var(--space-3); padding-top: var(--space-4); border-top: 1px solid var(--ref-line); }
.ticket-thread h3 { font-size: var(--text-base); }
.ticket-thread__empty { color: var(--ref-muted); }
.ticket-messages { display: grid; gap: var(--space-3); }
.ticket-message { width: min(88%, 520px); padding: var(--space-3); background: var(--ref-sand); border-radius: var(--radius-control); }
.ticket-message.is-mine { justify-self: end; background: color-mix(in srgb, var(--ref-brand) 9%, var(--ref-surface)); border: 1px solid color-mix(in srgb, var(--ref-brand) 24%, var(--ref-line)); }
.ticket-message header { display: flex; justify-content: space-between; gap: var(--space-3); margin-bottom: var(--space-2); color: var(--ref-muted); font-size: var(--text-xs); }
.ticket-message header strong { color: var(--ref-ink-soft); }
.ticket-message p { color: var(--ref-ink); line-height: var(--leading-relaxed); white-space: pre-wrap; }
.ticket-detail__actions { display: flex; justify-content: flex-end; gap: var(--space-2); padding-top: var(--space-3); border-top: 1px solid var(--ref-line); }
.inline-alert { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); padding: var(--space-3) var(--space-4); color: var(--ref-danger); background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface)); border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line)); border-radius: var(--radius-control); }

@media (max-width: 600px) {
  .ticket-card__top, .ticket-detail__time { align-items: flex-start; flex-direction: column; margin-left: 0; }
}
</style>
