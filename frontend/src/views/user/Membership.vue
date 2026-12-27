<template>
  <div class="page-shell membership-page">
    <PageHeader
      title="会员中心"
      description="每次开通或续费成功后，赠券会发到「我的优惠券」。会员到期后不会自动续费。"
    >
      <button type="button" class="btn btn-outline" @click="scrollTo('ms-orders')">
        会员订单
        <span v-if="pendingOrders.length" class="badge badge-warning">{{ pendingOrders.length }}</span>
      </button>
    </PageHeader>

    <div class="stat-grid membership-stats" aria-label="会员概览">
      <div v-for="fact in facts" :key="fact.key" class="stat-card">
        <p class="stat-value"><RollingNumber :value="fact.value" /></p>
        <p class="stat-label">{{ fact.label }}</p>
      </div>
    </div>

    <div v-if="loadError" class="inline-alert" role="alert">
      <span>{{ loadError }}</span>
      <button type="button" class="btn btn-sm btn-outline" :disabled="loading" @click="loadAll">重试</button>
    </div>

    <section class="membership-section" aria-labelledby="membership-status-title">
      <div class="section-heading">
        <div>
          <h2 id="membership-status-title">会员状态</h2>
          <p>会员到期后需要时再手动开通。</p>
        </div>
      </div>

      <div v-if="loading" class="loading" role="status">
        <LoadingSpinner />
        <span>正在加载会员信息</span>
      </div>

      <div v-else class="membership-overview">
        <MemberIdentityCard
          class="ms-identity"
          :membership="membership"
          :plan="currentPlan"
          :preview="previewPlan"
          :sweep="sweep"
          @browse="scrollTo('ms-plans')"
          @open-preview="previewPlan && openPlan(previewPlan)"
          @clear-preview="selectedId = currentPlan?.id_wsh ?? null"
        />

        <div class="card ms-validity">
          <div>
            <p class="validity-kicker">有效期</p>
            <h3 class="validity-title">
              {{ active ? `${currentPlan?.name_wsh || membership.plan_name_wsh || '会员'}有效期` : '暂无生效中的会员' }}
            </h3>

            <template v-if="active">
              <p class="validity-days">
                <RollingNumber :value="String(validity.remainingDays ?? '—')" class="validity-number" />
                <span>天剩余</span>
              </p>
              <div v-if="usedPercent !== null" class="progress-wrap">
                <div
                  class="progress"
                  role="progressbar"
                  :aria-valuenow="usedPercent"
                  aria-valuemin="0"
                  aria-valuemax="100"
                  aria-label="本期会员已使用比例"
                >
                  <span class="progress-fill" :style="{ width: `${usedPercent}%` }" />
                </div>
                <p class="progress-note">
                  已使用 {{ validity.usedDays ?? 0 }} / {{ validity.totalDays ?? 0 }} 天（{{ usedPercent }}%）
                </p>
              </div>
              <p v-else class="validity-note">起止时间不完整，暂不显示进度。</p>
            </template>
            <p v-else class="validity-note">
              开通后这里会显示本期剩余天数与起止日期。到期后不自动扣费。
            </p>
          </div>

          <dl class="validity-dates">
            <div>
              <dt>开通日期</dt>
              <dd>{{ active ? validity.startedAt || '—' : '—' }}</dd>
            </div>
            <div>
              <dt>到期日期</dt>
              <dd>{{ active ? validity.expiresAt || '—' : '—' }}</dd>
            </div>
          </dl>
        </div>
      </div>
    </section>

    <section id="ms-plans" class="membership-section" aria-labelledby="membership-plans-title">
      <div class="section-heading">
        <div>
          <h2 id="membership-plans-title">选择套餐</h2>
          <p>赠券自支付日起最长有效 30 天，实际到期时间以券面为准。</p>
        </div>
        <span class="badge">{{ loading ? '--' : plans.length }} 个套餐</span>
      </div>

      <div v-if="loading" class="loading" role="status">
        <LoadingSpinner />
        <span>正在加载会员套餐</span>
      </div>

      <EmptyState
        v-else-if="!plans.length"
        icon="会"
        title="暂无可开通的套餐"
        description="会员套餐正在调整，稍后再来看看。"
      >
        <router-link to="/services" class="btn btn-primary">浏览照护服务</router-link>
      </EmptyState>

      <template v-else>
        <div class="ms-plans" :style="planGridStyle" role="radiogroup" aria-label="会员套餐">
          <MemberPlanCard
            v-for="plan in orderedPlans"
            :key="plan.id_wsh"
            :plan="plan"
            :featured="plan.id_wsh === featuredId"
            :current="currentPlan"
            :selected="selectedId === plan.id_wsh"
            :has-pending="pendingPlanIds.includes(plan.id_wsh)"
            :busy="submittingPlanId === plan.id_wsh"
            @select="selectedId = plan.id_wsh"
            @open="openPlan(plan)"
          />
        </div>

        <div class="compare-wrap">
          <table class="compare-table">
            <caption>套餐对比</caption>
            <thead>
              <tr>
                <th scope="col">项目</th>
                <th
                  v-for="plan in orderedPlans"
                  :key="plan.id_wsh"
                  scope="col"
                  :class="{ 'is-selected': selectedId === plan.id_wsh }"
                >
                  <button type="button" class="compare-pick" @click="selectedId = plan.id_wsh">
                    {{ plan.name_wsh }}
                  </button>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <th scope="row">价格</th>
                <td
                  v-for="plan in orderedPlans"
                  :key="plan.id_wsh"
                  :class="{ 'is-selected': selectedId === plan.id_wsh }"
                >
                  ¥{{ money(plan.price_wsh) }}
                </td>
              </tr>
              <tr>
                <th scope="row">有效期</th>
                <td
                  v-for="plan in orderedPlans"
                  :key="plan.id_wsh"
                  :class="{ 'is-selected': selectedId === plan.id_wsh }"
                >
                  {{ plan.duration_days_wsh ?? '—' }} 天
                </td>
              </tr>
              <tr>
                <th scope="row">日均</th>
                <td
                  v-for="plan in orderedPlans"
                  :key="plan.id_wsh"
                  :class="{ 'is-selected': selectedId === plan.id_wsh }"
                >
                  {{ perDayText(plan) }}
                </td>
              </tr>
              <tr>
                <th scope="row">每次赠券</th>
                <td
                  v-for="plan in orderedPlans"
                  :key="plan.id_wsh"
                  :class="{ 'is-selected': selectedId === plan.id_wsh }"
                >
                  {{ extrasText(plan) }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
    </section>

    <section id="ms-orders" class="membership-section" aria-labelledby="membership-orders-title">
      <div class="section-heading">
        <div>
          <h2 id="membership-orders-title">会员订单</h2>
          <p>未完成支付的订单会保留在这里，可以继续支付或取消。</p>
        </div>
      </div>

      <div class="order-grid">
        <div class="card order-panel">
          <h3>待支付</h3>
          <template v-if="pendingOrders.length">
            <div v-for="order in pendingOrders" :key="order.order_no_wsh" class="pending-item">
              <p class="pending-name">{{ order.plan_name_wsh || order.plan_code_wsh || '会员套餐' }} 尚未完成支付</p>
              <p class="pending-amount"><span>¥</span>{{ amountText(order.amount_wsh) }}</p>
              <p class="pending-meta">{{ order.order_no_wsh }} · {{ fmtDateTime(order.created_at_wsh) }}</p>
              <div class="ms-pending-actions">
                <button
                  type="button"
                  class="btn btn-primary btn-sm"
                  :disabled="Boolean(cancellingOrderNo)"
                  @click="openPending(order)"
                >
                  余额支付
                </button>
                <button
                  type="button"
                  class="btn btn-danger btn-sm"
                  :disabled="cancellingOrderNo === order.order_no_wsh"
                  @click="cancelOrder(order)"
                >
                  {{ cancellingOrderNo === order.order_no_wsh ? '取消中…' : '取消订单' }}
                </button>
              </div>
            </div>
          </template>
          <p v-else class="order-empty">没有待支付的会员订单。支付完成后会员立即生效。</p>
        </div>

        <div class="card order-panel">
          <h3>历史订单</h3>
          <ul v-if="historyOrders.length" class="history-list">
            <li v-for="order in historyOrders" :key="order.order_no_wsh">
              <span class="history-name">{{ order.plan_name_wsh || order.plan_code_wsh || '会员套餐' }}</span>
              <span class="history-date">{{ fmtDateTime(order.paid_at_wsh || order.created_at_wsh) }}</span>
              <span class="history-amount">¥{{ money(order.amount_wsh) }}</span>
              <span :class="['badge', orderStatusBadge(order.status_wsh)]">
                {{ orderStatusText(order.status_wsh) }}
              </span>
            </li>
          </ul>
          <p v-else class="order-empty">还没有会员订单。</p>
        </div>
      </div>
    </section>

    <AppDialog
      :visible="dialogOpen"
      :title="dialogStage === 'done' ? (isRenewing ? '续费成功' : '开通成功') : `${isRenewing ? '续费' : '开通'}${dialogPlan?.name_wsh || '会员'}`"
      :description="dialogStage === 'done' ? '会员已生效，赠券已发到「我的优惠券」。' : '确认后从钱包余额扣款，支付成功立即生效。'"
      size="md"
      @close="closeDialog"
    >
      <div v-if="dialogPlan" class="dialog-content">
        <div class="dialog-tier" :style="dialogTierStyle">
          <TierEmblem :tier="dialogTier" :size="40" :heartbeat="dialogStage === 'done'" ring />
          <div>
            <p class="dialog-kicker">{{ dialogTier.en }} · {{ dialogTier.lv }}</p>
            <p class="dialog-name">{{ dialogPlan.name_wsh }}</p>
            <p class="dialog-tagline">{{ dialogTier.tagline }}</p>
          </div>
        </div>

        <dl class="dialog-facts">
          <div>
            <dt>应付金额</dt>
            <dd>¥{{ money(dialogPlan.price_wsh) }}</dd>
          </div>
          <div>
            <dt>有效期</dt>
            <dd>{{ dialogPlan.duration_days_wsh ?? '—' }} 天</dd>
          </div>
          <div>
            <dt>本次赠券</dt>
            <dd>{{ extrasText(dialogPlan) }}</dd>
          </div>
          <div>
            <dt>生效时间</dt>
            <dd>{{ isRenewing ? '支付后顺延' : '支付后立即' }}</dd>
          </div>
        </dl>

        <label v-if="dialogStage !== 'done'" class="password-field" for="membership-payment-password">
          <span>支付密码</span>
          <input
            id="membership-payment-password"
            v-model="paymentPassword"
            type="password"
            inputmode="numeric"
            maxlength="6"
            autocomplete="off"
            placeholder="请输入 6 位支付密码"
            :disabled="dialogStage === 'paying'"
            @keydown.enter.prevent="confirmPlan"
          >
        </label>
        <p v-if="dialogError" class="dialog-error" role="alert">{{ dialogError }}</p>
        <p v-else class="dialog-note">
          {{ isRenewing ? '续费后，有效期在当前到期日上顺延。' : '到期不会自动续费，需要时再手动开通。' }}
        </p>

        <div v-if="dialogStage === 'paying'" class="dialog-progress" aria-hidden="true">
          <span />
        </div>
      </div>

      <template #footer>
        <button v-if="dialogStage === 'done'" type="button" class="btn btn-primary" @click="closeDialog">知道了</button>
        <template v-else>
          <button type="button" class="btn btn-outline" :disabled="dialogStage === 'paying'" @click="closeDialog">再想想</button>
          <button
            type="button"
            class="btn btn-primary"
            :disabled="dialogStage === 'paying' || !/^\d{6}$/.test(paymentPassword)"
            @click="confirmPlan"
          >
            {{ dialogStage === 'paying' ? '处理中…' : `余额支付 ¥${money(dialogPlan?.price_wsh)}` }}
          </button>
        </template>
      </template>
    </AppDialog>

    <AppDialog
      :visible="Boolean(cancelTarget)"
      title="取消会员订单"
      description="取消后需要重新下单，已支付订单不受影响。"
      size="sm"
      @close="closeCancelDialog"
    >
      <p v-if="cancelTarget" class="dialog-note">
        {{ cancelTarget.order_no_wsh }} · ¥{{ money(cancelTarget.amount_wsh) }}
      </p>
      <template #footer>
        <button type="button" class="btn btn-outline" :disabled="Boolean(cancellingOrderNo)" @click="closeCancelDialog">
          再想想
        </button>
        <button type="button" class="btn btn-danger" :disabled="Boolean(cancellingOrderNo)" @click="confirmCancel">
          {{ cancellingOrderNo ? '取消中…' : '确认取消' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useAppStore } from '@/stores/app'
import AppDialog from '@/components/common/AppDialog.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import MemberIdentityCard from '@/components/membership/MemberIdentityCard.vue'
import MemberPlanCard from '@/components/membership/MemberPlanCard.vue'
import RollingNumber from '@/components/membership/RollingNumber.vue'
import TierEmblem from '@/components/membership/TierEmblem.vue'
import {
  fmtDate,
  fmtDateTime,
  getValidity,
  isActiveMembership,
  money,
  perDay,
  planExtras,
  tierOf,
  tierVars,
} from '@/domain/MembershipTier'
import {
  cancelMembershipOrder,
  createMembershipOrder,
  getActiveMemberPlans,
  getMyMembership,
  getMyMembershipOrders,
  payMembershipOrder,
} from '@/api/membership'

const appStore = useAppStore()

const loading = ref(true)
const loadError = ref('')
const membership = ref(null)
const plans = ref([])
const orders = ref([])
const selectedId = ref(null)
const sweep = ref(0)
let loadVersion = 0

const submittingPlanId = ref(null)
const paymentPassword = ref('')
const pendingPayment = ref(null)
const cancellingOrderNo = ref('')
const isRenewing = ref(false)

const dialogOpen = ref(false)
const dialogPlan = ref(null)
const dialogStage = ref('confirm')
const dialogError = ref('')
const cancelTarget = ref(null)

const active = computed(() => isActiveMembership(membership.value))
const validity = computed(() => getValidity(membership.value))
const currentPlan = computed(() => {
  if (!active.value) return null
  return plans.value.find(plan => plan.id_wsh === membership.value?.plan_id_wsh) || null
})
const previewPlan = computed(() => {
  if (selectedId.value == null || selectedId.value === currentPlan.value?.id_wsh) return null
  return plans.value.find(plan => plan.id_wsh === selectedId.value) || null
})

const pendingOrders = computed(() => orders.value.filter(order => order.status_wsh === 'pending'))
const pendingPlanIds = computed(() => pendingOrders.value.map(order => order.plan_id_wsh))
const historyOrders = computed(() => orders.value.filter(order => order.status_wsh !== 'pending'))

const featuredId = computed(() => currentPlan.value?.id_wsh
  ?? plans.value.find(plan => Number(plan.level_wsh) === 3)?.id_wsh
  ?? null)
const orderedPlans = computed(
  () => [...plans.value].sort((a, b) => Number(a.level_wsh || 0) - Number(b.level_wsh || 0)),
)
const planGridStyle = computed(() => {
  if (!plans.value.length) return {}
  if (plans.value.length === 1) return { '--plan-cols': 'minmax(0, 1fr)' }
  if (!featuredId.value) return { '--plan-cols': `repeat(${plans.value.length}, minmax(0, 1fr))` }
  const columns = plans.value.map(
    plan => (plan.id_wsh === featuredId.value ? 'minmax(0,46fr)' : 'minmax(0,27fr)'),
  )
  return { '--plan-cols': columns.join(' ') }
})

const usedPercent = computed(() => {
  if (!active.value || validity.value.usedFraction == null) return null
  return Math.round(validity.value.usedFraction * 100)
})
const facts = computed(() => {
  if (loading.value) {
    return [
      { key: 'tier', label: '当前身份', value: '--' },
      { key: 'start', label: '开通日期', value: '--' },
      { key: 'days', label: '剩余天数', value: '--' },
      { key: 'end', label: '到期日期', value: '--' },
    ]
  }
  return [
    {
      key: 'tier',
      label: '当前身份',
      value: active.value
        ? (currentPlan.value?.name_wsh || membership.value?.plan_name_wsh || '会员')
        : '未开通',
    },
    { key: 'start', label: '开通日期', value: fmtDate(membership.value?.started_at_wsh) },
    { key: 'days', label: '剩余天数', value: String(active.value ? (validity.value.remainingDays ?? 0) : 0) },
    { key: 'end', label: '到期日期', value: fmtDate(membership.value?.expires_at_wsh) },
  ]
})
const dialogTier = computed(() => tierOf(dialogPlan.value?.level_wsh))
const dialogTierStyle = computed(() => tierVars(dialogTier.value))

onMounted(loadAll)

async function loadAll() {
  const version = ++loadVersion
  loading.value = true
  loadError.value = ''
  try {
    const results = await Promise.allSettled([
      getMyMembership(),
      getActiveMemberPlans(),
      getMyMembershipOrders(),
    ])
    if (version !== loadVersion) return

    const errors = []
    const [membershipResult, plansResult, ordersResult] = results
    if (membershipResult.status === 'fulfilled' && membershipResult.value?.code === 200) {
      membership.value = membershipResult.value.data || null
    } else {
      errors.push(resultError(membershipResult, '会员状态加载失败'))
    }
    if (plansResult.status === 'fulfilled' && plansResult.value?.code === 200) {
      plans.value = Array.isArray(plansResult.value.data) ? plansResult.value.data : []
    } else {
      errors.push(resultError(plansResult, '会员套餐加载失败'))
    }
    if (ordersResult.status === 'fulfilled' && ordersResult.value?.code === 200) {
      orders.value = Array.isArray(ordersResult.value.data) ? ordersResult.value.data : []
    } else {
      errors.push(resultError(ordersResult, '会员订单加载失败'))
    }

    loadError.value = errors[0] || ''
    if (selectedId.value == null) selectedId.value = currentPlan.value?.id_wsh ?? null
  } finally {
    if (version === loadVersion) loading.value = false
  }
}

function resultError(result, fallback) {
  if (result.status === 'rejected') {
    return result.reason?.response?.data?.message || result.reason?.message || fallback
  }
  return result.value?.message || result.value?.msg || fallback
}

async function reloadState() {
  const [membershipResult, ordersResult] = await Promise.all([
    getMyMembership(),
    getMyMembershipOrders(),
  ])
  if (membershipResult.code !== 200) {
    throw new Error(membershipResult.message || '会员状态刷新失败')
  }
  if (ordersResult.code !== 200) {
    throw new Error(ordersResult.message || '会员订单刷新失败')
  }
  membership.value = membershipResult.data || null
  orders.value = Array.isArray(ordersResult.data) ? ordersResult.data : []
}

async function loadOrders() {
  try {
    const response = await getMyMembershipOrders()
    if (response.code === 200) {
      orders.value = Array.isArray(response.data) ? response.data : []
      return true
    }
  } catch {
    return false
  }
  return false
}

function scrollTo(id) {
  document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function openPending(order) {
  let snapshot
  try {
    snapshot = JSON.parse(order.plan_snapshot_wsh || '{}')
  } catch {
    appStore.addToast('会员订单信息不完整，请刷新后重试', 'error')
    return
  }
  const plan = plans.value.find(item => item.id_wsh === order.plan_id_wsh)
  openPlan({
    ...plan,
    ...snapshot,
    id_wsh: order.plan_id_wsh,
    name_wsh: snapshot.plan_name_wsh || order.plan_name_wsh,
    price_wsh: order.amount_wsh,
  })
  pendingPayment.value = order
}

function openPlan(plan) {
  if (!plan) return
  isRenewing.value = active.value
  dialogPlan.value = plan
  dialogStage.value = 'confirm'
  dialogError.value = ''
  dialogOpen.value = true
}

function closeDialog() {
  if (dialogStage.value === 'paying') return
  paymentPassword.value = ''
  pendingPayment.value = null
  dialogOpen.value = false
  dialogPlan.value = null
  dialogStage.value = 'confirm'
  dialogError.value = ''
}

async function confirmPlan() {
  const plan = dialogPlan.value
  if (!plan || dialogStage.value !== 'confirm' || !/^\d{6}$/.test(paymentPassword.value)) return
  const password = paymentPassword.value
  dialogStage.value = 'paying'
  dialogError.value = ''
  submittingPlanId.value = plan.id_wsh
  try {
    let order = pendingPayment.value
      || pendingOrders.value.find(item => item.plan_id_wsh === plan.id_wsh)
      || null

    if (!order) {
      const created = await createMembershipOrder({
        plan_id_wsh: plan.id_wsh,
        pay_method_wsh: 'balance',
        request_id_wsh: createRequestId(plan.id_wsh),
      })
      if (created.code !== 200 || !created.data?.order_no_wsh) {
        throw new Error(created.message || created.msg || '会员订单创建失败')
      }
      order = created.data
      pendingPayment.value = order
      await loadOrders()
    }

    let snapshot = {}
    try {
      snapshot = JSON.parse(order.plan_snapshot_wsh || '{}')
    } catch {
      throw new Error('会员订单信息不完整，请刷新后重试')
    }
    if (
      Number(order.amount_wsh) !== Number(plan.price_wsh)
      || (snapshot.duration_days_wsh != null && snapshot.duration_days_wsh !== plan.duration_days_wsh)
      || (snapshot.coupon_template_id_wsh != null && snapshot.coupon_template_id_wsh !== plan.coupon_template_id_wsh)
      || (snapshot.coupon_count_wsh != null && snapshot.coupon_count_wsh !== plan.coupon_count_wsh)
    ) {
      throw new Error('待支付订单与当前套餐不同，请先取消旧订单，再刷新后重新下单。')
    }

    const paid = await payMembershipOrder(order.order_no_wsh, password)
    if (paid.code !== 200) throw new Error(paid.message || paid.msg || '会员订单支付失败')
    dialogStage.value = 'done'
    appStore.addToast(isRenewing.value ? '会员已续费' : '会员已开通', 'success')
    await reloadState().catch(() => appStore.addToast('支付已完成，请刷新查看最新会员状态', 'warning'))
    selectedId.value = currentPlan.value?.id_wsh ?? plan.id_wsh
    sweep.value += 1
  } catch (error) {
    dialogStage.value = 'confirm'
    dialogError.value = error?.response?.data?.message || error?.message || '开通失败，请稍后重试'
  } finally {
    paymentPassword.value = ''
    submittingPlanId.value = null
  }
}

function cancelOrder(order) {
  if (cancellingOrderNo.value) return
  cancelTarget.value = order
}

function closeCancelDialog() {
  if (cancellingOrderNo.value) return
  cancelTarget.value = null
}

async function confirmCancel() {
  const order = cancelTarget.value
  if (!order || cancellingOrderNo.value) return
  cancellingOrderNo.value = order.order_no_wsh
  try {
    const response = await cancelMembershipOrder(order.order_no_wsh)
    if (response.code !== 200) {
      throw new Error(response.message || response.msg || '会员订单取消失败')
    }
    appStore.addToast('会员订单已取消', 'success')
    cancelTarget.value = null
    await loadOrders()
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '会员订单取消失败', 'error')
  } finally {
    cancellingOrderNo.value = ''
  }
}

function createRequestId(planId) {
  const uuid = typeof crypto !== 'undefined' && crypto.randomUUID
    ? crypto.randomUUID()
    : `${Date.now()}-${Math.random().toString(16).slice(2)}`
  return `member-${planId}-${uuid}`
}

function amountText(value) {
  const amount = Number(value)
  return Number.isFinite(amount) ? amount.toFixed(2) : '0.00'
}

function perDayText(plan) {
  const day = perDay(plan)
  return day == null ? '—' : `¥${day.toFixed(2)} / 天`
}

function extrasText(plan) {
  const extras = planExtras(plan)
  if (!extras.length) return '—'
  return extras.length === 1 ? extras[0] : `${extras.length} 项`
}

function orderStatusText(status) {
  return {
    pending: '待支付',
    paid: '已支付',
    cancelled: '已取消',
    expired: '已过期',
    refunded: '已退款',
  }[status] || status || '—'
}

function orderStatusBadge(status) {
  return {
    pending: 'badge-warning',
    paid: 'badge-success',
    cancelled: 'badge-secondary',
    expired: 'badge-danger',
    refunded: 'badge-info',
  }[status] || 'badge-secondary'
}
</script>

<style scoped>
.membership-page {
  padding: var(--space-4) 0 var(--space-12);
}

.membership-stats {
  margin-bottom: var(--space-6);
}

.inline-alert {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-5);
  padding: var(--space-3) var(--space-4);
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-danger) 24%, var(--ref-line));
  border-radius: var(--radius-control);
}

.membership-section {
  margin-top: var(--space-8);
  scroll-margin-top: var(--space-6);
}

.section-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}

.section-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 700;
}

.section-heading p {
  max-width: 68ch;
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.membership-overview {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(0, 1fr);
  gap: var(--space-4);
  align-items: stretch;
}

.ms-identity {
  min-width: 0;
}

.ms-validity {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: var(--space-6);
  box-shadow: none;
}

.validity-kicker {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 600;
}

.validity-title {
  margin-top: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 700;
}

.validity-days {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
  margin-top: var(--space-5);
}

.validity-number {
  color: var(--ref-ink);
  font-size: var(--text-2xl);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.validity-days span {
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
}

.progress-wrap {
  margin-top: var(--space-4);
}

.progress {
  width: 100%;
  height: 6px;
  overflow: hidden;
  background: var(--ref-sand);
  border-radius: var(--radius-full);
}

.progress-fill {
  display: block;
  height: 100%;
  background: var(--ref-brand);
  border-radius: inherit;
}

.progress-note,
.validity-note {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.validity-dates {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.validity-dates dt {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.validity-dates dd {
  margin-top: var(--space-1);
  color: var(--ref-ink);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
}

.ms-plans {
  display: grid;
  grid-template-columns: var(--plan-cols, repeat(3, minmax(0, 1fr)));
  gap: var(--space-4);
  align-items: stretch;
}

.compare-wrap {
  margin-top: var(--space-4);
  overflow-x: auto;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.compare-table {
  min-width: 640px;
  font-size: var(--text-xs);
}

.compare-table caption {
  padding: var(--space-4) var(--space-4) 0;
  color: var(--ref-muted);
  text-align: left;
}

.compare-table th,
.compare-table td {
  padding: var(--space-3) var(--space-4);
  text-align: left;
  white-space: nowrap;
}

.compare-table thead th {
  font-weight: 700;
}

.compare-table tbody th {
  color: var(--ref-muted);
  font-weight: 400;
}

.compare-table .is-selected {
  background: color-mix(in srgb, var(--ref-brand) 6%, transparent);
}

.compare-pick {
  padding: 0;
  color: inherit;
  background: transparent;
  border: 0;
  font: inherit;
  font-weight: 700;
}

.compare-pick:hover {
  color: var(--ref-brand-deep);
}

.order-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}

.order-panel {
  box-shadow: none;
}

.order-panel > h3 {
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 700;
}

.pending-item {
  margin-top: var(--space-4);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.pending-item:first-of-type {
  margin-top: 0;
  padding-top: 0;
  border-top: 0;
}

.pending-name {
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.pending-amount {
  margin-top: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-xl);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.pending-amount span {
  margin-right: 2px;
  color: var(--ref-brand-deep);
  font-size: var(--text-sm);
}

.pending-meta,
.order-empty {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.ms-pending-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-4);
}

.history-list {
  display: grid;
  margin-top: var(--space-3);
}

.history-list li {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto auto;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) 0;
  border-top: 1px solid var(--ref-line);
  font-size: var(--text-xs);
}

.history-list li:first-child {
  border-top: 0;
}

.history-name {
  min-width: 0;
  color: var(--ref-ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.history-date {
  color: var(--ref-muted);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.history-amount {
  color: var(--ref-ink-soft);
  font-variant-numeric: tabular-nums;
}

.dialog-content {
  display: grid;
  gap: var(--space-4);
}

.dialog-tier {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-4);
  background: var(--t-card);
  border: 1px solid var(--t-card-line);
  border-radius: var(--radius-control);
}

.dialog-kicker {
  color: var(--t-card-sub);
  font-size: var(--text-xs);
  font-weight: 600;
}

.dialog-name {
  margin-top: var(--space-1);
  color: var(--t-card-ink);
  font-size: var(--text-base);
  font-weight: 700;
}

.dialog-tagline {
  margin-top: var(--space-1);
  color: var(--t-card-sub);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.dialog-facts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}

.dialog-facts dt {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.dialog-facts dd {
  margin-top: var(--space-1);
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.password-field {
  display: grid;
  gap: var(--space-2);
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  font-weight: 600;
}

.dialog-note,
.dialog-error {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.dialog-error {
  color: var(--ref-danger);
}

.dialog-progress {
  height: 3px;
  overflow: hidden;
  background: var(--ref-sand);
  border-radius: var(--radius-full);
}

.dialog-progress span {
  display: block;
  width: 40%;
  height: 100%;
  background: var(--ref-brand);
  border-radius: inherit;
  animation: membership-progress 1.1s cubic-bezier(0.45, 0, 0.55, 1) infinite;
}

@keyframes membership-progress {
  from { transform: translateX(-100%); }
  to { transform: translateX(260%); }
}

@media (max-width: 1080px) {
  .ms-plans {
    grid-template-columns: repeat(2, minmax(0, 1fr)) !important;
  }

  .ms-plans > .is-featured {
    order: -1;
  }

  .membership-overview,
  .order-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .ms-plans {
    grid-template-columns: 1fr !important;
  }

  .history-list li {
    grid-template-columns: minmax(0, 1fr) auto;
  }

  .history-date {
    grid-column: 1 / -1;
    grid-row: 2;
  }
}

@media (prefers-reduced-motion: reduce) {
  .dialog-progress span {
    animation: none;
  }
}
</style>
