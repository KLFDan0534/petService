<template>
  <div class="refunds-page section-stack">
    <PageHeader title="退款申请" :description="summaryText">
      <router-link to="/orders" class="btn btn-secondary">我的订单</router-link>
      <button class="btn btn-primary" type="button" @click="openForm">申请退款</button>
    </PageHeader>

    <section class="stat-grid" aria-label="退款概览">
      <article class="stat-card">
        <p class="stat-value">{{ loading ? '--' : refunds.length }}</p>
        <p class="stat-label">申请总数</p>
      </article>
      <article class="stat-card">
        <p class="stat-value">{{ loading ? '--' : pendingCount }}</p>
        <p class="stat-label">待处理</p>
      </article>
      <article class="stat-card">
        <p class="stat-value">{{ loading ? '--' : completedCount }}</p>
        <p class="stat-label">已到账</p>
      </article>
    </section>

    <section class="section-stack" aria-labelledby="refund-progress-title">
      <header class="section-heading">
        <div>
          <h2 id="refund-progress-title">申请进度</h2>
          <p>审核结果会同步到订单与站内通知。</p>
        </div>
      </header>

      <LoadingSpinner v-if="loading && !refunds.length" text="正在加载退款申请…" />

      <EmptyState v-else-if="loadError && !refunds.length" icon="!" title="退款申请加载失败" :description="loadError">
        <button class="btn btn-primary" type="button" @click="loadRefunds">重新加载</button>
      </EmptyState>

      <EmptyState
        v-else-if="!refunds.length"
        icon="退"
        title="暂无退款申请"
        description="订单需要取消或改期时，先在订单详情确认可退金额，再在这里提交申请。"
      >
        <button class="btn btn-primary" type="button" @click="openForm">申请退款</button>
        <router-link to="/orders" class="btn btn-secondary">查看我的订单</router-link>
      </EmptyState>

      <template v-else>
        <div v-if="loadError" class="inline-alert" role="alert">
          <span>{{ loadError }}</span>
          <button class="btn btn-sm btn-secondary" type="button" @click="loadRefunds">重试</button>
        </div>

        <div class="refund-list">
          <article v-for="r in refunds" :key="r.id_wsh" class="card refund-card">
            <div class="refund-card__head">
              <div class="refund-card__main">
                <p class="refund-card__meta">
                  退款单 #{{ r.id_wsh }}
                  <template v-if="r.order_id_wsh"> · 订单 #{{ r.order_id_wsh }}</template>
                </p>
                <p class="refund-card__amount"><span>¥</span>{{ formatMoney(r.amount_wsh) }}</p>
              </div>
              <div class="refund-card__side">
                <span :class="['badge', statusBadge(r.status_wsh)]">{{ statusLabel(r.status_wsh) }}</span>
                <p class="refund-card__date">{{ formatLocalDate(r.created_at_wsh) }}</p>
              </div>
            </div>

            <div v-if="r.reason_wsh" class="refund-card__reason">
              <p class="refund-card__reason-label">退款原因</p>
              <p class="refund-card__reason-text">{{ r.reason_wsh }}</p>
            </div>

            <ol class="refund-track" :class="{ 'is-failed': r.status_wsh === 'rejected' }">
              <li
                class="refund-track__step"
                :class="{
                  'is-done': ['approved', 'completed'].includes(r.status_wsh),
                  'is-active': r.status_wsh === 'pending',
                }"
              >
                <span class="refund-track__dot">1</span>
                <span class="refund-track__label">提交申请</span>
              </li>
              <li
                class="refund-track__step"
                :class="{
                  'is-done': r.status_wsh === 'completed',
                  'is-active': r.status_wsh === 'approved',
                }"
              >
                <span class="refund-track__dot">2</span>
                <span class="refund-track__label">平台审核</span>
              </li>
              <li class="refund-track__step" :class="{ 'is-active': r.status_wsh === 'completed' }">
                <span class="refund-track__dot">3</span>
                <span class="refund-track__label">退款到账</span>
              </li>
            </ol>

            <div v-if="r.status_wsh === 'rejected'" class="refund-fail">
              <p class="refund-fail__title">该申请未通过审核</p>
              <p>驳回原因：{{ r.reject_reason_wsh || '商家未填写原因' }}</p>
              <p>如有疑问可联系商家客服。</p>
            </div>
          </article>
        </div>
      </template>
    </section>

    <AppDialog
      :visible="showForm"
      title="申请退款"
      description="填写订单号与退款原因，提交后由平台审核。"
      :width="520"
      :show-close="!submitting"
      :close-on-overlay="!submitting"
      @close="closeForm"
    >
      <form id="refund-create-form" class="stack-form" @submit.prevent="submitRefund">
        <div class="form-group">
          <label for="refund-order">订单号</label>
          <input id="refund-order" v-model="form.order_id_wsh" type="number" placeholder="请输入订单号" required>
        </div>
        <div class="form-group">
          <label for="refund-reason">退款原因</label>
          <textarea id="refund-reason" v-model="form.reason_wsh" rows="4" placeholder="请说明退款原因" required />
        </div>
        <p v-if="submitError" class="field-error" role="alert">{{ submitError }}</p>
        <p class="form-note">提交后进入平台审核，通过后金额将退回账户余额。</p>
      </form>
      <template #footer>
        <button class="btn btn-secondary" type="button" :disabled="submitting" @click="closeForm">取消</button>
        <button class="btn btn-primary" type="submit" form="refund-create-form" :disabled="submitting">
          {{ submitting ? '提交中…' : '提交申请' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { getMyRefunds, createRefund } from '@/api/refund'
import { RefundStatus, getStatusBadge, getStatusLabel } from '@/constants/statusMaps'
import { useAppStore } from '@/stores/app'
import { formatLocalDate, formatMoney } from '@/utils/format'

const appStore = useAppStore()
const refunds = ref([])
const loading = ref(true)
const loadError = ref('')
const showForm = ref(false)
const submitting = ref(false)
const submitError = ref('')
const form = reactive({ order_id_wsh: '', reason_wsh: '' })

const pendingCount = computed(() => refunds.value.filter((r) => r.status_wsh === 'pending').length)
const completedCount = computed(() => refunds.value.filter((r) => r.status_wsh === 'completed').length)
const summaryText = computed(() => {
  if (loading.value && !refunds.value.length) return '正在加载你的退款申请…'
  return refunds.value.length
    ? '共 ' + refunds.value.length + ' 笔申请，其中 ' + pendingCount.value + ' 笔待平台审核。'
    : '日期变更、服务未完成或重复支付都可以在这里发起退款，审核通过后金额退回账户余额。'
})

function statusLabel(status) {
  return getStatusLabel(RefundStatus, status)
}

function statusBadge(status) {
  return getStatusBadge(RefundStatus, status)
}

function errorText(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback
}

async function loadRefunds() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await getMyRefunds()
    if (response.code !== 200) throw new Error(response.message || '退款申请加载失败')
    refunds.value = Array.isArray(response.data) ? response.data : []
  } catch (error) {
    loadError.value = errorText(error, '退款申请加载失败')
  } finally {
    loading.value = false
  }
}

function openForm() {
  form.order_id_wsh = ''
  form.reason_wsh = ''
  submitError.value = ''
  showForm.value = true
}

function closeForm() {
  if (!submitting.value) showForm.value = false
}

async function submitRefund() {
  if (submitting.value) return
  submitting.value = true
  submitError.value = ''
  try {
    const response = await createRefund(form)
    if (response.code !== 200) throw new Error(response.message || '提交失败')
    appStore.addToast('退款申请已提交', 'success')
    showForm.value = false
    refunds.value.unshift(response.data)
  } catch (error) {
    // 提交失败时保留弹窗与已填内容，用户可直接重试
    submitError.value = errorText(error, '提交失败')
    appStore.addToast(submitError.value, 'error')
  } finally {
    submitting.value = false
  }
}

onMounted(() => loadRefunds())
</script>

<style scoped>
.refunds-page { width: 100%; }

.section-heading h2 { color: var(--ref-ink); font-size: var(--text-lg); line-height: var(--leading-tight); }
.section-heading p { margin-top: var(--space-1); color: var(--ref-muted); font-size: var(--text-sm); }

.refund-list { display: grid; gap: var(--space-3); }
.refund-card { display: grid; gap: var(--space-3); }
.refund-card__head { display: flex; flex-wrap: wrap; align-items: flex-start; justify-content: space-between; gap: var(--space-3); }
.refund-card__main { min-width: 0; }
.refund-card__meta { color: var(--ref-muted); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }
.refund-card__amount {
  margin-top: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-xl);
  font-weight: 700;
  line-height: var(--leading-tight);
  font-variant-numeric: tabular-nums;
}
.refund-card__amount span { margin-right: var(--space-1); color: var(--ref-muted); font-size: var(--text-sm); }
.refund-card__side { display: flex; flex-wrap: wrap; align-items: center; gap: var(--space-2); }
.refund-card__date { color: var(--ref-muted); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }

.refund-card__reason { padding-top: var(--space-3); border-top: 1px solid var(--ref-line); }
.refund-card__reason-label { color: var(--ref-muted); font-size: var(--text-xs); font-weight: 600; }
.refund-card__reason-text {
  margin-top: var(--space-1);
  color: var(--ref-ink-soft);
  line-height: var(--leading-relaxed);
  overflow-wrap: anywhere;
}

.refund-track {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-4);
  padding-top: var(--space-3);
  border-top: 1px solid var(--ref-line);
  list-style: none;
}
.refund-track__step { display: flex; align-items: center; gap: var(--space-2); color: var(--ref-muted); font-size: var(--text-xs); }
.refund-track__dot {
  display: grid;
  width: var(--space-5);
  height: var(--space-5);
  place-items: center;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-full);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
}
.refund-track__step.is-done .refund-track__dot {
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border-color: var(--ref-brand);
}
.refund-track__step.is-done { color: var(--ref-ink-soft); }
.refund-track__step.is-active .refund-track__dot {
  color: var(--ref-brand-deep);
  border-color: var(--ref-brand);
}
.refund-track__step.is-active { color: var(--ref-ink); font-weight: 600; }
.refund-track.is-failed .refund-track__dot { color: var(--ref-danger); border-color: var(--ref-danger); }

.refund-fail {
  padding: var(--space-3);
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-danger) 24%, var(--ref-line));
  border-radius: var(--radius-control);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}
.refund-fail__title { font-weight: 600; }

.stack-form { display: grid; gap: var(--space-4); }
.form-note { color: var(--ref-muted); font-size: var(--text-xs); line-height: var(--leading-relaxed); }
.field-error { color: var(--ref-danger); font-size: var(--text-xs); }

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

@media (max-width: 600px) {
  .refund-card__head { align-items: flex-start; flex-direction: column; }
}
</style>
