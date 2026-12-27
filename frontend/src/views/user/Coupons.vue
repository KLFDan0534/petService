<template>
  <div class="page-shell coupons-page">
    <PageHeader
      title="优惠券"
      description="活动券可在这里领取，会员赠券支付成功后自动到账。每笔订单限用一张。"
    >
      <button type="button" class="btn btn-outline" :disabled="loading" @click="loadAll">
        {{ loading ? '刷新中…' : '刷新' }}
      </button>
    </PageHeader>

    <div class="stat-grid coupon-stats" aria-label="优惠券概览">
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : activeTemplates.length }}</p>
        <p class="stat-label">可领取</p>
      </div>
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : myCoupons.length }}</p>
        <p class="stat-label">我的券包</p>
      </div>
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : availableCount }}</p>
        <p class="stat-label">当前可用</p>
      </div>
    </div>

    <div v-if="loadError" class="inline-alert" role="alert">
      <span>{{ loadError }}</span>
      <button type="button" class="btn btn-sm btn-outline" :disabled="loading" @click="loadAll">重试</button>
    </div>

    <section class="coupon-section" aria-labelledby="claimable-coupons-title">
      <div class="section-heading">
        <div>
          <h2 id="claimable-coupons-title">可领取优惠券</h2>
          <p>领取后进入券包，可在符合条件的订单中使用。</p>
        </div>
      </div>

      <div v-if="loading" class="loading" role="status">
        <LoadingSpinner />
        <span>正在加载优惠券</span>
      </div>

      <EmptyState
        v-else-if="!activeTemplates.length"
        icon="券"
        title="暂无可领取优惠券"
        description="新的活动券会在这里出现，也可以先看看券包里已有的券。"
      >
        <router-link to="/services" class="btn btn-outline">浏览照护服务</router-link>
      </EmptyState>

      <div v-else class="coupon-grid">
        <article v-for="item in activeTemplates" :key="item.id_wsh" class="coupon-card">
          <div class="coupon-face">
            <strong>{{ discountText(item) }}</strong>
            <span>{{ item.name_wsh }}</span>
          </div>
          <div class="coupon-body">
            <p>满 <b>¥{{ money(item.threshold_amount_wsh) }}</b> 可用</p>
            <p>{{ scopeText(item) }}</p>
            <p>有效期至 {{ dateText(item.valid_to_wsh) }}</p>
            <button
              type="button"
              class="btn btn-primary btn-sm coupon-action"
              :disabled="submittingId !== null"
              @click="claim(item)"
            >
              {{ submittingId === item.id_wsh ? '领取中…' : '立即领取' }}
            </button>
          </div>
        </article>
      </div>
    </section>

    <section class="coupon-section" aria-labelledby="my-coupons-title">
      <div class="section-heading">
        <div>
          <h2 id="my-coupons-title">我的券包</h2>
          <p>已锁定的券正在被进行中的订单占用，订单结束后会释放。</p>
        </div>
        <span v-if="!loading" class="badge">{{ myCoupons.length }} 张</span>
      </div>

      <div v-if="loading" class="loading" role="status">
        <LoadingSpinner />
        <span>正在加载券包</span>
      </div>

      <EmptyState
        v-else-if="!myCoupons.length"
        icon="包"
        title="券包还是空的"
        description="领取上方的活动券后，可用券会显示在这里，下单时可选择一张抵扣。"
      />

      <template v-else>
        <div class="coupon-grid">
          <article
            v-for="item in pagedCoupons"
            :key="item.id_wsh"
            class="coupon-card"
            :class="{ 'is-muted': item.status_wsh !== 'available' }"
          >
            <div class="coupon-face">
              <strong>{{ discountText(item) }}</strong>
              <span>{{ item.name_wsh || `优惠券 #${item.id_wsh}` }}</span>
            </div>
            <div class="coupon-body">
              <p>满 <b>¥{{ money(item.threshold_amount_wsh) }}</b> 可用</p>
              <p>{{ scopeText(item) }}</p>
              <p>有效期至 {{ dateText(item.expire_at_wsh) }}</p>
              <span :class="['badge', statusBadge(item.status_wsh)]">
                {{ statusText(item.status_wsh) }}
              </span>
            </div>
          </article>
        </div>

        <PaginationBar
          :page="safePage"
          :page-size="pageSize"
          :total="myCoupons.length"
          :show-page-size="false"
          label="我的优惠券分页"
          @update:page="page = $event"
        />
      </template>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useAppStore } from '@/stores/app'
import { claimCoupon, getActiveCouponTemplates, getMyCoupons } from '@/api/coupon'
import { formatMoney } from '@/utils/format'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'

const PAGE_SIZE = 6

const appStore = useAppStore()
const loading = ref(false)
const loadError = ref('')
const submittingId = ref(null)
const activeTemplates = ref([])
const myCoupons = ref([])
const page = ref(1)
const pageSize = PAGE_SIZE
let requestVersion = 0

const availableCount = computed(
  () => myCoupons.value.filter(coupon => coupon.status_wsh === 'available').length,
)
const pageCount = computed(() => Math.max(1, Math.ceil(myCoupons.value.length / pageSize)))
const safePage = computed(() => Math.min(Math.max(1, page.value), pageCount.value))
const pagedCoupons = computed(() => {
  const start = (safePage.value - 1) * pageSize
  return myCoupons.value.slice(start, start + pageSize)
})

watch(pageCount, (count) => {
  if (page.value > count) page.value = count
})

onMounted(loadAll)

async function loadAll() {
  const version = ++requestVersion
  loading.value = true
  loadError.value = ''
  try {
    const [templatesResult, couponsResult] = await Promise.allSettled([
      getActiveCouponTemplates(),
      getMyCoupons(),
    ])
    if (version !== requestVersion) return

    const errors = []
    if (templatesResult.status === 'fulfilled' && templatesResult.value?.code === 200) {
      activeTemplates.value = Array.isArray(templatesResult.value.data) ? templatesResult.value.data : []
    } else {
      errors.push(errorMessage(templatesResult, '可领取优惠券加载失败'))
    }

    if (couponsResult.status === 'fulfilled' && couponsResult.value?.code === 200) {
      myCoupons.value = Array.isArray(couponsResult.value.data) ? couponsResult.value.data : []
    } else {
      errors.push(errorMessage(couponsResult, '我的优惠券加载失败'))
    }

    loadError.value = errors[0] || ''
  } finally {
    if (version === requestVersion) loading.value = false
  }
}

async function claim(item) {
  if (submittingId.value !== null) return
  submittingId.value = item.id_wsh
  try {
    const response = await claimCoupon(item.id_wsh)
    if (response.code !== 200) {
      throw new Error(response.message || response.msg || '领取失败')
    }
    appStore.addToast('领取成功', 'success')
    await loadAll()
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '领取失败', 'error')
  } finally {
    submittingId.value = null
  }
}

function errorMessage(result, fallback) {
  if (result.status === 'rejected') {
    return result.reason?.response?.data?.message || result.reason?.message || fallback
  }
  return result.value?.message || result.value?.msg || fallback
}

function discountText(item) {
  const amount = item.discount_amount_template_wsh ?? item.discount_amount_wsh
  return `立减 ¥${money(amount)}`
}

function scopeText(item) {
  if (item.source_wsh === 'membership') return '会员赠券 · 全平台'
  return item.scope_type_wsh === 'merchant' ? `商家 #${item.merchant_id_wsh}` : '全平台'
}

function statusText(status) {
  return {
    available: '可用',
    locked: '已锁定',
    used: '已使用',
    expired: '已过期',
  }[status] || status || '-'
}

function statusBadge(status) {
  return {
    available: 'badge-success',
    locked: 'badge-warning',
    used: 'badge-secondary',
    expired: 'badge-danger',
  }[status] || 'badge-secondary'
}

function dateText(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function money(value) {
  return formatMoney(value)
}
</script>

<style scoped>
.coupons-page {
  padding: var(--space-4) 0 var(--space-12);
}

.coupon-stats {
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

.coupon-section {
  margin-top: var(--space-8);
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
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.coupon-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-4);
}

.coupon-card {
  display: flex;
  min-width: 0;
  min-height: 178px;
  overflow: hidden;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-sm);
}

.coupon-card.is-muted {
  opacity: 0.68;
}

.coupon-face {
  display: flex;
  width: 42%;
  flex: 0 0 42%;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-2);
  padding: var(--space-4);
  background: var(--ref-cream);
  border-right: 1px dashed var(--ref-line);
}

.coupon-face strong {
  color: var(--ref-brand-deep);
  font-size: var(--text-lg);
  line-height: var(--leading-tight);
  overflow-wrap: anywhere;
}

.coupon-face span {
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  line-height: var(--leading-normal);
  overflow-wrap: anywhere;
}

.coupon-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
  padding: var(--space-4);
}

.coupon-body p {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-normal);
  overflow-wrap: anywhere;
}

.coupon-body p b {
  color: var(--ref-ink-soft);
  font-weight: 600;
}

.coupon-body > .badge,
.coupon-action {
  align-self: flex-start;
  margin-top: auto;
}

.coupon-action {
  width: 100%;
}

@media (max-width: 900px) {
  .coupon-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .coupon-grid {
    grid-template-columns: 1fr;
  }
}
</style>
