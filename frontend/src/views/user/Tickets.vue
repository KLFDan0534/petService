<template>
  <div class="tickets-page section-stack">
    <PageHeader title="我的投诉" description="投诉由平台管理员审核，处理结果会在这里和消息通知中显示。">
      <button class="btn btn-primary" type="button" :disabled="loading" @click="openCreate">发起投诉</button>
    </PageHeader>

    <section class="section-stack" aria-label="投诉记录">
      <div v-if="loadError && issues.length" class="inline-alert" role="alert">
        <span>{{ loadError }}</span>
        <button class="btn btn-sm btn-secondary" type="button" :disabled="loading" @click="loadIssues">重试</button>
      </div>
      <div v-if="issues.length" class="toolbar">
        <div class="toolbar__group" role="group" aria-label="投诉状态筛选">
          <button
            v-for="tab in statusTabs"
            :key="tab.key"
            type="button"
            class="btn btn-sm"
            :class="statusFilter === tab.key ? 'btn-primary' : 'btn-secondary'"
            :aria-pressed="statusFilter === tab.key"
            :disabled="loading"
            @click="statusFilter = tab.key"
          >{{ tab.label }}</button>
          <button
            v-if="history.length"
            type="button"
            class="btn btn-sm"
            :class="statusFilter === 'history' ? 'btn-primary' : 'btn-secondary'"
            :aria-pressed="statusFilter === 'history'"
            @click="statusFilter = 'history'"
          >历史工单</button>
        </div>
      </div>

      <LoadingSpinner v-if="loading && !issues.length" text="正在加载投诉记录…" />

      <EmptyState v-else-if="loadError && !issues.length" icon="!" title="投诉记录加载失败" :description="loadError">
        <button class="btn btn-primary" type="button" @click="loadIssues">重新加载</button>
      </EmptyState>

      <EmptyState
        v-else-if="!filteredIssues.length"
        icon="单"
        :title="statusFilter === 'all' ? '还没有投诉记录' : '该状态下暂无记录'"
        :description="statusFilter === 'all' ? '选择本人订单后，可投诉本次服务或该单寄养员。' : '换一个状态查看其他记录。'"
      />

      <template v-else>
        <div class="issue-list">
          <button v-for="c in pagedIssues" :key="c.kind_wsh + ':' + c.id_wsh" type="button" class="card issue-card" @click="openDetail(c)">
            <span class="issue-card__top">
              <span class="issue-card__title">
                <strong>{{ c.title_wsh || issueLabel(c) }}</strong>
                <span :class="['badge', statusInfo(c)?.badge]">{{ statusInfo(c)?.label || c.status_wsh }}</span>
              </span>
              <span class="issue-card__meta">
                #{{ c.id_wsh ?? '-' }} · {{ formatTime(c.created_at_wsh) }}
                <template v-if="c.order_id_wsh"> · 订单 {{ evidenceOrderNo(c) }}</template>
              </span>
            </span>

            <span v-if="c.content_wsh" class="issue-card__content">{{ c.content_wsh }}</span>

            <span v-if="c.evidence_summary_wsh" class="issue-card__evidence">
              聊天 {{ c.evidence_summary_wsh.chat_message_count_wsh || 0 }} 条
              · 照护记录 {{ c.evidence_summary_wsh.care_record_count_wsh || 0 }} 条
            </span>

            <span v-if="c.result_wsh" class="issue-card__result">
              <strong>处理结果</strong>{{ c.result_wsh }}
            </span>

            <span class="issue-card__action">查看详情 →</span>
          </button>
        </div>
        <PaginationBar
          :page="currentPage"
          :page-size="pageSize"
          :total="total"
          :page-sizes="pageSizes"
          label="投诉列表分页"
          @update:page="setPage"
          @update:page-size="setPageSize"
        />
      </template>
    </section>

    <AppDialog
      :visible="!!selectedIssue"
      :title="selectedIssue?.title_wsh || '投诉详情'"
      :width="680"
      @close="closeDetail"
    >
      <div v-if="selectedIssue" class="issue-detail">
        <div class="issue-detail__badges">
          <span class="badge">{{ issueLabel(selectedIssue) }} #{{ selectedIssue.id_wsh }}</span>
          <span v-if="selectedIssue.order_id_wsh">订单 {{ evidenceOrderNo(selectedIssue) }}</span>
          <span :class="['badge', statusInfo(selectedIssue)?.badge]">{{ statusInfo(selectedIssue)?.label || selectedIssue.status_wsh }}</span>
          <span class="issue-detail__time">{{ formatTime(selectedIssue.created_at_wsh) }}</span>
        </div>

        <p class="detail-text">{{ selectedIssue.content_wsh }}</p>

        <div v-if="evidencePhotos.length" class="photo-grid">
          <a
            v-for="(url, index) in evidencePhotos"
            :key="url"
            :href="url"
            target="_blank"
            rel="noreferrer"
            class="photo-grid__item"
          >
            <img :src="url" :alt="'投诉照片 ' + (index + 1)" loading="lazy">
          </a>
        </div>

        <p v-if="selectedIssue.result_wsh" class="result-box">
          <strong>处理意见</strong>{{ selectedIssue.result_wsh }}
        </p>

        <section v-if="messagesLoading || messagesError || detailMessages.length" class="thread" aria-labelledby="issue-thread-title">
          <h3 id="issue-thread-title">历史留言</h3>
          <LoadingSpinner v-if="messagesLoading" text="正在加载历史留言…" />
          <div v-else-if="messagesError" class="inline-alert" role="alert">
            <span>{{ messagesError }}</span>
            <button class="btn btn-sm btn-secondary" type="button" @click="retryDetailMessages">重试</button>
          </div>
          <div v-else class="message-list">
            <article
              v-for="m in detailMessages"
              :key="m.id_wsh"
              class="message"
              :class="{ 'is-mine': isMine(m) }"
            >
              <header>
                <strong>{{ isMine(m) ? '我' : m.from_user_name_wsh || '客服' }}</strong>
                <time>{{ formatTime(m.created_at_wsh) }}</time>
              </header>
              <p v-if="m.content_wsh">{{ m.content_wsh }}</p>
              <a v-if="attachment(m.file_url_wsh)" :href="attachment(m.file_url_wsh)" target="_blank" rel="noreferrer">查看附件</a>
            </article>
          </div>
        </section>
      </div>
    </AppDialog>

    <AppDialog
      :visible="!!form"
      title="发起投诉"
      description="平台管理员将查看你的说明、照片和该订单的会话与照护记录。"
      :width="560"
      :show-close="!submitting"
      @close="closeCreate"
    >
      <form v-if="form" id="complaint-form" class="stack-form" @submit.prevent="createIssue">
        <div class="form-group">
          <label for="cp-order">关联订单</label>
          <select id="cp-order" v-model="form.orderId" required :disabled="!form.orders.length || submitting" @change="form.type = 'service'">
            <option :value="null" disabled>{{ form.loading ? '正在加载订单…' : '请选择本人订单' }}</option>
            <option v-for="order in form.orders" :key="order.id_wsh" :value="order.id_wsh">
              {{ [order.order_no_wsh || '#' + order.id_wsh, order.service_name_wsh, order.pet_name_wsh, order.merchant_name_wsh].filter(Boolean).join(' · ') }}
            </option>
          </select>
          <div v-if="form.error" class="inline-alert" role="alert">
            <span>{{ form.error }}</span>
            <button type="button" class="btn btn-sm btn-secondary" @click="loadTargets">重试</button>
          </div>
          <p v-else-if="!form.loading" class="field-hint">
            {{ form.orders.length ? '更早的订单可从订单详情发起投诉。' : '暂无可投诉的订单。' }}
          </p>
        </div>
        <div v-if="selectedOrder" class="form-group">
          <label for="cp-target">投诉对象</label>
          <select id="cp-target" v-model="form.type" :disabled="submitting || !selectedOrder.keeper_id_wsh">
            <option value="service">本次服务</option>
            <option v-if="selectedOrder.keeper_id_wsh" value="keeper">
              寄养员 · {{ selectedOrder.keeper_name_wsh || '#' + selectedOrder.keeper_id_wsh }}
            </option>
          </select>
        </div>
        <div class="form-group">
          <label for="cp-content">投诉说明</label>
          <textarea id="cp-content" v-model="form.content" required rows="4" maxlength="2000" :disabled="submitting" placeholder="请说明发生了什么，以及希望平台如何处理。" />
        </div>
        <div class="form-group">
          <label for="cp-photos">照片证据（至少一张）</label>
          <input id="cp-photos" type="file" accept="image/jpeg,image/png,image/gif,image/bmp" multiple :disabled="form.uploading || submitting" @change="uploadPhotos">
          <p v-if="form.uploading" role="status" class="field-hint">正在上传…</p>
          <p v-if="form.uploadError" role="alert" class="field-error">{{ form.uploadError }}</p>
          <div v-if="form.photos.length" class="photo-grid">
            <button v-for="(photo, i) in form.photos" :key="photo" type="button" :disabled="submitting" @click="form.photos.splice(i, 1)">
              <img :src="attachment(photo)" :alt="'投诉照片 ' + (i + 1)">
              移除
            </button>
          </div>
        </div>
      </form>
      <template #footer>
        <button class="btn btn-secondary" type="button" :disabled="submitting" @click="closeCreate">取消</button>
        <button class="btn btn-primary" type="submit" form="complaint-form" :disabled="!canSubmit">
          {{ submitting ? '提交中…' : '提交投诉' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { attachment, parseImages } from '@/utils/media'
import { getMyComplaints, createComplaint as apiCreateComplaint, getComplaintTargets, getComplaintMessages } from '@/api/complaint'
import { getMyTickets, getTicketMessages } from '@/api/ticket'
import { getOrder } from '@/api/order'
import { uploadToDirectory } from '@/services/fileService'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { ComplaintStatus, TicketStatus } from '@/constants/statusMaps'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const authStore = useAuthStore()

const issues = ref([])
const loading = ref(true)
const loadError = ref('')
const submitting = ref(false)
const form = ref(null)
const selectedOrder = computed(() => form.value?.orders.find(o => o.id_wsh === form.value.orderId))
const canSubmit = computed(() => !submitting.value && selectedOrder.value && form.value.content.trim()
  && !form.value.uploading && form.value.photos.length > 0)
const selectedIssue = ref(null)
const detailMessages = ref([])
const messagesLoading = ref(false)
const messagesError = ref('')
const evidencePhotos = computed(() => parseImages(selectedIssue.value?.images_wsh).filter(attachment))

function isMine(message) {
  const id = message.from_user_id_wsh ?? message.user_id_wsh
  return id != null && String(id) === String(authStore.user?.id_wsh)
}

function issueLabel(issue) {
  if (issue.kind_wsh === 'ticket') return '历史工单'
  if (issue.target_type_wsh === 'keeper') return '寄养员投诉'
  return issue.target_type_wsh === 'service' ? '服务投诉' : '历史投诉'
}

const statusFilter = ref('all')
const statusTabs = [{ key: 'all', label: '全部投诉' }, ...Object.entries(ComplaintStatus).map(([key, status]) => ({ key, label: status.label }))]
const history = computed(() => issues.value.filter(c => c.kind_wsh === 'ticket'))
const filteredIssues = computed(() => statusFilter.value === 'history' ? history.value
  : issues.value.filter(c => c.kind_wsh === 'complaint' && (statusFilter.value === 'all' || c.status_wsh === statusFilter.value)))
const { currentPage, pageSize, pageSizes, total, paged: pagedIssues, setPage, setPageSize } = usePagination(filteredIssues)
watch(statusFilter, () => { currentPage.value = 1 })

onMounted(loadIssues)
watch(() => route.fullPath, applyRoute)

function applyRoute() {
  if (loading.value) return
  selectedIssue.value = null
  form.value = null
  if (route.query.orderId) {
    openCreate()
    return
  }
  const kind = route.query.complaintId ? 'complaint' : 'ticket'
  const id = route.query.complaintId || route.query.ticketId
  if (!id) return
  const issue = issues.value.find(c => c.kind_wsh === kind && String(c.id_wsh) === String(id))
  if (issue) {
    statusFilter.value = kind === 'ticket' ? 'history' : 'all'
    openDetail(issue)
  }
  else if (!loadError.value) appStore.addToast('找不到这条记录', 'error')
}

function errorText(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback
}

async function loadTargets() {
  const draft = form.value
  const orderId = Number(route.query.orderId)
  draft.loading = true
  draft.error = ''
  try {
    const r = await getComplaintTargets()
    if (r.code !== 200) throw new Error(r.message || '订单加载失败')
    const orders = r.data?.orders_wsh || []
    // 最近 50 单以外的订单只按本人订单详情补全，不采信链接中的投诉对象。
    if (orderId && !orders.some(o => o.id_wsh === orderId)) {
      const { code, data } = await getOrder(orderId)
      if (code !== 200 || data?.id_wsh !== orderId || !data.owner_id_wsh || data.owner_id_wsh !== authStore.user?.id_wsh) {
        throw new Error('无法关联该订单，请确认订单归属')
      }
      orders.unshift(data)
    }
    draft.orders = orders
    draft.orderId = orderId || null
  } catch (error) {
    draft.error = errorText(error, '订单加载失败')
  } finally {
    draft.loading = false
  }
}

async function uploadPhotos(event) {
  const input = event.target
  const draft = form.value
  draft.uploading = true
  draft.uploadError = ''
  try {
    for (const file of Array.from(input.files)) {
      const photo = await uploadToDirectory('complaints', file)
      if (!attachment(photo?.url_wsh)) throw new Error('照片上传失败，请重试')
      draft.photos.push(photo.url_wsh)
      if (draft !== form.value) break
    }
  } catch (error) {
    draft.uploadError = errorText(error, '照片上传失败，请重试')
  } finally {
    input.value = ''
    draft.uploading = false
  }
}

async function loadIssues() {
  if (loading.value && issues.value.length) return
  loading.value = true
  loadError.value = ''
  const errors = []
  async function fetchList(kind, request, label) {
    try {
      const response = await request()
      if (response.code !== 200) throw new Error(response.message || '请重试')
      return (response.data || []).map(row => ({ ...row, kind_wsh: kind }))
    } catch (error) {
      errors.push(label + '加载失败，' + errorText(error, '请重试'))
      return issues.value.filter(row => row.kind_wsh === kind)
    }
  }
  const rows = await Promise.all([
    fetchList('ticket', getMyTickets, '历史工单'),
    fetchList('complaint', getMyComplaints, '投诉'),
  ])
  issues.value = rows.flat()
  loadError.value = errors.join('。')
  loading.value = false
  if (!selectedIssue.value && !form.value) applyRoute()
}

function openCreate() {
  form.value = { orders: [], orderId: null, type: 'service', content: '', photos: [], uploading: false, uploadError: '' }
  loadTargets()
}

function closeCreate() {
  if (submitting.value) return
  form.value = null
  if (route.query.orderId) router.replace({ name: 'Tickets' })
}

async function createIssue() {
  if (!canSubmit.value) return
  submitting.value = true
  const draft = form.value
  try {
    const payload = {
      order_id_wsh: draft.orderId,
      target_type_wsh: draft.type,
      content_wsh: draft.content.trim(),
      images_wsh: draft.photos.join(','),
    }
    if (draft.type === 'keeper') payload.target_id_wsh = selectedOrder.value.keeper_id_wsh
    const response = await apiCreateComplaint(payload)
    if (response.code !== 200) throw new Error(response.message || '提交失败')
    issues.value.unshift({ ...response.data, kind_wsh: 'complaint' })
    statusFilter.value = 'all'
    currentPage.value = 1
    appStore.addToast('投诉已提交给平台管理员', 'success')
  } catch (error) {
    appStore.addToast(errorText(error, '提交失败'), 'error')
    return
  } finally {
    submitting.value = false
  }
  if (form.value === draft) closeCreate()
}

function openDetail(issue) {
  selectedIssue.value = issue
  detailMessages.value = []
  retryDetailMessages()
}

function closeDetail() {
  selectedIssue.value = null
  if (route.query.ticketId || route.query.complaintId) router.replace({ name: 'Tickets' })
}

async function retryDetailMessages() {
  const issue = selectedIssue.value
  if (!issue) return
  const request = issue.kind_wsh === 'complaint' ? getComplaintMessages : getTicketMessages
  messagesLoading.value = true
  messagesError.value = ''
  try {
    const r = await request(issue.id_wsh)
    if (r.code !== 200) throw new Error(r.message || '历史留言加载失败')
    if (selectedIssue.value === issue) detailMessages.value = r.data || []
  } catch (error) {
    if (selectedIssue.value === issue) messagesError.value = errorText(error, '历史留言加载失败')
  } finally {
    if (selectedIssue.value === issue) messagesLoading.value = false
  }
}

function formatTime(dt) {
  if (!dt) return ''
  return new Date(dt).toLocaleString()
}

function evidenceOrderNo(complaint) {
  return complaint.evidence_summary_wsh?.order_no_wsh || '#' + complaint.order_id_wsh
}

function statusInfo(issue) {
  return (issue.kind_wsh === 'ticket' ? TicketStatus : ComplaintStatus)[issue.status_wsh]
}
</script>

<style scoped>
.tickets-page { width: 100%; overflow-wrap: anywhere; }
.stack-form .form-group, .issue-card, .issue-detail { min-width: 0; }
.stack-form select, .stack-form input { width: 100%; min-width: 0; }
.stack-form .photo-grid { margin-top: var(--space-2); }
.photo-grid button { display: grid; gap: var(--space-1); color: var(--ref-danger); }
.issue-detail { overflow-wrap: anywhere; }
.field-error { color: var(--ref-danger); }
.toolbar__group { display: flex; flex-wrap: wrap; gap: var(--space-2); }

.stack-form { display: grid; gap: var(--space-4); }
.field-hint { margin-top: var(--space-2); color: var(--ref-muted); font-size: var(--text-xs); line-height: var(--leading-relaxed); }

.issue-list { display: grid; gap: var(--space-3); }
.issue-card {
  display: grid;
  width: 100%;
  gap: var(--space-3);
  color: var(--ref-ink);
  text-align: left;
  transition: border-color var(--transition-fast), background-color var(--transition-fast);
}
.issue-card:hover {
  border-color: color-mix(in srgb, var(--ref-brand) 40%, var(--ref-line));
  background: color-mix(in srgb, var(--ref-cream) 35%, var(--ref-surface));
}
.issue-card__top { display: flex; flex-wrap: wrap; align-items: flex-start; justify-content: space-between; gap: var(--space-3); }
.issue-card__title { display: flex; flex-wrap: wrap; align-items: center; gap: var(--space-2); }
.issue-card__title strong { font-size: var(--text-base); }
.issue-card__meta { color: var(--ref-muted); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }
.issue-card__content {
  color: var(--ref-ink-soft);
  line-height: var(--leading-relaxed);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.issue-card__evidence { color: var(--ref-muted); font-size: var(--text-xs); }
.issue-card__result {
  padding: var(--space-3);
  color: var(--ref-ink-soft);
  background: var(--ref-cream);
  border-radius: var(--radius-control);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}
.issue-card__result strong { margin-right: var(--space-2); color: var(--ref-ink); }
.issue-card__action { color: var(--ref-brand-deep); font-size: var(--text-xs); font-weight: 600; }

.issue-detail { display: grid; gap: var(--space-4); }
.issue-detail__badges { display: flex; flex-wrap: wrap; align-items: center; gap: var(--space-2); }
.issue-detail__time { margin-left: auto; color: var(--ref-muted); font-size: var(--text-xs); }
.detail-text { color: var(--ref-ink-soft); line-height: var(--leading-relaxed); white-space: pre-wrap; }
.photo-grid { display: flex; flex-wrap: wrap; gap: var(--space-2); }
.photo-grid__item { line-height: 0; }
.photo-grid img {
  width: calc(var(--space-16) * 2);
  height: calc(var(--space-16) * 2);
  object-fit: cover;
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
}
.result-box {
  padding: var(--space-3) var(--space-4);
  color: var(--ref-success);
  background: color-mix(in srgb, var(--ref-success) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-success) 24%, var(--ref-line));
  border-radius: var(--radius-control);
  line-height: var(--leading-relaxed);
}
.result-box strong { display: block; margin-bottom: var(--space-1); color: var(--ref-ink); }

.thread { display: grid; gap: var(--space-3); padding-top: var(--space-4); border-top: 1px solid var(--ref-line); }
.thread h3 { color: var(--ref-ink); font-size: var(--text-base); }
.message-list { display: grid; gap: var(--space-3); }
.message { width: min(88%, 34rem); padding: var(--space-3); background: var(--ref-sand); border-radius: var(--radius-control); }
.message.is-mine {
  justify-self: end;
  background: color-mix(in srgb, var(--ref-brand) 9%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-brand) 24%, var(--ref-line));
}
.message header { display: flex; justify-content: space-between; gap: var(--space-3); margin-bottom: var(--space-2); color: var(--ref-muted); font-size: var(--text-xs); }
.message header strong { color: var(--ref-ink-soft); }
.message p { color: var(--ref-ink); line-height: var(--leading-relaxed); white-space: pre-wrap; }

.inline-alert {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line));
  border-radius: var(--radius-control);
}

@media (max-width: 720px) {
  .issue-detail__time { margin-left: 0; }
  .message { width: 100%; }
}
</style>
