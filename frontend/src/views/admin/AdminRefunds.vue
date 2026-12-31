<template>
  <div class="page-shell">
    <PageHeader title="退款审核" description="审核用户退款申请，核对当前订单状态与商家提交的申诉理由；点击通过后需二次确认，确认即立即完成退款。" />
    <DataTable :columns="columns" :data="refunds" :loading="loading">
      <template #default="{ row }">
        <div style="display:flex;gap:4px;flex-wrap:wrap">
          <button
            v-if="row.status_wsh === 'pending' || row.status_wsh === 'approved'"
            class="btn btn-sm btn-success"
            :disabled="acting"
            @click="askConfirm('approve', row)"
          >通过</button>
          <button v-if="row.status_wsh === 'pending'" class="btn btn-sm btn-danger" @click="askConfirm('reject', row)">拒绝</button>
        </div>
      </template>
    </DataTable>

    <PaginationBar
      v-model:page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      :loading="loading"
      label="退款审核分页"
      @update:page="loadRefunds"
    />

    <!-- 二次确认：通过会立即打款并改变订单状态，拒绝必须写原因 -->
    <AppDialog
      :visible="!!pendingAction"
      :title="confirmMeta.title"
      @close="closeConfirm"
    >
      <template v-if="pendingAction">
        <p class="rf-confirm-desc">{{ confirmMeta.desc }}</p>

        <dl class="rf-confirm-facts">
          <div class="rf-fact">
            <dt>退款单</dt>
            <dd>#{{ pendingAction.row.id_wsh }}</dd>
          </div>
          <div class="rf-fact">
            <dt>订单号</dt>
            <dd class="rf-fact-mono">{{ pendingAction.row.order_no_wsh || '—' }}</dd>
          </div>
          <div class="rf-fact">
            <dt>退款金额</dt>
            <dd class="rf-fact-money">¥{{ formatMoney(pendingAction.row.amount_wsh) }}</dd>
          </div>
          <div class="rf-fact">
            <dt>当前订单状态</dt>
            <dd>
              <span :class="['badge', getStatusBadge(OrderStatus, pendingAction.row.order_status_wsh)]">
                {{ getStatusLabel(OrderStatus, pendingAction.row.order_status_wsh) }}
              </span>
            </dd>
          </div>
          <div class="rf-fact">
            <dt>退款前订单状态</dt>
            <dd>{{ getStatusLabel(OrderStatus, pendingAction.row.order_status_before_refund_wsh) }}</dd>
          </div>
          <div class="rf-fact">
            <dt>申请原因</dt>
            <dd>{{ pendingAction.row.reason_wsh || '用户未填写原因' }}</dd>
          </div>
          <div class="rf-fact rf-fact--wide">
            <dt>商家申诉理由</dt>
            <dd>{{ pendingAction.row.merchant_reason_wsh || '商家未提交申诉' }}</dd>
          </div>
        </dl>

        <div v-if="pendingAction.type === 'reject'" class="rf-field">
          <label class="rf-field-label" for="rf-reject-reason">驳回原因<span class="rf-req">*</span></label>
          <textarea
            id="rf-reject-reason"
            v-model="rejectReason"
            class="rf-textarea"
            rows="3"
            maxlength="500"
            placeholder="例如：门店当天满房无法接待，建议改期后重新下单"
          />
          <p class="rf-count">{{ rejectReason.length }}/500</p>
          <p class="rf-hint">原因会存档在退款单上，并随站内信一起发给用户。</p>
        </div>

        <p v-if="confirmMeta.tip" :class="['rf-confirm-tip', { 'is-warn': confirmMeta.warn }]">
          {{ confirmMeta.tip }}
        </p>
      </template>

      <template #footer>
        <button class="btn btn-sm btn-outline" type="button" :disabled="acting" @click="closeConfirm">取消</button>
        <button
          :class="['btn', 'btn-sm', confirmMeta.btnClass]"
          type="button"
          :disabled="acting || !canConfirm"
          @click="runConfirm"
        >{{ acting ? '处理中…' : confirmMeta.btnText }}</button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { useAppStore } from '@/stores/app'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { getRefundsPage, approveRefund, rejectRefund } from '@/api/refund'
import {
  OrderStatus,
  RefundStatus,
  enrichWithStatus,
  getStatusBadge,
  getStatusLabel,
  makeStatusBadge,
} from '@/constants/statusMaps'
import { formatMoney } from '@/utils/format'


const appStore = useAppStore()
// 退款单只读展示，能做的动作只有通过（确认后立即退款）、拒绝
const columns = [
  { label: 'ID', key: 'id_wsh' },
  { label: '订单号', key: 'order_no_wsh' },
  { label: '金额', key: 'amount_text_wsh' },
  { label: '用户原因', key: 'reason_wsh' },
  { label: '商家申诉理由', key: 'merchant_reason_text_wsh' },
  { label: '当前订单状态', key: 'order_status_label_wsh' },
  { label: '退款状态', key: 'status_label_wsh' },
]
const refunds = ref([])
// 分页状态：后端已提供 /refunds/all/page
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)

/** 待确认的动作：{ type: 'approve' | 'reject', row } */
const pendingAction = ref(null)
const rejectReason = ref('')
const acting = ref(false)

const CONFIRM_META = {
  approve: {
    title: '通过并立即退款？',
    desc: '确认后系统会立即把退款金额退回用户账户余额，退款单直接变为「已完成」，订单变为「已退款」，无需再点「完成退款」。',
    tip: '此操作会真实转账且不可撤销，请核对金额与商家申诉理由。',
    btnText: '确认通过并退款',
    btnClass: 'btn-success',
    warn: true,
  },
  approveLegacy: {
    title: '确认完成这笔退款？',
    desc: '该退款单此前已审核通过，确认后系统会立即把退款金额退回用户账户余额，退款单变为「已完成」，订单变为「已退款」。',
    tip: '此操作会真实转账且不可撤销，请核对金额与商家申诉理由。',
    btnText: '确认退款',
    btnClass: 'btn-success',
    warn: true,
  },
  reject: {
    title: '拒绝这笔退款申请？',
    desc: '拒绝后订单会恢复到申请退款前的状态，用户可以继续使用这笔服务，也可以重新申请退款。',
    tip: '拒绝不可撤销，请先核对用户填写的原因与订单实际情况。',
    btnText: '确认拒绝',
    btnClass: 'btn-danger',
    warn: true,
  },
}

const confirmMeta = computed(() => {
  const action = pendingAction.value
  if (!action) return CONFIRM_META.approve
  if (action.type === 'approve' && action.row.status_wsh === 'approved') {
    return CONFIRM_META.approveLegacy
  }
  return CONFIRM_META[action.type] || CONFIRM_META.approve
})

/** 驳回原因必填；通过则无需额外输入 */
const canConfirm = computed(() => {
  if (pendingAction.value?.type !== 'reject') return true
  return rejectReason.value.trim().length >= 2
})

function askConfirm(type, row) {
  if (acting.value) return
  // 管理员驳回时默认带出商家已提交的申诉理由，可在此基础上修改
  rejectReason.value = type === 'reject' ? (row.merchant_reason_wsh || '') : ''
  pendingAction.value = { type, row }
}

function closeConfirm() {
  if (acting.value) return
  pendingAction.value = null
}

async function runConfirm() {
  const action = pendingAction.value
  if (!action || acting.value || !canConfirm.value) return
  acting.value = true
  try {
    if (action.type === 'approve') {
      await approveRefund(action.row.id_wsh)
      appStore.addToast(
        action.row.status_wsh === 'approved'
          ? '退款完成，金额已退回用户余额'
          : '已通过并完成退款，金额已退回用户余额',
        'success',
      )
    } else {
      await rejectRefund(action.row.id_wsh, rejectReason.value.trim())
      appStore.addToast('已拒绝，驳回原因已随站内信发送给用户', 'success')
    }
    pendingAction.value = null
    await loadRefunds()
  } catch (e) {
    appStore.addToast(e?.response?.data?.message || '操作失败', 'error')
  } finally {
    acting.value = false
  }
}

function enrichRefund(r) {
  const row = enrichWithStatus({ ...r }, 'status_wsh', RefundStatus)
  return {
    ...row,
    amount_text_wsh: `¥${formatMoney(r.amount_wsh)}`,
    merchant_reason_text_wsh: r.merchant_reason_wsh || '商家未提交申诉',
    order_status_label_wsh: makeStatusBadge(OrderStatus, r.order_status_wsh),
  }
}

async function loadRefunds() {
  loading.value = true
  try {
    const r = await getRefundsPage({ page: page.value, size: size.value })
    if (r.code === 200) {
      const data = r.data || {}
      refunds.value = (data.list || []).map(enrichRefund)
      total.value = data.total || 0
      if (data.page) page.value = data.page
    }
  } catch (e) {
    // 失败保留上一次结果
  } finally {
    loading.value = false
  }
}

onMounted(loadRefunds)
</script>

<style scoped>
/* 二次确认弹窗：说明 → 关键事实 → 风险提示，避免管理员只看到一句"确认吗" */
.rf-confirm-desc {
  margin: 0; font-size: 13px; line-height: 1.7; color: var(--ref-ink-soft);
}

.rf-confirm-facts {
  display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px 16px;
  margin: 16px 0 0; padding: 14px 16px;
  border: 1px solid var(--ref-line); border-radius: 12px; background: var(--ref-cream);
}
.rf-fact { min-width: 0; }
.rf-fact--wide { grid-column: 1 / -1; }
.rf-fact dt { margin: 0; font-size: 11px; color: var(--ref-muted); }
.rf-fact dd {
  margin: 4px 0 0; font-size: 13px; line-height: 1.5; color: var(--ref-ink);
  overflow-wrap: anywhere;
}
.rf-fact-mono { font-family: var(--ref-font-mono); font-size: 12px; }
.rf-fact-money {
  font-family: var(--ref-font-display); font-size: 18px; font-weight: 500;
  color: var(--ref-brand-deep); font-variant-numeric: tabular-nums;
}

.rf-confirm-tip { margin: 12px 0 0; font-size: 11.5px; line-height: 1.7; color: var(--ref-muted); }
.rf-confirm-tip.is-warn { color: var(--ref-danger); }

/* 驳回原因输入 */
.rf-field { margin: 16px 0 0; }
.rf-field-label { display: block; margin-bottom: 8px; font-size: 12.5px; font-weight: 500; color: var(--ref-ink); }
.rf-req { margin-left: 3px; color: var(--ref-danger); }
.rf-textarea {
  width: 100%; min-height: 76px; padding: 10px 12px; resize: vertical;
  border: 1px solid var(--ref-line); border-radius: 12px;
  background: var(--ref-surface); color: var(--ref-ink);
  font-family: inherit; font-size: 13px; line-height: 1.6; outline: none;
  transition: border-color 150ms ease;
}
.rf-textarea::placeholder { color: color-mix(in srgb, var(--ref-muted) 80%, transparent); }
.rf-textarea:focus { border-color: color-mix(in srgb, var(--ref-ink) 40%, transparent); }
.rf-count { margin: 4px 0 0; text-align: right; font-size: 11px; color: var(--ref-muted); font-variant-numeric: tabular-nums; }
.rf-hint { margin: 6px 0 0; font-size: 11px; line-height: 1.6; color: var(--ref-muted); }

@media (max-width: 560px) {
  .rf-confirm-facts { grid-template-columns: 1fr; }
}
</style>
