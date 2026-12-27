<template>
  <div class="page-shell">
    <PageHeader title="数据概览" description="平台核心资源、订单处理与收入情况。">
      <button class="btn btn-outline" type="button" :disabled="loading" @click="loadStats">
        {{ loading ? '刷新中…' : '刷新' }}
      </button>
    </PageHeader>

    <div v-if="loadFailed" class="card card--quiet dashboard-error" role="alert">
      <div>
        <strong>统计数据加载失败</strong>
        <p>请检查网络后重试。</p>
      </div>
      <button class="btn btn-outline btn-sm" type="button" :disabled="loading" @click="loadStats">重试</button>
    </div>

    <div v-else class="dashboard-body" :aria-busy="loading || undefined">
      <div class="stat-grid">
        <div v-for="item in summaryCards" :key="item.label" class="stat-card">
          <div class="stat-value">{{ item.value }}</div>
          <div class="stat-label">{{ item.label }}</div>
        </div>
      </div>

      <section class="dashboard-grid">
        <div class="card dashboard-panel">
          <div class="panel-heading">
            <h2>业务规模</h2>
            <span>核心资源占比</span>
          </div>
          <div class="bar-chart">
            <div v-for="item in scaleBars" :key="item.label" class="bar-row">
              <span>{{ item.label }}</span>
              <div class="bar-track">
                <div class="bar-fill" :style="{ width: item.percent + '%' }"></div>
              </div>
              <strong>{{ item.value }}</strong>
            </div>
          </div>
        </div>

        <div class="card dashboard-panel">
          <div class="panel-heading">
            <h2>订单处理</h2>
            <span>完成率 / 待处理</span>
          </div>
          <div class="order-chart">
            <!-- 圆环画多少由 CSS 变量 --done 决定，把 0~100 的数字直接塞进去即可 -->
            <div class="donut" :style="{ '--done': completedRate + '%' }">
              <strong>{{ completedRate }}%</strong>
              <span>完成率</span>
            </div>
            <div class="order-metrics">
              <div><span class="legend-dot done"></span>已完成 {{ stats.completed_orders_wsh || 0 }}</div>
              <div><span class="legend-dot pending"></span>待处理 {{ stats.pending_orders_wsh || 0 }}</div>
              <div><span class="legend-dot total"></span>总订单 {{ stats.total_orders_wsh || 0 }}</div>
            </div>
          </div>
        </div>

        <div class="card dashboard-panel revenue-panel">
          <div class="panel-heading">
            <h2>收入概览</h2>
            <span>有效订单汇总</span>
          </div>
          <div class="revenue-total">¥{{ formatNumber(stats.total_revenue_wsh || 0) }}</div>
          <p>单均收入 ¥{{ avgOrderRevenue }}</p>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import { getAdminStatistics } from '@/api/statistics'
import { formatNumber } from '@/utils/format'

const route = useRoute()
// 统计接口返回的数字统一放在这里，卡片和图表都从它取
const stats = ref({})
const loading = ref(false)
const loadFailed = ref(false)

// 顶部八张概览卡片
const summaryCards = computed(() => [
  { label: '总用户', value: stats.value.total_users_wsh || 0 },
  { label: '商家', value: stats.value.total_merchants_wsh || 0 },
  { label: '寄养员', value: stats.value.total_keepers_wsh || 0 },
  { label: '宠物', value: stats.value.total_pets_wsh || 0 },
  { label: '订单', value: stats.value.total_orders_wsh || 0 },
  { label: '已完成', value: stats.value.completed_orders_wsh || 0 },
  { label: '总收入', value: `¥${formatNumber(stats.value.total_revenue_wsh || 0)}` },
  { label: '待处理', value: stats.value.pending_orders_wsh || 0 },
])

// 横条长度按四项中的最大值计算
const scaleBars = computed(() => {
  const rows = [
    { label: '用户', value: Number(stats.value.total_users_wsh || 0) },
    { label: '商家', value: Number(stats.value.total_merchants_wsh || 0) },
    { label: '寄养员', value: Number(stats.value.total_keepers_wsh || 0) },
    { label: '宠物', value: Number(stats.value.total_pets_wsh || 0) },
  ]
  const max = Math.max(...rows.map(item => item.value), 1)
  return rows.map(item => ({ ...item, percent: Math.round((item.value / max) * 100) }))
})

// 完成率 = 已完成 ÷ 总订单，总数为 0 时避免出现 NaN
const completedRate = computed(() => {
  const total = Number(stats.value.total_orders_wsh || 0)
  if (!total) return 0
  return Math.round((Number(stats.value.completed_orders_wsh || 0) / total) * 100)
})

// 单均收入，没有订单就显示 0.00
const avgOrderRevenue = computed(() => {
  const total = Number(stats.value.total_orders_wsh || 0)
  if (!total) return '0.00'
  return formatNumber(Number(stats.value.total_revenue_wsh || 0) / total)
})

onMounted(loadStats)

// 路由复用时（例如只改 query）重新拉取，避免停留在旧数据
watch(() => route?.fullPath, (next, prev) => {
  if (prev && next !== prev && route?.name === 'AdminDashboard') loadStats()
})

async function loadStats() {
  if (loading.value) return
  loading.value = true
  loadFailed.value = false
  try {
    const response = await getAdminStatistics()
    if (response.code !== 200) throw new Error(response.message || '统计数据加载失败')
    stats.value = response.data || {}
  } catch {
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.dashboard-error {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
}

.dashboard-error strong {
  display: block;
  color: var(--ref-ink);
  font-size: var(--text-sm);
}

.dashboard-error p {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.dashboard-body {
  display: grid;
  gap: var(--space-4);
}

.dashboard-grid {
  display: grid;
  gap: var(--space-4);
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.dashboard-panel {
  display: grid;
  align-content: start;
  gap: var(--space-4);
}

.panel-heading {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
}

.panel-heading h2 {
  font-size: var(--text-base);
  font-weight: 600;
}

.panel-heading span,
.revenue-panel p {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.bar-chart,
.order-metrics {
  display: grid;
  gap: var(--space-3);
}

.bar-row {
  display: grid;
  align-items: center;
  gap: var(--space-3);
  grid-template-columns: 56px minmax(0, 1fr) 56px;
}

.bar-row span {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.bar-row strong {
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
  text-align: right;
}

.bar-track {
  height: 8px;
  overflow: hidden;
  background: var(--ref-sand);
  border-radius: var(--radius-full);
}

.bar-fill {
  height: 100%;
  background: var(--ref-brand);
  border-radius: inherit;
}

.order-chart {
  display: grid;
  align-items: center;
  gap: var(--space-5);
  grid-template-columns: 112px minmax(0, 1fr);
}

.donut {
  display: flex;
  aspect-ratio: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(circle at center, var(--ref-surface) 0 58%, transparent 59%),
    conic-gradient(var(--ref-brand) var(--done), var(--ref-sand) 0);
  border-radius: 50%;
}

.donut strong {
  color: var(--ref-brand-deep);
  font-size: var(--text-xl);
  font-variant-numeric: tabular-nums;
}

.donut span {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.order-metrics {
  font-size: var(--text-sm);
}

.legend-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  margin-right: var(--space-2);
  border-radius: 50%;
}

.legend-dot.done { background: var(--ref-brand); }
.legend-dot.pending { background: var(--ref-warning); }
.legend-dot.total { background: var(--ref-moss); }

.revenue-total {
  color: var(--ref-ink);
  font-size: var(--text-2xl);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

@media (max-width: 1100px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}
</style>
