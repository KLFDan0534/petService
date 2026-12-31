<template>
  <div class="merchant-refunds-page">
    <PageHeader
      title="退款处理"
      description="查看用户退款申请与原因。宠物未送达门店的订单由系统直接退款；已送达或服务中的退款由平台管理员审核，你可以提交申诉理由供管理员参考。"
    >
      <button class="btn btn-outline" type="button" :disabled="loading" @click="loadRefunds">
        {{ loading ? '加载中...' : '刷新' }}
      </button>
    </PageHeader>

    <section class="summary-grid" aria-label="退款概览">
      <div class="summary-item">
        <span>全部申请</span>
        <strong>{{ refunds.length }}</strong>
      </div>
      <div class="summary-item">
        <span>待平台审核</span>
        <strong>{{ pendingCount }}</strong>
      </div>
      <div class="summary-item">
        <span>已提交申诉</span>
        <strong>{{ reportedCount }}</strong>
      </div>
      <div class="summary-item">
        <span>已退款完成</span>
        <strong>{{ completedCount }}</strong>
      </div>
    </section>

    <div class="tabs" role="group" aria-label="退款状态">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        type="button"
        class="tab-chip"
        :class="{ 'is-active': activeTab === tab.key }"
        :aria-pressed="activeTab === tab.key"
        @click="activeTab = tab.key"
      >
        <span>{{ tab.label }}</span>
        <span class="tab-count">{{ countByTab(tab.key) }}</span>
      </button>
    </div>

    <LoadingSpinner v-if="loading && !refunds.length" text="正在加载退款申请..." />

    <EmptyState
      v-else-if="error && !refunds.length"
      tone="error"
      icon="!"
      title="退款申请加载失败"
      :description="error"
    >
      <button class="btn btn-primary" type="button" @click="loadRefunds">重新加载</button>
    </EmptyState>

    <EmptyState
      v-else-if="!filteredRefunds.length"
      icon="退"
      title="暂无退款申请"
      description="本店订单出现退款申请后会显示在这里。"
    >
      <button class="btn btn-primary" type="button" @click="loadRefunds">刷新</button>
    </EmptyState>

    <template v-else>
      <div v-if="error" class="inline-alert" role="alert">
        <span>{{ error }}</span>
        <button class="btn btn-sm btn-outline" type="button" @click="loadRefunds">重试</button>
      </div>

      <DataTable :columns="columns" :data="pagedRefunds" row-key="id_wsh">
        <template #default="{ row }">
          <div class="row-actions">
            <button
              v-if="row.status_wsh === 'pending'"
              class="btn btn-sm btn-danger"
              type="button"
              @click="openReject(row)"
            >
              {{ row.merchant_reason_wsh ? '修改申诉理由' : '提交申诉' }}
            </button>
            <button class="btn btn-sm btn-outline" type="button" @click="goOrder(row)">查看订单</button>
          </div>
        </template>
      </DataTable>

      <PaginationBar
        :page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="pageSizes"
        label="退款申请分页"
        @update:page="setPage"
        @update:page-size="setPageSize"
      />
    </template>

    <AppDialog
      :visible="!!rejecting"
      :title="rejecting?.merchant_reason_wsh ? '修改申诉理由' : '提交申诉理由'"
      description="申诉理由会上报给平台管理员，由管理员审核退款申请时查看；最终是否退款以平台审核结果为准。"
      :width="560"
      :show-close="!submitting"
      :close-on-overlay="!submitting"
      :close-on-esc="!submitting"
      @close="closeReject"
    >
      <template v-if="rejecting">
        <dl class="rf-facts">
          <div class="rf-fact">
            <dt>退款单</dt>
            <dd>#{{ rejecting.id_wsh }}</dd>
          </div>
          <div class="rf-fact">
            <dt>订单号</dt>
            <dd class="rf-fact-mono">{{ rejecting.order_no_wsh || '—' }}</dd>
          </div>
          <div class="rf-fact">
            <dt>退款金额</dt>
            <dd class="rf-fact-money">¥{{ formatMoney(rejecting.amount_wsh) }}</dd>
          </div>
          <div class="rf-fact">
            <dt>当前订单状态</dt>
            <dd>
              <span :class="['badge', getStatusBadge(OrderStatus, rejecting.order_status_wsh)]">
                {{ getStatusLabel(OrderStatus, rejecting.order_status_wsh) }}
              </span>
            </dd>
          </div>
          <div class="rf-fact">
            <dt>退款前订单状态</dt>
            <dd>{{ getStatusLabel(OrderStatus, rejecting.order_status_before_refund_wsh) }}</dd>
          </div>
          <div class="rf-fact">
            <dt>当前退款状态</dt>
            <dd>
              <span :class="['badge', getStatusBadge(RefundStatus, rejecting.status_wsh)]">
                {{ getStatusLabel(RefundStatus, rejecting.status_wsh) }}
              </span>
            </dd>
          </div>
          <div class="rf-fact rf-fact--wide">
            <dt>用户退款原因</dt>
            <dd>{{ rejecting.reason_wsh || '用户未填写原因' }}</dd>
          </div>
        </dl>

        <div class="rf-field">
          <label class="rf-field-label" for="merchant-reject-reason">申诉理由<span class="rf-req">*</span></label>
          <textarea
            id="merchant-reject-reason"
            v-model="rejectReason"
            class="rf-textarea"
            rows="4"
            maxlength="500"
            placeholder="例如：宠物已到店并完成交接，已产生实际照护服务，无法全额退款"
          />
          <p class="rf-count">{{ rejectReason.length }}/500</p>
          <p class="rf-hint">请写明本店对该退款申请的事实说明与依据，方便平台管理员审核判断。</p>
        </div>
      </template>

      <template #footer>
        <button class="btn btn-sm btn-outline" type="button" :disabled="submitting" @click="closeReject">取消</button>
        <button
          class="btn btn-sm btn-danger"
          type="button"
          :disabled="submitting || !canSubmitReject"
          @click="submitReject"
        >{{ submitting ? '提交中…' : '提交申诉' }}</button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAppStore } from '@/stores/app'
import PageHeader from '@/components/common/PageHeader.vue'
import DataTable from '@/components/common/DataTable.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'
import { getMerchantRefunds, submitMerchantRejectReason } from '@/api/refund'
import {
  OrderStatus,
  RefundStatus,
  getStatusBadge,
  getStatusLabel,
  makeStatusBadge,
} from '@/constants/statusMaps'
import { formatDateTime, formatMoney } from '@/utils/format'

const router = useRouter()
const appStore = useAppStore()

const refunds = ref([])
const loading = ref(true)
const error = ref('')
const activeTab = ref('all')
const rejecting = ref(null)
const rejectReason = ref('')
const submitting = ref(false)

const tabs = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待审核' },
  { key: 'completed', label: '已完成' },
  { key: 'rejected', label: '已拒绝' },
]

const filteredRefunds = computed(() => {
  if (activeTab.value === 'all') return refunds.value
  return refunds.value.filter((item) => item.status_wsh === activeTab.value)
})

const {
  currentPage,
  pageSize,
  pageSizes,
  total,
  paged: pagedRefunds,
  setPage,
  setPageSize,
} = usePagination(filteredRefunds)

watch(activeTab, () => setPage(1))

const pendingCount = computed(() => refunds.value.filter((item) => item.status_wsh === 'pending').length)
const reportedCount = computed(() => refunds.value.filter(
  (item) => item.status_wsh === 'pending' && item.merchant_reason_wsh,
).length)
const completedCount = computed(() => refunds.value.filter((item) => item.status_wsh === 'completed').length)

function countByTab(key) {
  if (key === 'all') return refunds.value.length
  return refunds.value.filter((item) => item.status_wsh === key).length
}

const columns = [
  { label: '退款单', key: 'id_wsh' },
  { label: '订单号', key: 'order_no_wsh' },
  { label: '金额', key: 'amount_text_wsh' },
  { label: '用户退款原因', key: 'reason_wsh' },
  { label: '当前订单状态', key: 'order_status_badge_wsh' },
  { label: '退款状态', key: 'status_badge_wsh' },
  { label: '商家申诉理由', key: 'merchant_reason_text_wsh' },
  { label: '申请时间', key: 'created_text_wsh' },
]

const canSubmitReject = computed(() => rejectReason.value.trim().length >= 2)

function decorate(row) {
  return {
    ...row,
    amount_text_wsh: `¥${formatMoney(row.amount_wsh)}`,
    order_status_badge_wsh: makeStatusBadge(OrderStatus, row.order_status_wsh),
    status_badge_wsh: makeStatusBadge(RefundStatus, row.status_wsh),
    merchant_reason_text_wsh: row.merchant_reason_wsh || '未提交',
    created_text_wsh: formatDateTime(row.created_at_wsh, { fallback: '—', format: 'compact' }),
  }
}

function errorText(err, fallback) {
  return err?.response?.data?.message || err?.message || fallback
}

async function loadRefunds() {
  loading.value = true
  error.value = ''
  try {
    const response = await getMerchantRefunds()
    if (response.code !== 200) throw new Error(response.message || '退款申请加载失败')
    const list = Array.isArray(response.data) ? response.data : []
    refunds.value = list.map(decorate)
  } catch (err) {
    error.value = errorText(err, '退款申请加载失败')
  } finally {
    loading.value = false
  }
}

function openReject(row) {
  if (submitting.value) return
  rejecting.value = row
  rejectReason.value = row.merchant_reason_wsh || ''
}

function closeReject() {
  if (submitting.value) return
  rejecting.value = null
  rejectReason.value = ''
}

async function submitReject() {
  if (submitting.value || !rejecting.value || !canSubmitReject.value) return
  submitting.value = true
  try {
    const response = await submitMerchantRejectReason(rejecting.value.id_wsh, rejectReason.value.trim())
    if (response.code !== 200) throw new Error(response.message || '提交失败')
    appStore.addToast('申诉理由已提交，等待平台管理员审核', 'success')
    rejecting.value = null
    rejectReason.value = ''
    await loadRefunds()
  } catch (err) {
    appStore.addToast(errorText(err, '提交失败'), 'error')
  } finally {
    submitting.value = false
  }
}

function goOrder(row) {
  if (!row?.order_id_wsh) return
  router.push({ name: 'OrderDetail', params: { id: row.order_id_wsh } })
}

onMounted(loadRefunds)
</script>

<style scoped>
.merchant-refunds-page {
  display: grid;
  gap: var(--space-3);
  width: 100%;
  max-width: 100%;
  min-width: 0;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
  min-width: 0;
}

.summary-item {
  min-width: 0;
  padding: var(--space-3) var(--space-4);
  background: var(--ref-surface);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble);
}

.summary-item span {
  display: block;
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}

.summary-item strong {
  display: block;
  margin-top: var(--space-1);
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-price);
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

.tabs {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  width: 100%;
  min-width: 0;
}

.tab-chip {
  display: inline-flex;
  height: var(--control-height);
  align-items: center;
  gap: var(--space-1);
  padding: 0 var(--space-3);
  color: var(--ref-ink-soft);
  background: transparent;
  border: 2px solid transparent;
  border-radius: var(--radius-wobble-sm);
  font-size: var(--text-body);
  white-space: nowrap;
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast);
}

.tab-chip:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

.tab-chip.is-active {
  color: var(--on-tint);
  background: var(--tint-sun);
  border-color: var(--ink-outline);
  font-weight: 700;
}

.tab-count {
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: var(--radius-full);
  background: rgba(0, 0, 0, 0.08);
  font-size: 12px;
  line-height: 20px;
}

.tab-chip.is-active .tab-count {
  background: rgba(36, 28, 20, 0.14);
}

.row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  justify-content: flex-end;
}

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

.rf-facts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 16px;
  margin: 0;
  padding: 14px 16px;
  border: 1px solid var(--ref-line);
  border-radius: 12px;
  background: var(--ref-cream);
}

.rf-fact {
  min-width: 0;
}

.rf-fact--wide {
  grid-column: 1 / -1;
}

.rf-fact dt {
  margin: 0;
  font-size: 12px;
  color: var(--ref-muted);
}

.rf-fact dd {
  margin: 4px 0 0;
  font-size: 13px;
  line-height: 1.5;
  color: var(--ref-ink);
  overflow-wrap: anywhere;
}

.rf-fact-mono {
  font-family: var(--ref-font-mono);
  font-size: 12px;
}

.rf-fact-money {
  font-family: var(--ref-font-display);
  font-size: 18px;
  font-weight: 500;
  color: var(--ref-brand-deep);
  font-variant-numeric: tabular-nums;
}

.rf-field {
  margin: 16px 0 0;
}

.rf-field-label {
  display: block;
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 500;
  color: var(--ref-ink);
}

.rf-req {
  margin-left: 3px;
  color: var(--ref-danger);
}

.rf-textarea {
  width: 100%;
  min-height: 96px;
  padding: 10px 12px;
  resize: vertical;
  border: 1px solid var(--ref-line);
  border-radius: 12px;
  background: var(--ref-surface);
  color: var(--ref-ink);
  font-family: inherit;
  font-size: 13px;
  line-height: 1.6;
  outline: none;
  transition: border-color 150ms ease;
}

.rf-textarea::placeholder {
  color: color-mix(in srgb, var(--ref-muted) 80%, transparent);
}

.rf-textarea:focus {
  border-color: color-mix(in srgb, var(--ref-ink) 40%, transparent);
}

.rf-count {
  margin: 4px 0 0;
  text-align: right;
  font-size: 12px;
  color: var(--ref-muted);
  font-variant-numeric: tabular-nums;
}

.rf-hint {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--ref-muted);
}

@media (max-width: 760px) {
  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .rf-facts {
    grid-template-columns: 1fr;
  }

  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
