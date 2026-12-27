<template>
  <div class="complaints-page section-stack">
    <PageHeader title="我的投诉" :description="summaryText">
      <button class="btn btn-secondary" type="button" @click="showReportForm = !showReportForm">举报对象</button>
      <button class="btn btn-primary" type="button" @click="openComplaintForm">发起投诉</button>
    </PageHeader>

    <section v-if="routeOrderId" class="linked-order" aria-label="当前关联订单">
      <div>
        <p class="linked-order__label">当前关联订单</p>
        <strong>{{ route.query.orderNo || ('#' + routeOrderId) }}</strong>
      </div>
      <router-link class="btn btn-secondary btn-sm" :to="{ name: 'OrderDetail', params: { id: routeOrderId } }">
        查看订单
      </router-link>
    </section>

    <section v-if="showReportForm" class="card report-panel" aria-label="举报对象">
      <header class="panel-heading">
        <h2>举报对象</h2>
        <p>选择要举报的订单、商家或寄养师，平台管理员将进行审核。</p>
      </header>
      <form class="stack-form" @submit.prevent="submitReport">
        <div class="form-group">
          <label for="cp-report-target">举报对象</label>
          <select id="cp-report-target" v-model="reportForm.targetKey" required @change="onReportTargetChange">
            <option value="" disabled>请选择要举报的对象</option>
            <optgroup label="我的订单">
              <option v-for="o in targets.orders_wsh || []" :key="'o' + o.id_wsh" :value="'order:' + o.id_wsh">
                {{ o.order_no_wsh || ('订单 #' + o.id_wsh) }} · {{ o.merchant_name_wsh || '商家' }}
              </option>
            </optgroup>
            <optgroup label="我消费的商家">
              <option v-for="m in targets.merchants_wsh || []" :key="'m' + m.id_wsh" :value="'merchant:' + m.id_wsh">
                {{ m.name_wsh }}（{{ m.order_count_wsh }} 单）
              </option>
            </optgroup>
            <optgroup label="服务我的寄养师">
              <option v-for="k in targets.keepers_wsh || []" :key="'k' + k.id_wsh" :value="'keeper:' + k.id_wsh">
                {{ k.name_wsh }} · {{ k.merchant_name_wsh || '寄养师' }}
              </option>
            </optgroup>
          </select>
          <p v-if="targetsLoading" class="field-hint">正在加载可选对象…</p>
        </div>
        <div v-if="reportForm.targetLabel" class="form-group">
          <label for="cp-report-label">举报目标</label>
          <input id="cp-report-label" :value="reportForm.targetLabel" disabled>
        </div>
        <div class="form-group">
          <label for="cp-report-reason">原因</label>
          <textarea id="cp-report-reason" v-model="reportForm.reason_wsh" rows="3" required placeholder="请描述违规原因" />
        </div>
        <div class="form-actions">
          <button class="btn btn-secondary" type="button" @click="showReportForm = false">取消</button>
          <button class="btn btn-primary" type="submit" :disabled="reportSubmitting">
            {{ reportSubmitting ? '提交中…' : '提交举报' }}
          </button>
        </div>
      </form>
    </section>

    <section class="section-stack" aria-label="投诉记录">
      <div class="toolbar">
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
          >{{ tab.label }} {{ statusCounts[tab.key] }}</button>
        </div>
      </div>

      <LoadingSpinner v-if="loading && !complaints.length" text="正在加载投诉记录…" />

      <EmptyState v-else-if="loadError && !complaints.length" icon="!" title="投诉记录加载失败" :description="loadError">
        <button class="btn btn-primary" type="button" @click="loadComplaints">重新加载</button>
      </EmptyState>

      <EmptyState
        v-else-if="!complaints.length"
        icon="诉"
        title="还没有投诉记录"
        description="如果服务没达到预期，可以在这里发起投诉，由平台介入核查。"
      >
        <button class="btn btn-primary" type="button" @click="openComplaintForm">发起投诉</button>
      </EmptyState>

      <EmptyState
        v-else-if="!filteredComplaints.length"
        icon="诉"
        title="该状态下暂无投诉"
        description="换一个状态看看其他记录。"
      >
        <button class="btn btn-secondary" type="button" @click="statusFilter = 'all'">查看全部</button>
      </EmptyState>

      <template v-else>
        <div v-if="loadError" class="inline-alert" role="alert">
          <span>{{ loadError }}</span>
          <button class="btn btn-sm btn-secondary" type="button" @click="loadComplaints">重试</button>
        </div>
        <div class="complaint-list">
          <button v-for="c in filteredComplaints" :key="c.id_wsh" type="button" class="card complaint-card" @click="openDetail(c)">
            <span class="complaint-card__top">
              <span class="complaint-card__title">
                <strong>{{ c.title_wsh }}</strong>
                <span :class="['badge', statusBadge(c.status_wsh)]">{{ statusLabel(c.status_wsh) }}</span>
              </span>
              <span class="complaint-card__meta">
                #{{ c.id_wsh ?? '-' }} · {{ formatTime(c.created_at_wsh) }}
                <template v-if="c.order_id_wsh"> · 订单 {{ evidenceOrderNo(c) }}</template>
              </span>
            </span>

            <span v-if="c.order_no_wsh || c.merchant_name_wsh || c.keeper_name_wsh" class="complaint-card__tags">
              <span v-if="c.order_no_wsh" class="badge">{{ c.order_no_wsh }}</span>
              <span v-if="c.merchant_name_wsh" class="badge">{{ c.merchant_name_wsh }}</span>
              <span v-if="c.keeper_name_wsh" class="badge">照护师 · {{ c.keeper_name_wsh }}</span>
            </span>

            <span v-if="c.content_wsh" class="complaint-card__content">{{ c.content_wsh }}</span>

            <span v-if="c.evidence_summary_wsh" class="complaint-card__evidence">
              聊天 {{ c.evidence_summary_wsh.chat_message_count_wsh || 0 }} 条
              · 照护记录 {{ c.evidence_summary_wsh.care_record_count_wsh || 0 }} 条
            </span>

            <span v-if="c.result_wsh" class="complaint-card__result">
              <strong>平台结论</strong>{{ c.result_wsh }}
            </span>

            <span class="complaint-card__action">查看处理进展 →</span>
          </button>
        </div>
      </template>
    </section>

    <AppDialog
      :visible="!!selectedComplaint"
      :title="selectedComplaint?.title_wsh || '投诉详情'"
      :width="680"
      @close="closeDetail"
    >
      <div v-if="selectedComplaint" class="complaint-detail">
        <div class="complaint-detail__badges">
          <span :class="['badge', statusBadge(selectedComplaint.status_wsh)]">{{ statusLabel(selectedComplaint.status_wsh) }}</span>
          <span class="complaint-detail__time">{{ formatTime(selectedComplaint.created_at_wsh) }}</span>
        </div>

        <p class="detail-text">{{ selectedComplaint.content_wsh }}</p>

        <div v-if="parseImages(selectedComplaint.images_wsh).length" class="photo-grid">
          <a
            v-for="(url, index) in parseImages(selectedComplaint.images_wsh)"
            :key="url"
            :href="url"
            target="_blank"
            rel="noreferrer"
            class="photo-grid__item"
          >
            <img :src="url" :alt="'投诉照片 ' + (index + 1)" loading="lazy">
          </a>
        </div>

        <p v-if="selectedComplaint.result_wsh" class="result-box">
          <strong>处理意见</strong>{{ selectedComplaint.result_wsh }}
        </p>

        <section class="thread" aria-labelledby="complaint-thread-title">
          <h3 id="complaint-thread-title">沟通记录</h3>
          <LoadingSpinner v-if="messagesLoading" text="正在加载沟通记录…" />
          <div v-else-if="messagesError" class="inline-alert" role="alert">
            <span>{{ messagesError }}</span>
            <button class="btn btn-sm btn-secondary" type="button" @click="retryDetailMessages">重试</button>
          </div>
          <p v-else-if="!detailMessages.length" class="muted-text">暂无消息，可在下方留言。</p>
          <div v-else class="message-list">
            <article
              v-for="m in detailMessages"
              :key="m.id_wsh"
              class="message"
              :class="{ 'is-mine': m.from_user_id_wsh === currentUserId }"
            >
              <header>
                <strong>{{ m.from_user_name_wsh || '客服' }}</strong>
                <time>{{ formatTime(m.created_at_wsh) }}</time>
              </header>
              <p>{{ m.content_wsh }}</p>
            </article>
          </div>
        </section>

        <div class="form-group">
          <label for="cp-reply">回复客服</label>
          <textarea id="cp-reply" v-model="replyContent" rows="2" maxlength="1000" placeholder="回复客服…" />
        </div>
      </div>
      <template #footer>
        <button class="btn btn-secondary" type="button" @click="closeDetail">关闭</button>
        <button class="btn btn-primary" type="button" :disabled="!replyContent.trim() || replySubmitting" @click="sendReply">
          {{ replySubmitting ? '发送中…' : '发送' }}
        </button>
      </template>
    </AppDialog>

    <AppDialog
      :visible="showForm"
      title="提交投诉"
      description="说明投诉对象与问题经过，平台会介入核查。"
      :width="560"
      :show-close="!submitting"
      :close-on-overlay="!submitting"
      @close="closeComplaintForm"
    >
      <form id="cp-create-form" class="stack-form" @submit.prevent="createComplaint">
        <div class="form-group">
          <label for="cp-target">投诉对象</label>
          <select id="cp-target" v-model="form.targetKey" required @change="syncFromTargetKey">
            <option value="" disabled>请选择要投诉的对象</option>
            <optgroup label="我的订单">
              <option v-for="o in targets.orders_wsh || []" :key="'o' + o.id_wsh" :value="'order:' + o.id_wsh">
                {{ o.order_no_wsh || ('订单 #' + o.id_wsh) }} · {{ o.merchant_name_wsh || '商家' }}（{{ orderStatusLabel(o.status_wsh) }}）
              </option>
            </optgroup>
            <optgroup label="我消费的商家">
              <option v-for="m in targets.merchants_wsh || []" :key="'m' + m.id_wsh" :value="'merchant:' + m.id_wsh">
                {{ m.name_wsh }}（{{ m.order_count_wsh }} 单）
              </option>
            </optgroup>
            <optgroup label="服务我的寄养师">
              <option v-for="k in targets.keepers_wsh || []" :key="'k' + k.id_wsh" :value="'keeper:' + k.id_wsh">
                {{ k.name_wsh }} · {{ k.merchant_name_wsh || '寄养师' }}
              </option>
            </optgroup>
          </select>
          <p v-if="targetsLoading" class="field-hint">正在加载可选对象…</p>
          <p v-else-if="targetEmpty" class="field-hint">暂无可投诉的订单或商家，可在完成一次服务后进行反馈。</p>
        </div>

        <div v-if="form.order_id_wsh" class="linked-order__summary">
          <span>关联订单</span>
          <strong>{{ route.query.orderNo || ('#' + form.order_id_wsh) }}</strong>
        </div>

        <div class="form-group">
          <label for="cp-title">标题</label>
          <input id="cp-title" v-model="form.title_wsh" required maxlength="100" placeholder="一句话概括问题">
        </div>

        <div class="form-group">
          <label for="cp-content">问题描述</label>
          <textarea id="cp-content" v-model="form.content_wsh" rows="4" required maxlength="2000" placeholder="请描述发生了什么、您的诉求" />
        </div>
      </form>
      <template #footer>
        <button class="btn btn-secondary" type="button" :disabled="submitting" @click="closeComplaintForm">取消</button>
        <button class="btn btn-primary" type="submit" form="cp-create-form" :disabled="submitting">
          {{ submitting ? '提交中…' : '提交' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { parseImages } from '@/utils/media'
import { getMyComplaints, createComplaint as apiCreateComplaint, getComplaintTargets, getComplaintMessages, sendComplaintMessage } from '@/api/complaint'
import { createReview } from '@/api/rating'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { ComplaintStatus, OrderStatus } from '@/constants/statusMaps'

const route = useRoute()
const appStore = useAppStore()
const authStore = useAuthStore()

const complaints = ref([])
const loading = ref(true)
const loadError = ref('')
const submitting = ref(false)
const reportSubmitting = ref(false)
const showForm = ref(false)
const showReportForm = ref(false)
const targets = ref({ orders_wsh: [], merchants_wsh: [], keepers_wsh: [] })
const targetsLoading = ref(true)
const form = reactive(defaultComplaintForm())
const reportForm = reactive({ targetKey: '', targetLabel: '', reason_wsh: '' })
const selectedComplaint = ref(null)
const detailMessages = ref([])
const messagesLoading = ref(false)
const messagesError = ref('')
const replyContent = ref('')
const replySubmitting = ref(false)
const currentUserId = computed(() => authStore.user?.id_wsh || null)

const routeOrderId = computed(() => (route.query.orderId ? Number(route.query.orderId) : null))
const targetEmpty = computed(() => {
  const t = targets.value
  return !(t.orders_wsh?.length || t.merchants_wsh?.length || t.keepers_wsh?.length)
})
const openCount = computed(() => complaints.value.filter((c) => c.status_wsh === 'pending' || c.status_wsh === 'processing').length)
const summaryText = computed(() => {
  if (loading.value && !complaints.value.length) return '正在加载你的投诉记录…'
  return complaints.value.length
    ? '共 ' + complaints.value.length + ' 条投诉，其中 ' + openCount.value + ' 条仍在处理中。'
    : '投诉会由平台直接介入核查，门店无法自行关闭你的投诉。'
})

const statusFilter = ref('all')
const statusTabs = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待处理' },
  { key: 'processing', label: '受理中' },
  { key: 'resolved', label: '已处理' },
  { key: 'rejected', label: '已驳回' },
]
const statusCounts = computed(() => {
  const all = complaints.value
  return {
    all: all.length,
    pending: all.filter((c) => c.status_wsh === 'pending').length,
    processing: all.filter((c) => c.status_wsh === 'processing').length,
    resolved: all.filter((c) => c.status_wsh === 'resolved').length,
    rejected: all.filter((c) => c.status_wsh === 'rejected').length,
  }
})
const filteredComplaints = computed(() => {
  if (statusFilter.value === 'all') return complaints.value
  return complaints.value.filter((c) => c.status_wsh === statusFilter.value)
})

onMounted(async () => {
  await loadTargets()
  applyRouteContext()
  await loadComplaints()
})

watch(() => route.query, () => {
  applyRouteContext()
}, { deep: true })

function errorText(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback
}

async function loadTargets() {
  targetsLoading.value = true
  try {
    const r = await getComplaintTargets()
    if (r.code === 200) {
      targets.value = {
        orders_wsh: r.data?.orders_wsh || [],
        merchants_wsh: r.data?.merchants_wsh || [],
        keepers_wsh: r.data?.keepers_wsh || [],
      }
      syncFromTargetKey()
    }
  } catch (e) {
    targets.value = { orders_wsh: [], merchants_wsh: [], keepers_wsh: [] }
  } finally {
    targetsLoading.value = false
  }
}

async function loadComplaints() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await getMyComplaints()
    if (response.code !== 200) throw new Error(response.message || '投诉记录加载失败')
    complaints.value = response.data || []
  } catch (error) {
    loadError.value = errorText(error, '投诉记录加载失败')
  } finally {
    loading.value = false
  }
}

function defaultComplaintForm() {
  return {
    order_id_wsh: null,
    merchant_id_wsh: null,
    target_id_wsh: null,
    target_type_wsh: 'keeper',
    targetKey: '',
    title_wsh: '',
    content_wsh: '',
  }
}

function applyRouteContext() {
  if (!routeOrderId.value) return
  form.order_id_wsh = routeOrderId.value
  form.targetKey = 'order:' + routeOrderId.value
  form.target_type_wsh = route.query.targetType === 'merchant' ? 'merchant' : 'keeper'
  if (!form.title_wsh) {
    form.title_wsh = '订单' + (route.query.orderNo ? ' ' + route.query.orderNo : '') + '服务问题'
  }
  syncFromTargetKey()
}

function openComplaintForm() {
  Object.assign(form, defaultComplaintForm())
  applyRouteContext()
  showForm.value = true
}

function closeComplaintForm() {
  showForm.value = false
}

function syncFromTargetKey() {
  if (!form.targetKey) {
    form.order_id_wsh = null
    form.merchant_id_wsh = null
    form.target_id_wsh = null
    form.target_type_wsh = 'merchant'
    return
  }
  const [type, idStr] = form.targetKey.split(':')
  const id = Number(idStr)
  if (type === 'order') {
    const o = (targets.value.orders_wsh || []).find((x) => x.id_wsh === id)
    form.order_id_wsh = id
    form.merchant_id_wsh = o?.merchant_id_wsh ?? null
    if (o?.keeper_id_wsh) {
      form.target_id_wsh = o.keeper_id_wsh
      form.target_type_wsh = 'keeper'
    } else {
      form.target_id_wsh = o?.merchant_id_wsh ?? null
      form.target_type_wsh = 'merchant'
    }
  } else if (type === 'merchant') {
    const m = (targets.value.merchants_wsh || []).find((x) => x.id_wsh === id)
    form.order_id_wsh = null
    form.merchant_id_wsh = id
    form.target_id_wsh = id
    form.target_type_wsh = 'merchant'
  } else if (type === 'keeper') {
    const k = (targets.value.keepers_wsh || []).find((x) => x.id_wsh === id)
    form.order_id_wsh = null
    form.merchant_id_wsh = k?.merchant_id_wsh ?? null
    form.target_id_wsh = id
    form.target_type_wsh = 'keeper'
  }
}

function onReportTargetChange() {
  const [type, idStr] = reportForm.targetKey.split(':')
  const id = Number(idStr)
  if (type === 'order') {
    const o = (targets.value.orders_wsh || []).find((x) => x.id_wsh === id)
    reportForm.targetLabel = o ? (o.order_no_wsh || ('订单 #' + o.id_wsh)) + ' · ' + (o.merchant_name_wsh || '商家') : ''
  } else if (type === 'merchant') {
    const m = (targets.value.merchants_wsh || []).find((x) => x.id_wsh === id)
    reportForm.targetLabel = m ? '商家 · ' + m.name_wsh : ''
  } else if (type === 'keeper') {
    const k = (targets.value.keepers_wsh || []).find((x) => x.id_wsh === id)
    reportForm.targetLabel = k ? '寄养师 · ' + k.name_wsh : ''
  }
}

async function createComplaint() {
  if (submitting.value) return
  submitting.value = true
  try {
    const payload = {
      title_wsh: form.title_wsh,
      content_wsh: form.content_wsh,
      order_id_wsh: form.order_id_wsh || undefined,
      merchant_id_wsh: form.merchant_id_wsh || undefined,
      target_id_wsh: form.target_id_wsh || undefined,
      target_type_wsh: form.target_type_wsh,
    }
    const response = await apiCreateComplaint(payload)
    if (response.code !== 200) throw new Error(response.message || '提交失败')
    appStore.addToast('提交成功', 'success')
    showForm.value = false
    Object.assign(form, defaultComplaintForm())
    applyRouteContext()
    await loadComplaints()
  } catch (error) {
    appStore.addToast(errorText(error, '提交失败'), 'error')
  } finally {
    submitting.value = false
  }
}

async function submitReport() {
  if (!reportForm.targetKey || reportSubmitting.value) return
  reportSubmitting.value = true
  try {
    const [type, idStr] = reportForm.targetKey.split(':')
    const response = await createReview({
      target_type_wsh: type,
      target_id_wsh: Number(idStr),
      reason_wsh: reportForm.reason_wsh,
    })
    if (response.code !== 200) throw new Error(response.message || '举报失败')
    appStore.addToast('举报成功', 'success')
    showReportForm.value = false
    Object.assign(reportForm, { targetKey: '', targetLabel: '', reason_wsh: '' })
  } catch (error) {
    appStore.addToast(errorText(error, '举报失败'), 'error')
  } finally {
    reportSubmitting.value = false
  }
}

async function openDetail(c) {
  selectedComplaint.value = c
  detailMessages.value = []
  messagesError.value = ''
  replyContent.value = ''
  messagesLoading.value = true
  try {
    const r = await getComplaintMessages(c.id_wsh)
    if (r.code !== 200) throw new Error(r.message || '沟通记录加载失败')
    detailMessages.value = r.data || []
  } catch (error) {
    messagesError.value = errorText(error, '沟通记录加载失败')
  } finally {
    messagesLoading.value = false
  }
}

function closeDetail() {
  selectedComplaint.value = null
  detailMessages.value = []
  messagesError.value = ''
  replyContent.value = ''
}

function retryDetailMessages() {
  if (selectedComplaint.value) openDetail(selectedComplaint.value)
}

async function sendReply() {
  if (!replyContent.value.trim() || replySubmitting.value) return
  replySubmitting.value = true
  try {
    const r = await sendComplaintMessage(selectedComplaint.value.id_wsh, replyContent.value.trim())
    if (r.code !== 200) throw new Error(r.message || '发送失败')
    detailMessages.value.push(r.data)
    replyContent.value = ''
  } catch (error) {
    appStore.addToast(errorText(error, '发送失败'), 'error')
  } finally {
    replySubmitting.value = false
  }
}

function formatTime(dt) {
  if (!dt) return ''
  return new Date(dt).toLocaleString()
}

function evidenceOrderNo(complaint) {
  return complaint.evidence_summary_wsh?.order_no_wsh || '#' + complaint.order_id_wsh
}

function statusLabel(status) {
  return ComplaintStatus[status]?.label || status || '-'
}

function statusBadge(status) {
  return ComplaintStatus[status]?.badge || 'badge-info'
}

function orderStatusLabel(status) {
  return OrderStatus[status]?.label || status || ''
}
</script>

<style scoped>
.complaints-page { width: 100%; }

.linked-order {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-4);
  background: color-mix(in srgb, var(--ref-brand) 6%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-brand) 28%, var(--ref-line));
  border-radius: var(--radius-card);
}
.linked-order__label { color: var(--ref-muted); font-size: var(--text-xs); font-weight: 600; }
.linked-order strong { color: var(--ref-ink); font-size: var(--text-base); font-variant-numeric: tabular-nums; }
.linked-order__summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  background: var(--ref-sand);
  border-radius: var(--radius-control);
  font-size: var(--text-sm);
}
.linked-order__summary span { color: var(--ref-muted); }

.report-panel { display: grid; gap: var(--space-4); }
.panel-heading h2 { color: var(--ref-ink); font-size: var(--text-lg); line-height: var(--leading-tight); }
.panel-heading p { margin-top: var(--space-1); color: var(--ref-muted); font-size: var(--text-sm); }
.stack-form { display: grid; gap: var(--space-4); }
.form-actions { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: var(--space-2); }
.field-hint { margin-top: var(--space-2); color: var(--ref-muted); font-size: var(--text-xs); line-height: var(--leading-relaxed); }

.complaint-list { display: grid; gap: var(--space-3); }
.complaint-card {
  display: grid;
  width: 100%;
  gap: var(--space-3);
  color: var(--ref-ink);
  text-align: left;
  transition: border-color var(--transition-fast), background-color var(--transition-fast);
}
.complaint-card:hover {
  border-color: color-mix(in srgb, var(--ref-brand) 40%, var(--ref-line));
  background: color-mix(in srgb, var(--ref-cream) 35%, var(--ref-surface));
}
.complaint-card__top { display: flex; flex-wrap: wrap; align-items: flex-start; justify-content: space-between; gap: var(--space-3); }
.complaint-card__title { display: flex; flex-wrap: wrap; align-items: center; gap: var(--space-2); }
.complaint-card__title strong { font-size: var(--text-base); }
.complaint-card__meta { color: var(--ref-muted); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }
.complaint-card__tags { display: flex; flex-wrap: wrap; gap: var(--space-2); }
.complaint-card__content {
  color: var(--ref-ink-soft);
  line-height: var(--leading-relaxed);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.complaint-card__evidence { color: var(--ref-muted); font-size: var(--text-xs); }
.complaint-card__result {
  padding: var(--space-3);
  color: var(--ref-ink-soft);
  background: var(--ref-cream);
  border-radius: var(--radius-control);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}
.complaint-card__result strong { margin-right: var(--space-2); color: var(--ref-ink); }
.complaint-card__action { color: var(--ref-brand-deep); font-size: var(--text-xs); font-weight: 600; }

.complaint-detail { display: grid; gap: var(--space-4); }
.complaint-detail__badges { display: flex; flex-wrap: wrap; align-items: center; gap: var(--space-2); }
.complaint-detail__time { margin-left: auto; color: var(--ref-muted); font-size: var(--text-xs); }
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
.muted-text { color: var(--ref-muted); }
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
  .complaint-detail__time { margin-left: 0; }
  .message { width: 100%; }
}
</style>
