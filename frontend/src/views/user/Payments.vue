<template>
  <div class="page-shell payments-page">
    <PageHeader
      title="支付中心"
      description="为待支付订单创建支付单、查询支付状态，或输入支付密码完成余额付款。"
    >
      <router-link to="/orders" class="btn btn-outline">我的订单</router-link>
    </PageHeader>

    <form
      v-if="checkout"
      ref="checkoutForm"
      class="card checkout-card"
      @submit.prevent="submitPayment"
    >
      <div class="checkout-heading">
        <div>
          <h2>余额支付 · ¥{{ money(checkout.amount_wsh) }}</h2>
          <p>
            订单 {{ checkout.order_no_wsh || '-' }}
            <span v-if="checkout.service_name_wsh"> · {{ checkout.service_name_wsh }}</span>
            <span v-if="checkout.pet_name_wsh"> · {{ checkout.pet_name_wsh }}</span>
          </p>
        </div>
        <span class="badge badge-warning">待支付</span>
      </div>

      <label class="payment-password-field" for="payment-password">
        <span>支付密码</span>
        <input
          id="payment-password"
          v-model="password"
          type="password"
          inputmode="numeric"
          autocomplete="off"
          maxlength="6"
          pattern="[0-9]{6}"
          required
          placeholder="请输入 6 位数字密码"
          :disabled="paying"
        >
      </label>
      <p class="field-hint">
        请在此处输入密码，勿发给助手。
        <router-link :to="{ name: 'ProfilePaymentPasswordEdit' }">设置支付密码</router-link>
      </p>
      <p v-if="paymentError" class="form-error" role="alert">{{ paymentError }}</p>

      <div class="checkout-actions">
        <button type="button" class="btn btn-outline" :disabled="paying" @click="selectPayment(null)">取消</button>
        <button type="submit" class="btn btn-primary" :disabled="paying || !validPassword">
          {{ paying ? '支付中…' : '确认支付' }}
        </button>
      </div>
    </form>

    <section class="payment-section" aria-labelledby="create-payment-title">
      <div class="section-heading">
        <div>
          <h2 id="create-payment-title">创建与查询</h2>
          <p>订单号可在订单详情中复制。</p>
        </div>
      </div>

      <div class="payment-tools">
        <div class="card payment-tool-card">
          <h3>为订单创建支付</h3>
          <label class="field" for="pm-order">
            <span>订单号</span>
            <input id="pm-order" v-model.trim="orderNo" placeholder="如 QY202608270045">
          </label>
          <div class="field">
            <span>支付方式</span>
            <span class="method-pill">余额支付</span>
          </div>
          <div class="tool-actions">
            <button
              type="button"
              class="btn btn-primary"
              :disabled="creating || !orderNo"
              @click="createPayment"
            >
              {{ creating ? '创建中…' : '创建支付' }}
            </button>
          </div>
        </div>

        <div class="card payment-tool-card payment-tool-card--quiet">
          <h3>查询订单支付状态</h3>
          <label class="field" for="pm-lookup">
            <span>订单号</span>
            <input id="pm-lookup" v-model.trim="lookupOrderNo" placeholder="输入订单号后查询">
          </label>
          <p class="field-hint">查询结果会显示该订单最新的一条支付记录。</p>
          <div class="tool-actions">
            <button v-if="orderPayment" type="button" class="text-button" @click="orderPayment = null">清除结果</button>
            <button
              type="button"
              class="btn btn-outline"
              :disabled="lookingUp || !lookupOrderNo"
              @click="lookupPayment"
            >
              {{ lookingUp ? '查询中…' : '查询' }}
            </button>
          </div>

          <div v-if="orderPayment" class="lookup-result">
            <div class="payment-row">
              <div class="payment-main">
                <p class="payment-title">订单 {{ orderPayment.order_no_wsh || '—' }}</p>
                <p class="payment-meta">
                  <span>{{ payMethodMap[orderPayment.method_wsh] || orderPayment.method_wsh || '-' }}</span>
                  <span v-if="orderPayment.pay_no_wsh"> · {{ orderPayment.pay_no_wsh }}</span>
                  <span v-if="orderPayment.created_at_wsh"> · {{ formatTime(orderPayment.created_at_wsh) }}</span>
                </p>
              </div>
              <strong class="payment-amount">¥{{ money(orderPayment.amount_wsh) }}</strong>
              <span :class="['badge', paymentStatusBadge(orderPayment.status_wsh)]">
                {{ paymentStatusText(orderPayment.status_wsh) }}
              </span>
              <button
                v-if="canExecutePayment(orderPayment)"
                type="button"
                class="btn btn-primary btn-sm"
                @click="selectPayment(orderPayment)"
              >
                去支付
              </button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="payment-section" aria-labelledby="payment-history-title">
      <div class="section-heading">
        <div>
          <h2 id="payment-history-title">支付记录</h2>
          <p>待支付的余额订单可以直接在这里完成付款。</p>
        </div>
      </div>

      <div v-if="loading" class="loading" role="status">
        <LoadingSpinner />
        <span>正在加载支付记录</span>
      </div>

      <EmptyState
        v-else-if="loadError"
        icon="!"
        title="支付记录加载失败"
        :description="loadError"
      >
        <button type="button" class="btn btn-primary" @click="loadPayments">重试</button>
      </EmptyState>

      <EmptyState
        v-else-if="!payments.length"
        icon="付"
        title="暂无支付记录"
        description="下单并支付后，每笔支付都会留在这里，方便核对金额与方式。"
      >
        <router-link to="/services" class="btn btn-primary">去下单</router-link>
        <router-link to="/orders" class="btn btn-outline">我的订单</router-link>
      </EmptyState>

      <template v-else>
        <div class="card payment-list">
          <div v-for="payment in pagedPayments" :key="payment.id_wsh" class="payment-row">
            <div class="payment-main">
              <p class="payment-title">
                <template v-if="payment.order_no_wsh">订单 {{ payment.order_no_wsh }}</template>
                <template v-else>{{ payMethodMap[payment.method_wsh] || payment.method_wsh || '支付记录' }}</template>
              </p>
              <p class="payment-meta">
                <span>{{ payMethodMap[payment.method_wsh] || payment.method_wsh || '-' }}</span>
                <span v-if="payment.pay_no_wsh"> · {{ payment.pay_no_wsh }}</span>
                <span v-if="payment.created_at_wsh"> · {{ formatTime(payment.created_at_wsh) }}</span>
              </p>
            </div>
            <strong class="payment-amount">¥{{ money(payment.amount_wsh) }}</strong>
            <span :class="['badge', paymentStatusBadge(payment.status_wsh)]">
              {{ paymentStatusText(payment.status_wsh) }}
            </span>
            <button
              v-if="canExecutePayment(payment)"
              type="button"
              class="btn btn-primary btn-sm"
              @click="selectPayment(payment)"
            >
              去支付
            </button>
            <span v-else-if="payment.status_wsh === 'pending'" class="payment-hint">
              {{ pendingPaymentHint(payment) }}
            </span>
          </div>
        </div>

        <PaginationBar
          :page="safePage"
          :page-size="pageSize"
          :total="payments.length"
          :show-page-size="false"
          label="支付记录分页"
          @update:page="page = $event"
        />
      </template>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getOrder } from '@/api/order'
import {
  createPayment as apiCreatePayment,
  executePayment,
  getPaymentByOrder,
  getPayments,
} from '@/api/payment'
import { useAppStore } from '@/stores/app'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'

const PAGE_SIZE = 10

const appStore = useAppStore()
const route = useRoute()
const router = useRouter()

const payments = ref([])
const loading = ref(true)
const loadError = ref('')
const orderNo = ref('')
const paymentMethod = ref('balance')
const creating = ref(false)
const lookupOrderNo = ref('')
const orderPayment = ref(null)
const lookingUp = ref(false)
const page = ref(1)
const pageSize = PAGE_SIZE

const checkoutForm = ref(null)
const checkout = ref(null)
const password = ref('')
const paying = ref(false)
const paymentError = ref('')

let paymentsRequestVersion = 0
let lookupRequestVersion = 0

const payMethodMap = {
  mock: '模拟支付（已停用）',
  balance: '余额支付',
  wechat: '微信支付',
  alipay: '支付宝',
}

const validPassword = computed(() => /^\d{6}$/.test(password.value))
const pageCount = computed(() => Math.max(1, Math.ceil(payments.value.length / pageSize)))
const safePage = computed(() => Math.min(Math.max(1, page.value), pageCount.value))
const pagedPayments = computed(() => {
  const start = (safePage.value - 1) * pageSize
  return payments.value.slice(start, start + pageSize)
})

watch(pageCount, (count) => {
  if (page.value > count) page.value = count
})

onMounted(async () => {
  await loadPayments()
  const orderId = route.query.orderId
  if (!/^\d+$/.test(String(orderId || ''))) return
  try {
    const response = await getOrder(orderId)
    const order = response.data
    if (response.code !== 200 || !order) throw new Error(response.message || '订单加载失败')
    if (order.status_wsh !== 'pending') {
      appStore.addToast('订单当前不可支付', 'info')
      router.push({ name: 'OrderDetail', params: { id: order.id_wsh } })
      return
    }
    if (!checkout.value) {
      selectPayment({ ...order, amount_wsh: order.final_amount_wsh })
    }
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '订单加载失败', 'error')
  }
})

async function loadPayments() {
  const version = ++paymentsRequestVersion
  loading.value = true
  loadError.value = ''
  try {
    const response = await getPayments()
    if (version !== paymentsRequestVersion) return
    if (response.code !== 200) {
      throw new Error(response.message || response.msg || '支付记录加载失败')
    }
    payments.value = Array.isArray(response.data) ? response.data : []
  } catch (error) {
    if (version !== paymentsRequestVersion) return
    loadError.value = error?.response?.data?.message || error?.message || '支付记录加载失败'
  } finally {
    if (version === paymentsRequestVersion) loading.value = false
  }
}

function selectPayment(payment) {
  if (paying.value) return
  password.value = ''
  paymentError.value = ''
  checkout.value = payment
  if (payment) nextTick(() => checkoutForm.value?.querySelector('input[type="password"]')?.focus())
}

async function createPayment() {
  if (creating.value) return
  if (!orderNo.value) {
    appStore.addToast('请输入订单号', 'error')
    return
  }
  creating.value = true
  try {
    const response = await apiCreatePayment({
      order_no_wsh: orderNo.value,
      method_wsh: paymentMethod.value,
    })
    if (response.code !== 200 || !response.data) {
      throw new Error(response.message || response.msg || '支付单创建失败')
    }
    const payment = response.data
    appStore.addToast('支付记录已创建', 'success')
    payments.value = [payment, ...payments.value.filter(item => item.id_wsh !== payment.id_wsh)]
    orderNo.value = ''
    selectPayment(payment)
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '创建失败', 'error')
  } finally {
    creating.value = false
  }
}

async function submitPayment() {
  const target = checkout.value
  if (paying.value || !target || !validPassword.value) return
  paying.value = true
  paymentError.value = ''
  try {
    let payment = target
    if (!target.pay_no_wsh) {
      const created = await apiCreatePayment({
        order_id_wsh: target.id_wsh,
        method_wsh: 'balance',
      })
      if (created.code !== 200 || !created.data) {
        throw new Error(created.message || created.msg || '支付单创建失败')
      }
      payment = created.data
    }

    if (
      !canExecutePayment(payment)
      || !payment.pay_no_wsh
      || payment.order_no_wsh !== target.order_no_wsh
      || Number(payment.amount_wsh) !== Number(target.amount_wsh)
    ) {
      throw new Error('支付信息已变化，请重新核对订单')
    }

    const result = await executePayment({
      pay_no_wsh: payment.pay_no_wsh,
      payment_password_wsh: password.value,
    })
    if (result.code !== 200) throw new Error(result.message || result.msg || '支付失败')

    checkout.value = null
    orderPayment.value = null
    appStore.addToast('支付成功', 'success')
    if (payment.order_id_wsh) {
      router.push({ name: 'OrderDetail', params: { id: payment.order_id_wsh } })
    } else {
      await loadPayments()
    }
  } catch (error) {
    paymentError.value = error?.response?.data?.message || error?.message || '支付失败'
  } finally {
    password.value = ''
    paying.value = false
  }
}

async function lookupPayment() {
  if (lookingUp.value) return
  if (!lookupOrderNo.value) {
    appStore.addToast('请输入订单号', 'error')
    return
  }
  const version = ++lookupRequestVersion
  lookingUp.value = true
  try {
    const response = await getPaymentByOrder(lookupOrderNo.value)
    if (version !== lookupRequestVersion) return
    if (response.code === 200) {
      orderPayment.value = response.data || null
      if (!orderPayment.value) appStore.addToast('未找到支付记录', 'info')
    } else {
      orderPayment.value = null
      appStore.addToast(response.message || response.msg || '未找到支付记录', 'info')
    }
  } catch (error) {
    if (version !== lookupRequestVersion) return
    orderPayment.value = null
    appStore.addToast(error?.response?.data?.message || error?.message || '查询失败', 'error')
  } finally {
    if (version === lookupRequestVersion) lookingUp.value = false
  }
}

function money(value) {
  return Number(value || 0).toFixed(2)
}

function formatTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString('zh-CN')
}

function paymentStatusText(status) {
  return {
    pending: '待支付',
    success: '已支付',
    failed: '支付失败',
  }[status] || status || '-'
}

function paymentStatusBadge(status) {
  return {
    pending: 'badge-warning',
    success: 'badge-success',
    failed: 'badge-danger',
  }[status] || 'badge-secondary'
}

function canExecutePayment(payment) {
  return payment?.status_wsh === 'pending'
    && payment.method_wsh === 'balance'
    && (!payment.purpose_wsh || payment.purpose_wsh === 'order')
}

function pendingPaymentHint(payment) {
  if (payment?.purpose_wsh && payment.purpose_wsh !== 'order') return '此记录不可支付'
  if (payment?.method_wsh === 'mock') return '模拟支付已停用'
  return '等待支付平台确认'
}
</script>

<style scoped>
.payments-page {
  padding: var(--space-4) 0 var(--space-12);
}

.checkout-card {
  max-width: 620px;
  margin-bottom: var(--space-6);
  border-color: color-mix(in srgb, var(--ref-brand) 34%, var(--ref-line));
}

.checkout-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.checkout-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 700;
}

.checkout-heading p {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.payment-password-field,
.field {
  display: grid;
  gap: var(--space-2);
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  font-weight: 600;
}

.payment-password-field {
  margin-top: var(--space-5);
}

.field-hint {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.form-error {
  margin-top: var(--space-3);
  color: var(--ref-danger);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.checkout-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
  margin-top: var(--space-5);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.payment-section {
  margin-top: var(--space-8);
}

.section-heading {
  margin-bottom: var(--space-4);
}

.section-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 700;
}

.section-heading p {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.payment-tools {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
  align-items: stretch;
}

.payment-tool-card {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  box-shadow: none;
}

.payment-tool-card--quiet {
  background: color-mix(in srgb, var(--ref-cream) 42%, var(--ref-surface));
}

.payment-tool-card h3 {
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 700;
}

.method-pill {
  display: inline-flex;
  width: fit-content;
  min-height: var(--control-height);
  align-items: center;
  padding: 0 var(--space-4);
  color: var(--ref-ink);
  background: var(--ref-ink);
  border-radius: var(--radius-control);
  font-size: var(--text-sm);
}

.tool-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--space-3);
  margin-top: auto;
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.text-button {
  padding: 0;
  color: var(--ref-muted);
  background: transparent;
  border: 0;
  font-size: var(--text-xs);
}

.text-button:hover {
  color: var(--ref-ink);
}

.lookup-result,
.payment-list {
  overflow: hidden;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.payment-list {
  padding: 0;
  box-shadow: none;
}

.payment-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3) var(--space-4);
  padding: var(--space-4);
}

.payment-list .payment-row + .payment-row,
.lookup-result .payment-row {
  border-top: 1px solid var(--ref-line);
}

.payment-main {
  min-width: 0;
  flex: 1 1 220px;
}

.payment-title {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
  overflow-wrap: anywhere;
}

.payment-meta {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-normal);
  overflow-wrap: anywhere;
}

.payment-amount {
  flex: 0 0 auto;
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-variant-numeric: tabular-nums;
}

.payment-hint {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

@media (max-width: 820px) {
  .payment-tools {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .checkout-actions {
    align-items: stretch;
    flex-direction: column-reverse;
  }
}
</style>
