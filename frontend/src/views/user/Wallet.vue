<template>
  <div class="wallet-page section-stack">
    <PageHeader title="我的钱包" description="余额用于下单支付和购买会员，账户变动都会保留交易流水。">
      <button class="btn btn-secondary" type="button" :disabled="loading || refreshing" @click="loadAll(true)">
        {{ loading || refreshing ? '同步中…' : '刷新' }}
      </button>
      <router-link to="/refunds" class="btn btn-secondary">退款</router-link>
      <router-link to="/recharge" class="btn btn-primary">去充值</router-link>
    </PageHeader>

    <div v-if="walletError" class="inline-alert" role="alert">
      <span>{{ walletError }}</span>
      <button class="btn btn-sm btn-secondary" type="button" @click="loadWalletOnly">重试</button>
    </div>

    <section class="balance-grid" aria-label="账户余额">
      <article class="card balance-card balance-card--primary">
        <p>可用余额</p>
        <strong><span>¥</span>{{ formatMoney(available) }}</strong>
        <small>下单时优先使用可用余额，支付仍需输入支付密码。</small>
      </article>
      <article class="card balance-card">
        <p>冻结金额</p>
        <strong><span>¥</span>{{ formatMoney(wallet.frozen_amount_wsh) }}</strong>
        <small>进行中的支付或业务可能暂时冻结这部分余额。</small>
      </article>
      <article class="card balance-card">
        <p>账户总额</p>
        <strong><span>¥</span>{{ formatMoney(wallet.balance_wsh) }}</strong>
        <small>包含可用余额与冻结金额。</small>
      </article>
    </section>

    <section class="ledger-section" aria-labelledby="ledger-title">
      <header class="section-heading">
        <div>
          <h2 id="ledger-title">交易记录</h2>
          <p>充值、订单支付、退款与会员购买都会记在这里。</p>
        </div>
        <router-link to="/payments" class="btn btn-secondary btn-sm">查看支付记录</router-link>
      </header>

      <LoadingSpinner v-if="loading && !transactions.length" text="正在加载交易记录…" />

      <EmptyState v-else-if="transactionError && !transactions.length" icon="!" title="交易记录加载失败" :description="transactionError">
        <button class="btn btn-primary" type="button" @click="loadTransactionsOnly">重新加载</button>
      </EmptyState>

      <EmptyState
        v-else-if="!transactions.length"
        icon="账"
        title="暂无交易记录"
        description="完成第一次充值或下单后，账户变动会按时间顺序出现在这里。"
      >
        <router-link to="/recharge" class="btn btn-primary">去充值</router-link>
        <router-link to="/services" class="btn btn-secondary">浏览照护服务</router-link>
      </EmptyState>

      <template v-else>
        <div v-if="transactionError" class="inline-alert" role="alert">
          <span>{{ transactionError }}</span>
          <button class="btn btn-sm btn-secondary" type="button" @click="loadTransactionsOnly">重试</button>
        </div>
        <ul class="ledger-list card">
          <li v-for="item in pagedTransactions" :key="item.id_wsh" class="ledger-row">
            <div class="ledger-row__main">
              <strong>{{ typeLabel(item) }}</strong>
              <p>{{ item.description_wsh || '账户余额变动' }} · {{ formatDateTime(item.created_at_wsh) }}</p>
            </div>
            <div class="ledger-row__amount">
              <strong :class="{ 'is-income': item.direction_wsh === 'in' }">
                {{ item.direction_wsh === 'in' ? '+' : '−' }}¥{{ formatMoney(item.amount_wsh) }}
              </strong>
              <p v-if="item.balance_after_wsh !== undefined">余额 ¥{{ formatMoney(item.balance_after_wsh) }}</p>
            </div>
          </li>
        </ul>
      <PaginationBar
        :page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="pageSizes"
        label="交易记录分页"
        @update:page="setPage"
        @update:page-size="setPageSize"
      />
      </template>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import { getMyWallet, getMyTransactions } from '@/api/wallet'
import { formatDateTime, formatMoney } from '@/utils/format'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

const wallet = ref({})
const transactions = ref([])
const { currentPage, pageSize, pageSizes, total, paged: pagedTransactions, setPage, setPageSize } = usePagination(transactions)
const loading = ref(true)
const refreshing = ref(false)
const walletError = ref('')
const transactionError = ref('')
let requestSequence = 0

const available = computed(() => Number(wallet.value.balance_wsh || 0) - Number(wallet.value.frozen_amount_wsh || 0))
const TYPE_MAP = {
  recharge: '充值', admin_adjust: '管理员调整', order_pay: '订单支付', order_refund: '退款',
  membership: '会员', membership_payment: '会员支付', payment: '订单支付',
}

function typeLabel(item) {
  return TYPE_MAP[item.type_wsh] || item.business_type_wsh || item.type_wsh || '余额变动'
}

function errorMessage(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback
}

async function loadAll(silent = false) {
  if (refreshing.value) return
  const requestId = ++requestSequence
  if (silent) refreshing.value = true
  else loading.value = true
  walletError.value = ''
  transactionError.value = ''
  try {
    const [walletResult, transactionResult] = await Promise.allSettled([getMyWallet(), getMyTransactions()])
    if (requestId !== requestSequence) return
    if (walletResult.status === 'fulfilled' && walletResult.value?.code === 200) {
      wallet.value = walletResult.value.data || {}
    } else {
      walletError.value = walletResult.status === 'fulfilled'
        ? (walletResult.value?.message || '钱包加载失败')
        : errorMessage(walletResult.reason, '钱包加载失败')
    }
    if (transactionResult.status === 'fulfilled' && transactionResult.value?.code === 200) {
      transactions.value = Array.isArray(transactionResult.value.data) ? transactionResult.value.data : []
    } else {
      transactionError.value = transactionResult.status === 'fulfilled'
        ? (transactionResult.value?.message || '交易记录加载失败')
        : errorMessage(transactionResult.reason, '交易记录加载失败')
    }
  } finally {
    if (requestId === requestSequence) {
      loading.value = false
      refreshing.value = false
    }
  }
}

async function loadWalletOnly() {
  walletError.value = ''
  try {
    const response = await getMyWallet()
    if (response.code !== 200) throw new Error(response.message || '钱包加载失败')
    wallet.value = response.data || {}
  } catch (error) {
    walletError.value = errorMessage(error, '钱包加载失败')
  }
}

async function loadTransactionsOnly() {
  transactionError.value = ''
  try {
    const response = await getMyTransactions()
    if (response.code !== 200) throw new Error(response.message || '交易记录加载失败')
    transactions.value = Array.isArray(response.data) ? response.data : []
  } catch (error) {
    transactionError.value = errorMessage(error, '交易记录加载失败')
  }
}

onMounted(() => loadAll())
</script>

<style scoped>
.wallet-page { width: 100%; }
.balance-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: var(--space-4); }
.balance-card { display: grid; gap: var(--space-2); }
.balance-card p { color: var(--ref-muted); font-size: var(--text-xs); font-weight: 600; }
.balance-card strong { color: var(--ref-ink); font-size: var(--text-2xl); font-weight: 700; line-height: 1.2; font-variant-numeric: tabular-nums; }
.balance-card strong span { margin-right: var(--space-1); color: var(--ref-muted); font-size: var(--text-sm); }
.balance-card small { color: var(--ref-muted); font-size: var(--text-xs); line-height: var(--leading-relaxed); }
.balance-card--primary { border-color: color-mix(in srgb, var(--ref-brand) 34%, var(--ref-line)); background: color-mix(in srgb, var(--ref-brand) 5%, var(--ref-surface)); }
.balance-card--primary strong { color: var(--ref-brand-deep); }
.section-heading { display: flex; align-items: flex-end; justify-content: space-between; gap: var(--space-4); margin-bottom: var(--space-4); }
.section-heading h2 { font-size: var(--text-lg); line-height: var(--leading-tight); }
.section-heading p { margin-top: var(--space-1); color: var(--ref-muted); font-size: var(--text-sm); }
.ledger-list { padding: 0; overflow: hidden; }
.ledger-row { display: flex; align-items: center; justify-content: space-between; gap: var(--space-4); padding: var(--space-4); }
.ledger-row + .ledger-row { border-top: 1px solid var(--ref-line); }
.ledger-row__main { min-width: 0; }
.ledger-row__main strong { font-size: var(--text-sm); }
.ledger-row__main p, .ledger-row__amount p { margin-top: var(--space-1); color: var(--ref-muted); font-size: var(--text-xs); line-height: var(--leading-relaxed); overflow-wrap: anywhere; }
.ledger-row__amount { flex: 0 0 auto; text-align: right; font-variant-numeric: tabular-nums; }
.ledger-row__amount strong { color: var(--ref-ink); font-size: var(--text-sm); }
.ledger-row__amount strong.is-income { color: var(--ref-success); }
.inline-alert { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); padding: var(--space-3) var(--space-4); color: var(--ref-danger); background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface)); border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line)); border-radius: var(--radius-control); }

@media (max-width: 860px) {
  .balance-grid { grid-template-columns: 1fr; }
}
@media (max-width: 600px) {
  .section-heading, .ledger-row { align-items: flex-start; flex-direction: column; }
  .ledger-row__amount { text-align: left; }
}
</style>
