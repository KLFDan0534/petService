<template>
  <div class="merchant-statistics">
    <PageHeader title="数据统计" description="收入只算已完成的订单，按服务开始的日期归到当天。" />

    <LoadingSpinner v-if="loading" text="正在算..." />

    <EmptyState
      v-else-if="loadError"
      tone="error"
      icon="!"
      title="统计没有加载出来"
      :description="loadError"
    >
      <button class="btn btn-primary" type="button" @click="loadData">重新加载</button>
    </EmptyState>

    <EmptyState
      v-else-if="!orders.length"
      icon="单"
      title="还没有可以统计的订单"
      description="完成第一单以后，收入和排行会出现在这里。"
    />

    <div v-else class="statistics-body">
      <div class="month-chips" role="group" aria-label="月份">
        <button
          v-for="option in monthOptions"
          :key="option.value ?? 'all'"
          type="button"
          class="month-chip"
          :class="{ 'is-active': month === option.value }"
          :aria-pressed="month === option.value"
          @click="month = option.value"
        >
          {{ option.label }}
        </button>
      </div>

      <div class="statistics-grid">
        <section aria-label="收入与订单分布">
          <h2 class="block-title">已完成的收入</h2>
          <p class="income-value">¥{{ formatMoney(income) }}</p>
          <p class="income-note">
            <template v-if="completedOrders.length">
              完成 {{ completedOrders.length }} 单，平均每单 ¥{{ formatMoney(averagePerOrder) }}
            </template>
            <template v-else>这段时间还没有完成的订单。</template>
          </p>

          <div class="stat-cards">
            <div class="stat-card">
              <div class="stat-value">{{ stats.total_orders_wsh ?? 0 }}</div>
              <div class="stat-label">总订单</div>
            </div>
            <div class="stat-card">
              <div class="stat-value">{{ stats.completed_orders_wsh ?? 0 }}</div>
              <div class="stat-label">已完成</div>
            </div>
            <div class="stat-card">
              <div class="stat-value">{{ stats.active_orders_wsh ?? 0 }}</div>
              <div class="stat-label">进行中</div>
            </div>
          </div>

          <h2 class="block-title distribution-title">订单都到哪一步了</h2>
          <ul class="status-list">
            <li v-for="item in statusDistribution" :key="item.status">
              <router-link :to="{ path: '/merchant/orders', query: { status: item.status } }" class="status-row">
                <span :class="['badge', item.badge]">{{ item.label }}</span>
                <span class="status-count">{{ item.count }} 单</span>
              </router-link>
            </li>
          </ul>
        </section>

        <div class="bars-column">
          <section class="bars-block">
            <h2 class="block-title">每天的收入</h2>
            <ul class="bar-list">
              <li v-for="bar in dailyIncome" :key="bar.name">
                <span class="bar-name">{{ bar.name }}</span>
                <span class="bar-track"><span class="bar-fill" :style="{ width: `${bar.width}%` }" /></span>
                <span class="bar-value">¥{{ formatMoney(bar.value) }}</span>
              </li>
            </ul>
            <p v-if="!dailyIncome.length" class="bars-empty">还没有已完成的订单。</p>
          </section>

          <section class="bars-block">
            <h2 class="block-title">哪项服务最忙</h2>
            <ul class="bar-list">
              <li v-for="bar in serviceRanking" :key="bar.name">
                <span class="bar-name">{{ bar.name }}</span>
                <span class="bar-track"><span class="bar-fill" :style="{ width: `${bar.width}%` }" /></span>
                <span class="bar-value">{{ bar.value }} 单</span>
              </li>
            </ul>
            <p v-if="!serviceRanking.length" class="bars-empty">还没有已完成的订单。</p>
          </section>

          <section class="bars-block">
            <h2 class="block-title">照护师完成的订单</h2>
            <ul class="bar-list">
              <li v-for="bar in keeperRanking" :key="bar.name">
                <span class="bar-name">{{ bar.name }}</span>
                <span class="bar-track"><span class="bar-fill" :style="{ width: `${bar.width}%` }" /></span>
                <span class="bar-value">{{ bar.value }} 单</span>
              </li>
            </ul>
            <p v-if="!keeperRanking.length" class="bars-empty">还没有已完成的订单。</p>
          </section>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import { getMerchantStatistics } from '@/api/statistics'
import { scrollMerchantOrders } from '@/api/order'
import { OrderStatus, getStatusLabel, getStatusBadge } from '@/constants/statusMaps'

const loading = ref(true)
const loadError = ref('')
const stats = ref({})
const orders = ref([])
const month = ref(null)

const monthOptions = computed(() => {
  const months = [...new Set(orders.value
    .map((order) => String(order.start_date_wsh || '').slice(0, 7))
    .filter(Boolean))].sort().reverse()
  return [
    { value: null, label: '全部' },
    ...months.map((value) => ({ value, label: `${value.slice(0, 4)} 年 ${Number(value.slice(5))} 月` })),
  ]
})

const scopedOrders = computed(() => orders.value.filter((order) => (
  !month.value || String(order.start_date_wsh || '').startsWith(month.value)
)))

const completedOrders = computed(() => scopedOrders.value.filter((order) => normalize(order.status_wsh) === 'completed'))

const income = computed(() => completedOrders.value.reduce(
  (sum, order) => sum + Number(order.final_amount_wsh ?? order.total_amount_wsh ?? 0), 0,
))
const averagePerOrder = computed(() => (completedOrders.value.length ? income.value / completedOrders.value.length : 0))

const statusDistribution = computed(() => Object.keys(OrderStatus)
  .map((status) => ({
    status,
    label: getStatusLabel(OrderStatus, status),
    badge: getStatusBadge(OrderStatus, status),
    count: scopedOrders.value.filter((order) => normalize(order.status_wsh) === status).length,
  }))
  .filter((item) => item.count > 0))

function toBars(rows, nameOf, valueOf) {
  const map = new Map()
  rows.forEach((row) => {
    const name = nameOf(row) || '未填写'
    map.set(name, (map.get(name) || 0) + valueOf(row))
  })
  const list = [...map.entries()].map(([name, value]) => ({ name, value }))
  const max = Math.max(...list.map((item) => item.value), 0)
  return list.map((item) => ({ ...item, width: max ? Math.max(4, Math.round((item.value / max) * 100)) : 0 }))
}

const dailyIncome = computed(() => toBars(
  completedOrders.value,
  (order) => String(order.start_date_wsh || '').slice(5, 10),
  (order) => Number(order.final_amount_wsh ?? order.total_amount_wsh ?? 0),
).sort((a, b) => a.name.localeCompare(b.name)))

const serviceRanking = computed(() => toBars(
  completedOrders.value,
  (order) => order.service_name_wsh || '未命名服务',
  () => 1,
).sort((a, b) => b.value - a.value))

const keeperRanking = computed(() => toBars(
  completedOrders.value,
  (order) => order.keeper_name_wsh || '没有指派',
  () => 1,
).sort((a, b) => b.value - a.value))

function normalize(raw) {
  return String(raw ?? '').trim().toLowerCase()
}

function formatMoney(value) {
  const number = Number(value) || 0
  return number.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadData() {
  loading.value = true
  loadError.value = ''
  try {
    const [statsRes, listRes] = await Promise.allSettled([
      getMerchantStatistics(),
      loadAllOrders(),
    ])
    if (statsRes.status === 'fulfilled' && statsRes.value?.code === 200) {
      stats.value = statsRes.value.data || {}
    }
    if (listRes.status === 'fulfilled') {
      orders.value = listRes.value
    } else if (listRes.status === 'rejected') {
      loadError.value = '订单数据没拉到，请稍后重试。'
    }
  } catch (error) {
    loadError.value = error?.message || '网络不可用，请稍后重试。'
  } finally {
    loading.value = false
  }
}

/** 游标翻页把订单拉全，避免只统计前 100 单导致收入和排行口径偏小 */
async function loadAllOrders() {
  const all = []
  let cursor = ''
  let hasMore = true
  const guard = 50   // 上限 50 页，防止游标异常时无限翻页
  for (let guardLeft = guard; guardLeft > 0 && hasMore; guardLeft -= 1) {
    const res = await scrollMerchantOrders({ size: 100, cursor })
    if (res.code !== 200) {
      throw new Error(res.message || '订单数据没拉到')
    }
    const payload = res.data || {}
    const list = Array.isArray(payload.list_wsh) ? payload.list_wsh : []
    all.push(...list)
    cursor = payload.next_cursor_wsh || ''
    hasMore = Boolean(payload.has_more_wsh)
  }
  return all
}

onMounted(loadData)
</script>

<style scoped>
.merchant-statistics {
  display: flex;
  flex-direction: column;
}

.statistics-body {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

/* 界面9 ChoiceChips：可横滑的色块筛选，选中 sun 色块 + 墨色描边 */
.month-chips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.month-chip {
  display: inline-flex;
  height: var(--control-height);
  align-items: center;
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

.month-chip:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

.month-chip.is-active {
  color: var(--on-tint);
  background: var(--tint-sun);
  border-color: var(--ink-outline);
  font-weight: 700;
}

.statistics-grid {
  display: grid;
  gap: var(--space-10);
}

@media (min-width: 1120px) {
  .statistics-grid {
    grid-template-columns: minmax(0, 1fr) minmax(0, 2fr);
  }
}

.block-title {
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-section);
  font-weight: 400;
  line-height: 1.33;
}

.income-value {
  margin-top: var(--space-1);
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: 44px;
  line-height: 56px;
  font-variant-numeric: tabular-nums;
}

.income-note {
  color: var(--ref-ink-soft);
  font-size: var(--text-body);
}

.stat-cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-3);
  margin-top: var(--space-5);
}

.stat-cards .stat-card {
  padding: var(--space-4);
}

.distribution-title {
  margin: var(--space-8) 0 var(--space-3);
}

.status-list {
  border-top: 2px solid var(--ink-outline);
  border-bottom: 2px solid var(--ink-outline);
  list-style: none;
}

.status-list li + li {
  border-top: 2px solid var(--ref-line);
}

.status-row {
  display: flex;
  min-height: var(--control-height);
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-2);
  color: var(--ref-ink);
}

.status-row:hover {
  background: var(--ref-sand);
}

.status-count {
  font-variant-numeric: tabular-nums;
}

.bars-column {
  display: flex;
  flex-direction: column;
  gap: var(--space-10);
}

.bar-list {
  display: grid;
  gap: var(--space-2);
  margin-top: var(--space-3);
  list-style: none;
}

.bar-list li {
  display: grid;
  grid-template-columns: 88px minmax(0, 1fr) auto;
  align-items: center;
  gap: var(--space-3);
}

.bar-name {
  overflow: hidden;
  color: var(--ref-ink);
  font-size: var(--text-note);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bar-track {
  display: block;
  height: 14px;
  overflow: hidden;
  background: var(--ref-sand);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble-sm);
}

.bar-fill {
  display: block;
  height: 100%;
  background: var(--tint-clay);
  border-right: 2px solid var(--ink-outline);
}

.bar-value {
  color: var(--ref-ink);
  font-size: var(--text-note);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.bars-empty {
  margin-top: var(--space-3);
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}
</style>
