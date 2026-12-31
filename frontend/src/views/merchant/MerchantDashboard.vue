<template>
  <div class="merchant-dashboard">
    <PageHeader title="工作台" description="先接单，再看今天谁要来。" />

    <LoadingSpinner v-if="loading" text="正在取数据..." />

    <div v-else-if="loadError" class="state-block">
      <EmptyState tone="error" icon="!" title="工作台没有加载出来" :description="loadError">
        <button class="btn btn-primary" type="button" @click="loadDashboard">重新加载</button>
      </EmptyState>
    </div>

    <div v-else class="dashboard-grid">
      <section class="todo-panel" aria-label="等你处理">
        <h2 class="section-title">等你处理</h2>
        <ul v-if="todos.length" class="todo-list">
          <li v-for="item in todos" :key="item.label">
            <router-link :to="item.to" class="todo-item">
              <span class="todo-count">{{ item.count }}</span>
              <span class="todo-label">{{ item.label }}</span>
              <span class="todo-go">去处理</span>
            </router-link>
          </li>
        </ul>
        <p v-else class="todo-empty">都处理完了，去摸摸狗吧。</p>

        <dl class="store-facts">
          <div>
            <dt>门店</dt>
            <dd>{{ store?.name_wsh || '还没有门店资料' }}</dd>
          </div>
          <div>
            <dt>营业方式</dt>
            <dd>
              <router-link to="/merchant/business-hours" class="text-link">
                {{ storeModeLabel }}
              </router-link>
            </dd>
          </div>
          <div>
            <dt>在店宠物</dt>
            <dd>{{ hereCount }} 只</dd>
          </div>
        </dl>
      </section>

      <section class="schedule-panel" aria-label="店里的安排">
        <div class="schedule-head">
          <h2 class="section-title">店里的安排</h2>
          <router-link to="/merchant/orders" class="text-link">看全部订单</router-link>
        </div>

        <DataTable
          v-if="scheduleRows.length"
          :columns="scheduleColumns"
          :data="scheduleRows"
          row-key="id_wsh"
          empty-text="还没有安排"
        />
        <p v-else class="schedule-empty">还没有安排。接了单，宠物就会出现在这里。</p>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import DataTable from '@/components/common/DataTable.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import { getMyMerchant } from '@/api/merchant'
import { scrollMerchantOrders, getMerchantOrderStats } from '@/api/order'
import { getMerchantPendingKeepers } from '@/api/keeper'
import { getPendingCustomerServiceApplications } from '@/api/merchantCustomerService'
import { OrderStatus, MerchantStoreMode, getStatusLabel, getStatusBadge } from '@/constants/statusMaps'

const loading = ref(true)
const loadError = ref('')
const store = ref(null)
const orders = ref([])
const statusCounts = ref({})
const pendingKeepers = ref(0)
const pendingStaff = ref(0)

const storeModeLabel = computed(() => getStatusLabel(MerchantStoreMode, store.value?.store_mode_wsh) || '未设置')

// 在店宠物：已接收 + 服务中的订单里的宠物（按宠物去重）
const hereOrders = computed(() => orders.value.filter(
  (order) => ['received', 'in_progress'].includes(normalizeStatus(order.status_wsh)),
))
const hereCount = computed(() => new Set(hereOrders.value.map((order) => order.pet_id_wsh || order.pet_name_wsh)).size)

const todos = computed(() => {
  const paid = Number(statusCounts.value?.paid) || 0
  const refunding = Number(statusCounts.value?.refunding) || 0
  const list = [
    { label: '等着接单', count: paid, to: '/merchant/orders' },
    { label: '退款申请', count: refunding, to: '/merchant/refunds' },
    { label: '照护师申请', count: pendingKeepers.value, to: '/merchant/keepers' },
    { label: '客服申请', count: pendingStaff.value, to: '/merchant/customer-service' },
  ]
  return list.filter((item) => item.count > 0)
})

const scheduleColumns = [
  { label: '开始日期', key: 'start_date_wsh' },
  { label: '宠物', key: 'pet_name_wsh' },
  { label: '主人', key: 'owner_name_wsh' },
  { label: '服务', key: 'service_name_wsh' },
  { label: '照护师', key: 'keeper_name_wsh' },
  { label: '要留意', key: 'remark_wsh' },
  { label: '状态', key: 'status' },
]

// 店里的安排：已支付待接单、待接收、已接收、服务中的订单，按开始日期升序
const scheduleRows = computed(() => orders.value
  .filter((order) => ['paid', 'confirmed', 'received', 'in_progress'].includes(normalizeStatus(order.status_wsh)))
  .slice()
  .sort((a, b) => String(a.start_date_wsh || '').localeCompare(String(b.start_date_wsh || '')))
  .map((order) => {
    const status = normalizeStatus(order.status_wsh)
    return {
      ...order,
      start_date_wsh: order.start_date_wsh || '-',
      pet_name_wsh: order.pet_name_wsh || `#${order.pet_id_wsh || '-'}`,
      owner_name_wsh: order.owner_name_wsh || '-',
      service_name_wsh: order.service_name_wsh || '寄养服务',
      keeper_name_wsh: order.keeper_name_wsh || '还没指派',
      remark_wsh: order.remark_wsh || '—',
      status: { label: getStatusLabel(OrderStatus, status), badge: getStatusBadge(OrderStatus, status) },
    }
  }))

function normalizeStatus(raw) {
  return String(raw ?? '').trim().toLowerCase()
}

async function loadDashboard() {
  loading.value = true
  loadError.value = ''
  try {
    const [storeRes, orderRes, statsRes, keeperRes, staffRes] = await Promise.allSettled([
      getMyMerchant(),
      scrollMerchantOrders({ size: 100 }),
      getMerchantOrderStats(),
      getMerchantPendingKeepers(),
      getPendingCustomerServiceApplications(),
    ])

    if (storeRes.status === 'fulfilled' && storeRes.value?.code === 200) {
      store.value = storeRes.value.data || null
    }
    if (orderRes.status === 'fulfilled' && orderRes.value?.code === 200) {
      const payload = orderRes.value.data || {}
      orders.value = Array.isArray(payload.list_wsh) ? payload.list_wsh : []
    }
    if (statsRes.status === 'fulfilled' && statsRes.value?.code === 200) {
      statusCounts.value = statsRes.value.data || {}
    }
    if (keeperRes.status === 'fulfilled' && keeperRes.value?.code === 200) {
      pendingKeepers.value = (keeperRes.value.data || []).length
    }
    if (staffRes.status === 'fulfilled' && staffRes.value?.code === 200) {
      pendingStaff.value = (staffRes.value.data || []).length
    }

    // 商家资料拿不到不算致命，其他区块照常展示
    if (storeRes.status === 'rejected' && orderRes.status === 'rejected') {
      loadError.value = '网络不可用，请稍后重试。'
    }
  } catch (error) {
    loadError.value = error?.message || '网络不可用，请稍后重试。'
  } finally {
    loading.value = false
  }
}

onMounted(loadDashboard)
</script>

<style scoped>
.merchant-dashboard {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.dashboard-grid {
  display: grid;
  gap: var(--space-10);
}

@media (min-width: 1120px) {
  .dashboard-grid {
    grid-template-columns: 300px minmax(0, 1fr);
  }
}

.section-title {
  margin-bottom: var(--space-3);
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-section);
  font-weight: 400;
  line-height: 1.33;
}

/* 等你处理：界面9 分隔列表 */
.todo-list {
  border-top: 2px solid var(--ink-outline);
  border-bottom: 2px solid var(--ink-outline);
  list-style: none;
}

.todo-list li + li {
  border-top: 2px solid var(--ref-line);
}

.todo-item {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  min-height: var(--control-height);
  padding: var(--space-2);
  color: var(--ref-ink);
}

.todo-item:hover {
  background: var(--ref-sand);
}

.todo-count {
  width: 40px;
  flex: 0 0 40px;
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-title);
  line-height: 1;
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.todo-label {
  font-weight: 700;
}

.todo-go {
  margin-left: auto;
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}

.todo-empty,
.schedule-empty {
  padding: var(--space-6) 0;
  color: var(--ref-ink-soft);
  border-top: 2px solid var(--ink-outline);
  border-bottom: 2px solid var(--ink-outline);
}

.store-facts {
  margin-top: var(--space-6);
  display: grid;
  gap: var(--space-1);
  padding: 0 var(--space-2);
}

.store-facts div {
  display: flex;
  justify-content: space-between;
  gap: var(--space-4);
}

.store-facts dt {
  color: var(--ref-ink-soft);
}

.store-facts dd {
  margin: 0;
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.text-link {
  color: var(--ref-ink);
  font-weight: 700;
  text-decoration: underline;
  text-underline-offset: 4px;
}

.text-link:hover {
  color: var(--ref-brand-deep);
}

.schedule-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-4);
}

.state-block {
  max-width: 720px;
}
</style>
