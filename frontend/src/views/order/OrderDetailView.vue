<template>
  <div class="page-shell order-detail">
    <ReviewDialog
      v-if="reviewOpen && order"
      :order="order"
      @close="reviewOpen = false"
      @reviewed="refreshOrder"
    />

    <div v-if="loading" class="order-state card" aria-busy="true">
      <LoadingSpinner text="正在加载订单…" />
    </div>

    <EmptyState
      v-else-if="!order"
      icon="单"
      title="订单未找到"
      :description="error || '这笔订单可能已被删除，或者你没有查看权限。'"
    >
      <button class="btn btn-primary" type="button" @click="init">重新加载</button>
    </EmptyState>

    <template v-else>
      <PageHeader
        :title="order.service_name_wsh || '寄养订单'"
        :description="order.merchant_name_wsh ? `由 ${order.merchant_name_wsh} 承接` : '查看订单状态、照护记录与费用。'"
      >
        <router-link to="/orders" class="btn btn-outline">返回订单</router-link>
        <span class="badge" :class="statusToneClass(meta.tone)">{{ meta.label }}</span>
      </PageHeader>

      <section class="card order-summary" aria-label="订单摘要">
        <dl class="order-facts">
          <div class="order-fact">
            <dt>实付金额</dt>
            <dd class="order-fact__amount">¥{{ formatMoney(finalAmount) }}</dd>
          </div>
          <div class="order-fact">
            <dt>宠物</dt>
            <dd>{{ order.pet_name_wsh || '—' }}</dd>
          </div>
          <div class="order-fact">
            <dt>照护师</dt>
            <dd>{{ order.keeper_name_wsh || '待分配' }}</dd>
          </div>
          <div class="order-fact">
            <dt>服务周期</dt>
            <dd>{{ [order.start_date_wsh, order.end_date_wsh].filter(Boolean).join(' → ') || '—' }}</dd>
          </div>
        </dl>

        <div class="order-reference">
          <span>订单号 <strong>{{ order.order_no_wsh || '—' }}</strong></span>
          <button
            v-if="order.order_no_wsh"
            type="button"
            class="btn btn-sm btn-outline"
            @click="copyOrderNo"
          >
            {{ copied ? '已复制' : '复制订单号' }}
          </button>
        </div>

        <div
          v-if="order.handover_code_wsh || order.pickup_code_wsh"
          class="order-codes"
        >
          <div v-if="order.handover_code_wsh" class="order-code">
            <span class="order-code__label">交接码</span>
            <strong class="order-code__value">{{ order.handover_code_wsh }}</strong>
            <p>宠物送达时告知照护师，用于确认接收。</p>
          </div>
          <div v-if="order.pickup_code_wsh" class="order-code" data-testid="pickup-code-block">
            <span class="order-code__label">接走码</span>
            <strong class="order-code__value" data-testid="pickup-code">{{ order.pickup_code_wsh }}</strong>
            <p>接回宠物时告知照护师，由对方输入确认。送达码不能用于接走。</p>
          </div>
        </div>
      </section>

      <section class="order-section">
        <div class="section-heading">
          <h2>订单进度</h2>
          <span v-if="order.status_wsh === 'pending'" class="order-heading-note">完成支付后等待门店接单</span>
        </div>
        <div class="card order-progress-card">
          <ol v-if="phaseIndex >= 0" class="progress-list" aria-label="服务进度">
            <li v-for="(phase, index) in PHASES" :key="phase.key" class="progress-item">
              <div class="progress-item__rail" aria-hidden="true">
                <span class="progress-dot" :class="{ 'is-active': index === phaseIndex, 'is-done': index < phaseIndex }" />
                <span v-if="index < PHASES.length - 1" class="progress-line" :class="{ 'is-done': index < phaseIndex }" />
              </div>
              <p class="progress-item__label" :class="{ 'is-active': index === phaseIndex, 'is-reached': index <= phaseIndex }">
                {{ phase.label }}
              </p>
              <p class="progress-item__time">{{ phaseStamp(phase) }}</p>
            </li>
          </ol>

          <div v-else class="order-cancelled">
            <span class="badge badge-disabled">服务已停止</span>
            <span>该订单已{{ meta.label === '退款中' ? '进入退款流程' : '关闭' }}，服务流程未继续。</span>
          </div>

          <dl class="order-facts order-facts--compact">
            <div class="order-fact">
              <dt>下单时间</dt>
              <dd>{{ dateTime(order.created_at_wsh) || '—' }}</dd>
            </div>
            <div class="order-fact">
              <dt>计划送达 / 实际</dt>
              <dd>
                {{ dateTime(order.delivery_time_wsh) || '—' }}
                <span aria-hidden="true"> / </span>
                <span :class="order.received_at_wsh ? 'order-strong' : 'order-muted'">
                  {{ dateTime(order.received_at_wsh) || '待接收' }}
                </span>
              </dd>
            </div>
            <div class="order-fact">
              <dt>计划接回 / 实际</dt>
              <dd>
                {{ dateTime(order.pickup_time_wsh) || '—' }}
                <span aria-hidden="true"> / </span>
                <span :class="order.completed_at_wsh ? 'order-strong' : 'order-muted'">
                  {{ dateTime(order.completed_at_wsh) || '待接回' }}
                </span>
              </dd>
            </div>
            <div class="order-fact">
              <dt>计费</dt>
              <dd>{{ billingText(order) }}</dd>
            </div>
          </dl>
        </div>
      </section>

      <div class="order-content-grid">
        <div class="section-stack">
          <section class="order-section">
            <div class="section-heading"><h2>服务与宠物</h2></div>
            <div class="order-two-col">
              <article class="card order-service-card">
                <MediaWithFallback
                  :src="cover"
                  :alt="order.service_name_wsh || '服务图片'"
                  :placeholder="''"
                  fallback-label="暂无图片"
                  class="order-service-cover"
                />
                <div class="order-card-body">
                  <h3>{{ order.service_name_wsh || '寄养服务' }}</h3>
                  <p v-if="order.remark_wsh" class="order-note">备注：{{ order.remark_wsh }}</p>
                  <dl class="detail-list">
                    <div>
                      <dt>门店</dt>
                      <dd>
                        <router-link
                          v-if="order.merchant_id_wsh"
                          :to="{ name: 'MerchantDetail', params: { id: order.merchant_id_wsh } }"
                        >
                          {{ order.merchant_name_wsh || '查看门店' }}
                        </router-link>
                        <template v-else>{{ order.merchant_name_wsh || '—' }}</template>
                      </dd>
                    </div>
                    <div>
                      <dt>照护师</dt>
                      <dd>
                        <router-link
                          v-if="order.keeper_id_wsh"
                          :to="{ name: 'KeeperDetail', params: { id: order.keeper_id_wsh } }"
                        >
                          {{ order.keeper_name_wsh || '查看照护师' }}
                        </router-link>
                        <template v-else>{{ order.keeper_name_wsh || '待分配' }}</template>
                      </dd>
                    </div>
                    <div>
                      <dt>门店地址</dt>
                      <dd>{{ order.merchant_address_wsh || order.delivery_address_wsh || '—' }}</dd>
                    </div>
                  </dl>
                </div>
              </article>

              <article class="card order-pet-card">
                <div class="pet-profile">
                  <img
                    v-if="order.pet_avatar_wsh"
                    :src="normalizeMediaUrl(order.pet_avatar_wsh)"
                    :alt="order.pet_name_wsh || '宠物'"
                    loading="lazy"
                    decoding="async"
                  >
                  <span v-else aria-hidden="true">{{ petInitial }}</span>
                  <div>
                    <h3>{{ order.pet_name_wsh || '未命名宠物' }}</h3>
                    <p>{{ petSummary || '暂无档案信息' }}</p>
                  </div>
                </div>
                <dl class="detail-list order-card-body">
                  <div>
                    <dt>紧急联系人</dt>
                    <dd>
                      <template v-if="order.emergency_contact_name_wsh">
                        {{ order.emergency_contact_name_wsh }}
                        <template v-if="order.emergency_contact_phone_wsh">
                          · {{ order.emergency_contact_phone_wsh }}
                        </template>
                      </template>
                      <template v-else>未填写</template>
                    </dd>
                  </div>
                  <div>
                    <dt>服务反馈</dt>
                    <dd>{{ order.has_feedback_wsh ? '已评价' : '未评价' }}</dd>
                  </div>
                </dl>
                <figure v-if="order.start_photo_wsh" class="order-inline-photo">
                  <img
                    :src="normalizeMediaUrl(order.start_photo_wsh)"
                    alt="入住照片"
                    loading="lazy"
                    decoding="async"
                  >
                  <figcaption>照护师上传的入住照片</figcaption>
                </figure>
              </article>
            </div>
          </section>

          <section
            v-if="store.timelineLoading || store.timelineError || store.timeline.length || ['received', 'in_progress', 'completed'].includes(order.status_wsh)"
            class="order-section"
          >
            <div class="section-heading">
              <h2>照护动态</h2>
              <button
                class="btn btn-sm btn-outline"
                type="button"
                :disabled="store.timelineLoading"
                @click="store.fetchTimeline(orderId)"
              >
                {{ store.timelineLoading ? '加载中…' : store.timelineError ? '重试' : '刷新' }}
              </button>
            </div>
            <div class="card order-timeline">
              <p v-if="store.timelineError" class="order-error" role="alert">照护动态加载失败，请重试。</p>
              <LoadingSpinner v-if="store.timelineLoading && !store.timeline.length" text="正在加载照护动态…" />
              <CareTimeline
                v-else
                :key="orderId"
                :records="store.timeline"
                :show-empty="!store.timelineError"
              />
            </div>
          </section>
        </div>

        <aside class="order-aside section-stack" aria-label="订单操作与费用">
          <section class="card order-action-card">
            <div class="section-heading"><h2>下一步</h2></div>

            <p v-if="order.status_wsh === 'confirmed'" class="order-action-note">
              已接单。把交接码告知照护师，由对方确认接收。
            </p>
            <p v-else-if="order.status_wsh === 'in_progress'" class="order-action-note">
              服务进行中。接走宠物时由照护师输入接走码。
            </p>

            <div class="order-actions">
              <template v-if="order.status_wsh === 'pending'">
                <router-link
                  class="btn btn-primary"
                  :to="{ name: 'Payments', query: { orderId: order.id_wsh } }"
                >
                  去支付
                </router-link>
                <button
                  class="btn btn-danger"
                  type="button"
                  :disabled="busy === 'cancel'"
                  @click="cancelOpen = true"
                >
                  取消订单
                </button>
              </template>
              <button
                v-else-if="['confirmed', 'paid'].includes(order.status_wsh)"
                class="btn btn-danger"
                type="button"
                :disabled="busy === 'refund'"
                @click="openRefund"
              >
                申请退款
              </button>
              <button
                v-else-if="order.status_wsh === 'completed' && !order.has_feedback_wsh"
                type="button"
                class="btn btn-primary"
                @click="reviewOpen = true"
              >
                去评价
              </button>

              <button
                class="btn btn-outline"
                type="button"
                :disabled="refreshing"
                @click="refreshOrder"
              >
                {{ refreshing ? '刷新中…' : '刷新订单' }}
              </button>
              <router-link
                v-if="order.keeper_id_wsh && order.owner_id_wsh === auth.user?.id_wsh"
                :to="{ path: '/chat', query: { orderId, name: order.keeper_name_wsh } }"
                class="btn btn-outline"
              >
                联系照护师
              </router-link>
              <router-link to="/chat" class="btn btn-outline">联系客服</router-link>
              <router-link to="/ai" class="btn btn-outline">照护助手</router-link>
              <button class="btn btn-outline" type="button" @click="openComplaint">发起投诉</button>
            </div>
          </section>

          <section class="card order-money-card">
            <div class="section-heading"><h2>费用明细</h2></div>
            <dl class="money-list">
              <div>
                <dt>服务金额</dt>
                <dd>¥{{ formatMoney(order.total_amount_wsh) }}</dd>
              </div>
              <div v-if="discount > 0">
                <dt>优惠减免</dt>
                <dd class="order-discount">−¥{{ formatMoney(discount) }}</dd>
              </div>
              <div class="money-total">
                <dt>实付金额</dt>
                <dd>¥{{ formatMoney(finalAmount) }}</dd>
              </div>
            </dl>
          </section>
        </aside>
      </div>
    </template>

    <AppDialog
      :visible="cancelOpen"
      title="取消这笔订单？"
      :description="order ? '取消后订单不可恢复，如已支付将按平台退款规则退回账户余额。' : ''"
      :width="440"
      :show-close="busy !== 'cancel'"
      :close-on-overlay="busy !== 'cancel'"
      :close-on-esc="busy !== 'cancel'"
      @close="closeCancel"
    >
      <p v-if="order?.order_no_wsh" class="modal-reference">订单号 {{ order.order_no_wsh }}</p>
      <template #footer>
        <button class="btn btn-outline" type="button" :disabled="busy === 'cancel'" @click="closeCancel">再想想</button>
        <button class="btn btn-danger" type="button" :disabled="busy === 'cancel'" @click="doCancel">
          {{ busy === 'cancel' ? '取消中…' : '确认取消' }}
        </button>
      </template>
    </AppDialog>

    <AppDialog
      :visible="refundOpen"
      title="申请退款"
      :description="order ? `${order.service_name_wsh || '本次服务'}${order.pet_name_wsh ? ` · ${order.pet_name_wsh}` : ''}${order.order_no_wsh ? ` · ${order.order_no_wsh}` : ''}` : ''"
      :width="520"
      :show-close="busy !== 'refund'"
      :close-on-overlay="busy !== 'refund'"
      :close-on-esc="busy !== 'refund'"
      @close="closeRefund"
    >
      <div class="refund-summary">
        <div>
          <span>可退金额</span>
          <strong>¥{{ formatMoney(finalAmount) }}</strong>
        </div>
        <p>
          服务金额 ¥{{ formatMoney(order?.total_amount_wsh) }}<template v-if="discount > 0"> − 优惠减免 ¥{{ formatMoney(discount) }}</template>，按实付金额退回账户余额。
        </p>
        <p v-if="order?.coupon_id_wsh">本单使用的优惠券会在退款完成后返还。</p>
      </div>

      <fieldset class="form-group refund-reasons">
        <legend>退款原因 <span aria-hidden="true">*</span></legend>
        <label
          v-for="item in REFUND_REASONS"
          :key="item.value"
          class="refund-reason"
          :class="{ 'is-active': refundReason === item.value }"
        >
          <input v-model="refundReason" type="radio" name="order-refund-reason" :value="item.value">
          <span>{{ item.label }}</span>
        </label>
      </fieldset>

      <div class="form-group">
        <label for="order-refund-detail">
          补充说明
          <span>{{ refundReason === 'other' ? '必填' : '选填' }}</span>
        </label>
        <textarea
          id="order-refund-detail"
          v-model="refundDetail"
          rows="3"
          maxlength="200"
          :placeholder="refundReason === 'other' ? '请具体说明退款原因，至少 5 个字' : '可补充说明，帮助商家更快审核'"
        />
        <p class="refund-count">{{ refundDetail.length }}/200</p>
      </div>

      <p class="refund-tip">提交后订单进入「退款中」，由商家审核，期间不能重复申请；若被驳回，订单会恢复到当前状态。</p>

      <template #footer>
        <button class="btn btn-outline" type="button" :disabled="busy === 'refund'" @click="closeRefund">再想想</button>
        <button
          class="btn btn-danger"
          type="button"
          :disabled="busy === 'refund' || !canSubmitRefund"
          @click="doRefund"
        >
          {{ busy === 'refund' ? '提交中…' : '提交退款申请' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { normalizeMediaUrl, parseImages } from '@/utils/media'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { useOrderDetailStore } from '@/stores/orderDetail'
import { createRefund } from '@/api/refund'
import ReviewDialog from '@/components/order/ReviewDialog.vue'
import CareTimeline from '@/components/order/CareTimeline.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { billingText } from '@/domain/BookingUnit'
import { PAYMENT_TIMEOUT_REFRESH_INTERVAL_MS, isPaymentTimeoutExpired } from '@/utils/orderPaymentTimeout'
import { formatMoney } from '@/utils/format'

/**
 * 退款原因：这是商家唯一可依据的判断材料，所以必须由用户选，不能由前端写死。
 * 选项按「最常见 → 最少见」排列，最后一档要求补充说明。
 */
const REFUND_REASONS = [
  { value: 'schedule', label: '行程有变，无法按时送宠' },
  { value: 'pet_health', label: '宠物身体原因（生病、医嘱等）' },
  { value: 'agreed', label: '已与门店 / 照护师协商取消' },
  { value: 'duplicate', label: '误下单或重复下单' },
  { value: 'other', label: '其他原因' },
]

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const appStore = useAppStore()
const store = useOrderDetailStore()

const orderId = ref(Number(route.params.id))
const reviewOpen = ref(false)
const cancelOpen = ref(false)
const refundOpen = ref(false)
const refundReason = ref('')
const refundDetail = ref('')
const copied = ref(false)
const busy = ref('')
const refreshing = ref(false)
let timeoutTimer = null
let nextRefreshAt = 0

const order = computed(() => store.order)
const loading = computed(() => store.loading && !order.value)
const error = computed(() => store.error)

/* 状态 ╱ 进度 */
const STATUS_META = {
  pending: { label: '待付款', tone: 'action' },
  paid: { label: '已支付', tone: 'queued' },
  confirmed: { label: '待接收', tone: 'queued' },
  received: { label: '已接收', tone: 'active' },
  in_progress: { label: '服务中', tone: 'active' },
  completed: { label: '已完成', tone: 'done' },
  cancelled: { label: '已取消', tone: 'closed' },
  refunding: { label: '退款中', tone: 'action' },
  refunded: { label: '已退款', tone: 'closed' },
}
const PHASE_INDEX = { pending: 0, paid: 1, confirmed: 1, received: 2, in_progress: 2, completed: 3, cancelled: -1, refunding: -1, refunded: -1 }
const PHASES = [
  { key: 'placed', label: '已下单', timeField: 'created_at_wsh' },
  { key: 'paid', label: '已支付', timeField: 'delivery_time_wsh' },
  { key: 'staying', label: '寄养中', timeField: 'received_at_wsh' },
  { key: 'done', label: '已完成', timeField: 'completed_at_wsh' },
]

const meta = computed(() => STATUS_META[order.value?.status_wsh] || { label: order.value?.status_wsh || '未知状态', tone: 'closed' })
const phaseIndex = computed(() => PHASE_INDEX[order.value?.status_wsh] ?? -1)

function statusToneClass(tone) {
  return {
    action: 'badge-primary',
    queued: 'badge-secondary',
    active: 'badge-success',
    done: 'badge-info',
    closed: 'badge-disabled',
  }[tone] || 'badge-disabled'
}

/* 展示字段 */
const finalAmount = computed(() => Number(order.value?.final_amount_wsh ?? order.value?.total_amount_wsh ?? order.value?.settlement_amount_wsh ?? 0))
const discount = computed(() => Number(order.value?.discount_wsh ?? 0))
const cover = computed(() => parseImages(order.value?.service_images_wsh)[0] || order.value?.start_photo_wsh || '')
const petInitial = computed(() => (order.value?.pet_name_wsh || '宠').charAt(0))
const petSummary = computed(() => [
  order.value?.pet_breed_wsh,
  order.value?.pet_age_wsh ? `${order.value.pet_age_wsh} 岁` : '',
  order.value?.pet_weight_wsh ? `${order.value.pet_weight_wsh} kg` : '',
].filter(Boolean).join(' · '))

function phaseStamp(phase) {
  const stamp = order.value?.[phase.timeField]
  return stamp ? dateTime(stamp) : '—'
}

/* 生命周期 */
onMounted(() => {
  init()
  timeoutTimer = window.setInterval(() => {
    const now = Date.now()
    if (order.value?.status_wsh === 'pending' && now >= nextRefreshAt && isPaymentTimeoutExpired(order.value, now)) {
      nextRefreshAt = now + PAYMENT_TIMEOUT_REFRESH_INTERVAL_MS
      void store.fetchOrderDetail(orderId.value)
    }
  }, 1000)
  window.addEventListener('focus', refreshOrder)
})
onUnmounted(() => {
  if (timeoutTimer) window.clearInterval(timeoutTimer)
  window.removeEventListener('focus', refreshOrder)
  store.$reset()
})
watch(() => route.params.id, (nextId) => {
  if (nextId) {
    orderId.value = Number(nextId)
    init()
  }
})

async function init() {
  reviewOpen.value = false
  store.$reset()
  await store.fetchOrderDetail(orderId.value)
}

/* 交互 */
function goList() { router.push('/orders') }

async function copyOrderNo() {
  if (!order.value?.order_no_wsh) return
  try {
    await navigator.clipboard.writeText(order.value.order_no_wsh)
    copied.value = true
  } catch { copied.value = false }
  window.setTimeout(() => { copied.value = false }, 1600)
}

async function doCancel() {
  if (busy.value) return
  busy.value = 'cancel'
  try {
    const result = await store.cancel(orderId.value)
    appStore.addToast(result.message || (result.success ? '订单已取消' : '取消失败'), result.success ? 'success' : 'error')
    cancelOpen.value = false
    await store.fetchOrderDetail(orderId.value)
  } catch (error) {
    appStore.addToast(error?.message || '取消失败', 'error')
  } finally {
    busy.value = ''
  }
}

function closeCancel() {
  if (busy.value === 'cancel') return
  cancelOpen.value = false
}

/** 手动/自动刷新：本端支付成功后与窗口重新获得焦点时都重查订单 */
async function refreshOrder() {
  if (refreshing.value) return
  refreshing.value = true
  try {
    await store.fetchOrderDetail(orderId.value)
  } finally {
    refreshing.value = false
  }
}

/**
 * 退款能否提交：必须先选原因；选「其他原因」时补充说明至少 5 个字，
 * 否则商家拿到的退款单等于没有原因。
 */
const canSubmitRefund = computed(() => {
  if (!refundReason.value) return false
  if (refundReason.value === 'other') return refundDetail.value.trim().length >= 5
  return true
})

/** 拼成商家能直接读的一句话：原因 +（补充说明） */
function buildRefundReason() {
  const label = REFUND_REASONS.find(item => item.value === refundReason.value)?.label || '其他原因'
  const detail = refundDetail.value.trim()
  return detail ? `${label}：${detail}` : label
}

function openRefund() {
  refundReason.value = ''
  refundDetail.value = ''
  refundOpen.value = true
}

function closeRefund() {
  // 提交中不允许关闭，避免用户以为没提交而重复点
  if (busy.value === 'refund') return
  refundOpen.value = false
}

async function doRefund() {
  if (busy.value) return
  if (!canSubmitRefund.value) {
    appStore.addToast(
      refundReason.value === 'other' ? '请填写「其他原因」的具体说明（至少 5 个字）' : '请先选择退款原因',
      'warning'
    )
    return
  }
  busy.value = 'refund'
  try {
    // 原因由用户填写，不再用「用户主动申请退款」这类空话占位
    const res = await createRefund({ order_id_wsh: orderId.value, reason_wsh: buildRefundReason() })
    if (res?.code !== 200) throw new Error(res?.message || '退款申请提交失败')
    appStore.addToast('退款申请已提交，等待商家审核', 'success')
    refundOpen.value = false
    refundReason.value = ''
    refundDetail.value = ''
    await store.fetchOrderDetail(orderId.value)
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '提交失败', 'error')
  } finally {
    busy.value = ''
  }
}

function openComplaint() {
  const o = order.value
  if (!o) return
  const targetType = o.keeper_id_wsh ? 'keeper' : 'merchant'
  router.push({
    name: 'Complaints',
    query: { orderId: o.id_wsh, orderNo: o.order_no_wsh || '', targetType, targetId: o.keeper_id_wsh || o.merchant_id_wsh || '' },
  })
}

/* 工具 */
function dateTime(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return date.toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}
</script>

<style scoped>
.order-detail {
  min-width: 0;
}

.order-state {
  min-height: 280px;
  display: grid;
  place-items: center;
}

.order-summary {
  padding: var(--space-6);
}

.order-facts {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-5);
}

.order-fact {
  min-width: 0;
}

.order-fact dt {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 600;
}

.order-fact dd {
  margin-top: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  overflow-wrap: anywhere;
}

.order-fact__amount {
  font-size: var(--text-xl);
  font-weight: 700;
  line-height: var(--leading-tight);
  font-variant-numeric: tabular-nums;
}

.order-reference {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-top: var(--space-5);
  padding-top: var(--space-4);
  color: var(--ref-muted);
  border-top: 1px solid var(--ref-line);
  font-size: var(--text-xs);
}

.order-reference strong {
  margin-left: var(--space-2);
  color: var(--ref-ink-soft);
  font-family: var(--ref-font-mono);
  font-weight: 600;
}

.order-codes {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
  margin-top: var(--space-4);
}

.order-code {
  padding: var(--space-4);
  background: var(--ref-cream);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.order-code__label {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 600;
}

.order-code__value {
  display: block;
  margin-top: var(--space-2);
  color: var(--ref-ink);
  font-family: var(--ref-font-mono);
  font-size: var(--text-xl);
  letter-spacing: 0.2em;
}

.order-code p {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.order-section {
  margin-top: var(--space-6);
}

.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-3);
}

.section-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 700;
}

.order-heading-note {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.order-progress-card,
.order-timeline {
  padding: var(--space-5);
}

.progress-list {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
  list-style: none;
}

.progress-item {
  min-width: 0;
}

.progress-item__rail {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.progress-dot {
  width: var(--space-2);
  height: var(--space-2);
  flex: 0 0 auto;
  background: var(--ref-line);
  border-radius: var(--radius-full);
}

.progress-dot.is-done,
.progress-dot.is-active {
  background: var(--ref-brand);
}

.progress-dot.is-active {
  box-shadow: 0 0 0 4px color-mix(in srgb, var(--ref-brand) 16%, transparent);
}

.progress-line {
  height: 1px;
  flex: 1;
  background: var(--ref-line);
}

.progress-line.is-done {
  background: var(--ref-brand);
}

.progress-item__label {
  margin-top: var(--space-2);
  overflow: hidden;
  color: var(--ref-muted);
  font-size: var(--text-sm);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.progress-item__label.is-reached {
  color: var(--ref-ink-soft);
}

.progress-item__label.is-active {
  color: var(--ref-ink);
  font-weight: 700;
}

.progress-item__time {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
}

.order-cancelled {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  color: var(--ref-muted);
  font-size: var(--text-sm);
}

.order-facts--compact {
  margin-top: var(--space-5);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.order-strong {
  color: var(--ref-ink);
}

.order-muted {
  color: var(--ref-muted);
}

.order-content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(280px, 0.75fr);
  gap: var(--space-5);
  align-items: start;
  margin-top: var(--space-6);
}

.order-content-grid .order-section {
  margin-top: 0;
}

.order-aside {
  position: sticky;
  top: calc(var(--header-height) + var(--space-4));
}

.order-two-col {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
  align-items: start;
}

.order-service-card {
  padding: 0;
  overflow: hidden;
}

.order-service-cover {
  width: 100%;
  aspect-ratio: 16 / 9;
  object-fit: cover;
}

.order-card-body {
  padding: var(--space-5);
}

.order-card-body h3,
.pet-profile h3 {
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 700;
}

.order-note {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.detail-list {
  display: grid;
  gap: var(--space-3);
  margin-top: var(--space-4);
}

.detail-list > div {
  display: grid;
  gap: var(--space-1);
}

.detail-list dt {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 600;
}

.detail-list dd {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  overflow-wrap: anywhere;
}

.order-pet-card {
  padding: 0;
  overflow: hidden;
}

.pet-profile {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-5);
  border-bottom: 1px solid var(--ref-line);
}

.pet-profile img,
.pet-profile > span {
  display: grid;
  width: var(--space-12);
  height: var(--space-12);
  flex: 0 0 var(--space-12);
  place-items: center;
  overflow: hidden;
  color: var(--ref-brand-deep);
  background: var(--ref-sand);
  border-radius: var(--radius-full);
  font-size: var(--text-lg);
  font-weight: 700;
  object-fit: cover;
}

.pet-profile p {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.order-pet-card .order-card-body {
  margin-top: 0;
}

.order-inline-photo {
  margin: 0 var(--space-5) var(--space-5);
}

.order-inline-photo img {
  width: 100%;
  aspect-ratio: 4 / 3;
  border-radius: var(--radius-card);
  object-fit: cover;
}

.order-inline-photo figcaption {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.order-error {
  margin-bottom: var(--space-3);
  color: var(--ref-danger);
  font-size: var(--text-sm);
}

.order-action-card,
.order-money-card {
  padding: var(--space-5);
}

.order-action-note {
  margin-bottom: var(--space-4);
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.order-actions {
  display: grid;
  gap: var(--space-2);
}

.order-actions .btn {
  width: 100%;
}

.money-list {
  display: grid;
  gap: var(--space-3);
}

.money-list > div {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-4);
}

.money-list dt {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
}

.money-list dd {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-variant-numeric: tabular-nums;
}

.order-discount {
  color: var(--ref-brand-deep);
}

.money-list .money-total {
  margin-top: var(--space-1);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.money-total dt {
  color: var(--ref-ink);
  font-weight: 700;
}

.money-total dd {
  font-size: var(--text-lg);
  font-weight: 700;
}

.modal-reference {
  padding: var(--space-3);
  color: var(--ref-ink-soft);
  background: var(--ref-cream);
  border-radius: var(--radius-control);
  font-family: var(--ref-font-mono);
  font-size: var(--text-xs);
}

.refund-summary {
  padding: var(--space-4);
  background: var(--ref-cream);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.refund-summary > div {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-4);
}

.refund-summary span {
  color: var(--ref-muted);
  font-size: var(--text-sm);
}

.refund-summary strong {
  color: var(--ref-brand-deep);
  font-size: var(--text-xl);
}

.refund-summary p {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.refund-reasons {
  margin-top: var(--space-5);
  padding: 0;
  border: 0;
}

.refund-reasons legend {
  margin-bottom: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 700;
}

.refund-reasons legend span,
.form-group label span {
  color: var(--ref-danger);
  font-size: var(--text-xs);
  font-weight: 600;
}

.refund-reason {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  color: var(--ref-ink);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  cursor: pointer;
}

.refund-reason + .refund-reason {
  margin-top: var(--space-2);
}

.refund-reason.is-active {
  background: var(--ref-cream);
  border-color: var(--ref-brand);
}

.refund-reason input {
  width: var(--space-4);
  min-height: var(--space-4);
  flex: 0 0 auto;
}

.refund-count {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  text-align: right;
}

.refund-tip {
  margin-top: var(--space-4);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

@media (max-width: 960px) {
  .order-content-grid {
    grid-template-columns: 1fr;
  }

  .order-aside {
    position: static;
  }
}

@media (max-width: 720px) {
  .order-facts,
  .order-codes,
  .order-two-col {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
