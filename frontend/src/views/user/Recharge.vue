<template>
  <div class="recharge-page section-stack">
    <nav class="breadcrumb" aria-label="面包屑">
      <router-link to="/dashboard">首页</router-link>
      <span aria-hidden="true">/</span>
      <router-link to="/wallet">我的钱包</router-link>
      <span aria-hidden="true">/</span>
      <span>余额充值</span>
    </nav>

    <PageHeader
      title="余额充值"
      description="充值即时到账，可用于寄养下单与上门服务。余额不会过期。"
    >
      <router-link to="/wallet" class="btn btn-secondary">返回钱包</router-link>
    </PageHeader>

    <div class="recharge-grid">
      <section class="card recharge-form-card" aria-label="充值金额">
        <h2 class="recharge-card-title">充值金额</h2>
        <p class="recharge-card-desc">选择一个常用金额，或直接输入需要充值的数额。</p>

        <div class="amount-quick" role="group" aria-label="常用金额">
          <button
            v-for="preset in PRESETS"
            :key="preset"
            type="button"
            class="amount-chip"
            :class="{ 'is-active': amount === preset }"
            @click="amount = preset"
          >¥{{ preset }}</button>
        </div>

        <form class="stack-form" @submit.prevent="submitRecharge">
          <div class="form-group">
            <label for="recharge-amount">自定义金额</label>
            <input
              id="recharge-amount"
              v-model="amount"
              type="number"
              min="0.01"
              step="0.01"
              placeholder="0.00"
            >
            <p class="field-hint">单笔最低 0.01 元，到账后可立即使用。</p>
          </div>

          <div class="form-group">
            <span class="field-label">支付方式</span>
            <div class="method-group" role="group" aria-label="支付方式">
              <button
                v-for="item in METHODS"
                :key="item.value"
                type="button"
                class="method-chip"
                :class="{ 'is-active': method === item.value }"
                @click="method = item.value"
              >{{ item.label }}</button>
            </div>
            <p class="field-hint">{{ methodHint }}</p>
          </div>

          <div class="form-foot">
            <p class="field-hint">充值成功后即时增加余额并生成充值记录。</p>
            <button class="btn btn-primary" type="submit" :disabled="submitting">
              {{ submitting ? '充值中…' : '提交充值' }}
            </button>
          </div>
        </form>
      </section>

      <aside class="card balance-card" aria-label="当前余额">
        <p class="balance-label">当前余额</p>
        <p class="balance-amount">¥ {{ formatMoney(wallet.balance_wsh) }}</p>
        <p class="balance-sub">冻结金额 ¥ {{ formatMoney(wallet.frozen_amount_wsh) }}</p>

        <dl class="fact-list">
          <div>
            <dt>到账时间</dt>
            <dd>充值成功后余额立即更新，无需等待。</dd>
          </div>
          <div>
            <dt>交易记录</dt>
            <dd>每笔充值都会记入流水，可在钱包中随时核对。</dd>
          </div>
          <div>
            <dt>退款去向</dt>
            <dd>订单取消后的退款会退回账户余额，可继续用于下单。</dd>
          </div>
        </dl>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { getMyWallet, rechargeWallet } from '@/api/wallet'
import { useAppStore } from '@/stores/app'
import { formatMoney } from '@/utils/format'

const PRESETS = ['100', '300', '500', '1000']
const METHODS = [
  { value: 'wechat', label: '微信支付', hint: '微信支付仅作为支付渠道展示，确认后统一入账账户余额。' },
  { value: 'alipay', label: '支付宝', hint: '支付宝仅作为支付渠道展示，确认后统一入账账户余额。' },
  { value: 'bank', label: '银行卡', hint: '银行卡仅作为支付渠道展示，确认后统一入账账户余额。' },
]

const appStore = useAppStore()
const wallet = ref({})
const amount = ref('')
const method = ref('wechat')
const submitting = ref(false)

const methodHint = computed(() => METHODS.find((item) => item.value === method.value)?.hint || '')

onMounted(() => loadWallet())

async function loadWallet() {
  try {
    const res = await getMyWallet()
    if (res.code === 200) wallet.value = res.data || {}
  } catch (error) {
    // 余额读取失败不阻塞充值表单，提交后会返回最新余额
  }
}

async function submitRecharge() {
  if (submitting.value) return
  const value = Number(amount.value)
  if (!Number.isFinite(value) || value <= 0) {
    appStore.addToast('请输入大于 0 的充值金额', 'warning')
    return
  }

  submitting.value = true
  try {
    const res = await rechargeWallet({
      amount_wsh: Number(value.toFixed(2)),
      request_id_wsh: `recharge-fe-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
    })
    if (res.code === 200) {
      if (res.data) wallet.value = res.data
      amount.value = ''
      appStore.addToast('充值成功，余额已到账', 'success')
    } else {
      appStore.addToast(res.msg || res.message || '充值失败', 'error')
    }
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '充值失败', 'error')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.recharge-page {
  width: 100%;
  max-width: var(--layout-max);
  margin-inline: auto;
}

.recharge-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(0, 0.75fr);
  gap: var(--space-6);
  align-items: start;
}

.recharge-form-card,
.balance-card {
  display: grid;
  gap: var(--space-4);
}

.recharge-card-title {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 700;
  line-height: var(--leading-tight);
}

.recharge-card-desc {
  margin-top: calc(var(--space-2) * -1);
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.amount-quick,
.method-group {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.amount-chip,
.method-chip {
  height: var(--control-height);
  padding-inline: var(--space-4);
  color: var(--ref-ink-soft);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  font-size: var(--text-sm);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast),
    border-color var(--transition-fast);
}

.amount-chip:hover,
.method-chip:hover {
  background: var(--ref-cream);
  border-color: color-mix(in srgb, var(--ref-ink) 24%, transparent);
}

.amount-chip.is-active,
.method-chip.is-active {
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border-color: var(--ref-brand);
}

.field-label {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  font-weight: 600;
}

.field-hint {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.form-foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.balance-label {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 600;
}

.balance-amount {
  color: var(--ref-brand);
  font-size: var(--text-2xl);
  font-weight: 700;
  line-height: var(--leading-tight);
  font-variant-numeric: tabular-nums;
}

.balance-sub {
  margin-top: calc(var(--space-2) * -1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
}

.fact-list {
  display: grid;
  gap: var(--space-3);
  margin: 0;
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.fact-list dt {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.fact-list dd {
  margin: var(--space-1) 0 0;
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

@media (max-width: 900px) {
  .recharge-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
