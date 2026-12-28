<template>
  <div class="orders-page">
    <PageHeader title="我的订单" :description="summaryText">
      <button class="btn btn-secondary" type="button" :disabled="loading" @click="loadOrders(true)">
        <AppIcon aria-hidden="true"><Refresh /></AppIcon>
        {{ loading ? '同步中…' : '刷新订单' }}
      </button>
    </PageHeader>

    <section
      v-if="activeStay && !loading"
      class="card active-stay"
      :aria-label="`${activeStay.pet_name_wsh || '宠物'} 正在寄养中`"
    >
      <div class="active-stay__media">
        <MediaWithFallback
          :src="activeStayCover(activeStay)"
          :alt="`${activeStay.pet_name_wsh || '宠物'} 的寄养实拍`"
          :placeholder="''"
          :fallback-src="HERO_IMAGE"
        />
      </div>
      <div class="active-stay__body">
        <div class="active-stay__heading">
          <span class="badge badge-primary">{{ activeStayLabel(activeStay) }}</span>
          <h2>{{ activeStay.pet_name_wsh || '宠物' }}正在{{ activeStay.merchant_name_wsh || '门店' }}</h2>
          <p>
            {{ activeStay.service_name_wsh || '宠物寄养服务' }}
            <span v-if="activeStay.keeper_name_wsh">· {{ activeStay.keeper_name_wsh }}</span>
            <span v-if="activeStay.received_at_wsh">· {{ formatDateTime(activeStay.received_at_wsh, { format: 'compact' }) }} 入住</span>
          </p>
        </div>
        <div class="active-stay__progress">
          <div class="active-stay__progress-label">
            <span>第 <strong>{{ stayElapsed }}</strong> 天 / 共 <strong>{{ stayTotal }}</strong> 天</span>
            <button class="btn btn-sm btn-secondary" type="button" @click="handleViewDetail(activeStay)">
              查看服务动态
            </button>
          </div>
          <div class="progress-track" aria-hidden="true">
            <span :style="{ width: `${stayRatio * 100}%` }" />
          </div>
        </div>
      </div>
    </section>

    <section class="card card--quiet orders-controls" aria-label="订单筛选">
      <div class="order-tabs" role="tablist" aria-label="订单分类">
        <button
          v-for="group in GROUPS"
          :key="group.key"
          type="button"
          role="tab"
          class="order-tab"
          :class="{ 'is-active': activeTab === group.key }"
          :aria-selected="activeTab === group.key"
          :disabled="loading"
          @click="selectGroup(group.key)"
        >
          {{ group.label }}
          <span>{{ groupCount(group.key) }}</span>
        </button>
      </div>

      <div v-if="activeGroupSubStatuses.length" class="status-filters" aria-label="细分状态">
        <span>状态</span>
        <button
          type="button"
          class="filter-chip"
          :class="{ 'is-active': !activeStatus }"
          :aria-pressed="!activeStatus"
          @click="activeStatus = ''"
        >不限</button>
        <button
          v-for="entry in activeGroupSubStatuses"
          :key="entry.key"
          type="button"
          class="filter-chip"
          :class="{ 'is-active': activeStatus === entry.key }"
          :aria-pressed="activeStatus === entry.key"
          @click="activeStatus = activeStatus === entry.key ? '' : entry.key"
        >{{ entry.label }}</button>
      </div>

      <div class="toolbar orders-toolbar">
        <div class="toolbar__group orders-toolbar__filters">
          <label class="search-field">
            <AppIcon aria-hidden="true"><Search /></AppIcon>
            <span class="sr-only">搜索订单</span>
            <input
              v-model.trim="searchQuery"
              type="search"
              :disabled="loading"
              placeholder="搜索订单号、宠物、门店"
              autocomplete="off"
            >
            <button v-if="searchQuery" type="button" aria-label="清除搜索" @click="searchQuery = ''">
              <AppIcon aria-hidden="true"><Close /></AppIcon>
            </button>
          </label>
          <select v-model="sortKey" :disabled="loading" aria-label="排序方式">
            <option v-for="opt in SORT_OPTIONS" :key="opt.key" :value="opt.key">{{ opt.label }}</option>
          </select>
          <select v-model.number="pageSize" :disabled="loading" aria-label="每页条数">
            <option v-for="n in pageSizes" :key="n" :value="n">{{ n }} 条/页</option>
          </select>
        </div>
        <button v-if="hasFilters" type="button" class="btn btn-secondary btn-sm" @click="clearFilters">
          重置筛选
        </button>
      </div>
    </section>

    <section id="orders-list" class="orders-list-area" aria-label="订单列表" :aria-busy="loading">
      <LoadingSpinner v-if="loading && !orders.length" text="正在加载订单…" />

      <EmptyState v-else-if="loadError && !orders.length" icon="!" title="订单加载失败" :description="loadError">
        <button class="btn btn-primary" type="button" @click="loadOrders(true)">重新加载</button>
      </EmptyState>

      <EmptyState
        v-else-if="!orders.length"
        icon="单"
        title="还没有订单"
        description="下单后的进度、实拍与日报都会出现在这里。"
      >
        <router-link to="/services" class="btn btn-primary">浏览照护服务</router-link>
        <router-link to="/" class="btn btn-secondary">了解服务流程</router-link>
      </EmptyState>

      <EmptyState
        v-else-if="!filteredOrders.length"
        icon="无"
        title="没有符合条件的订单"
        description="换个关键词，或者重置筛选查看完整订单记录。"
      >
        <button class="btn btn-secondary" type="button" @click="clearFilters">重置筛选</button>
      </EmptyState>

      <template v-else>
        <div v-if="loadError" class="inline-alert" role="alert">
          <span>{{ loadError }}</span>
          <button class="btn btn-sm btn-secondary" type="button" @click="loadOrders(true)">重试</button>
        </div>
        <div class="orders-list">
          <OrderCard
            v-for="o in filteredOrders"
            :key="`${viewKey}-${o.id_wsh}`"
            :order="o"
            :now-ms="nowMs"
            :processing="processingOrderId === o.id_wsh"
            @cancel="showCancel = o"
            @pay="handlePay(o)"
            @review="showReview = o"
            @viewDetail="handleViewDetail(o)"
          />
        </div>
        <div class="orders-pager">
          <p>已加载 {{ filteredOrders.length }} / 共 {{ totalCount }} 张订单</p>
          <button
            v-if="hasMore"
            class="btn btn-primary"
            type="button"
            :disabled="loadingMore"
            @click="loadMore"
          >{{ loadingMore ? '加载中…' : '加载更多' }}</button>
          <span v-else>已经到底了</span>
        </div>
      </template>
    </section>

    <ReviewDialog v-if="showReview" :order="showReview" @close="showReview = null" @reviewed="loadOrders(true)" />
    <CancelOrderDialog
      :visible="!!showCancel"
      :order="showCancel"
      :loading="showCancel && processingOrderId === showCancel.id_wsh"
      @close="showCancel = null"
      @cancel="handleCancel"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Close, Refresh, Search } from '@element-plus/icons-vue'
import { parseImages } from '@/utils/media'
import { HERO_IMAGE } from '@/data/localPhotos'
import { useAppStore } from '@/stores/app'
import OrderCard from '@/components/order/OrderCard.vue'
import ReviewDialog from '@/components/order/ReviewDialog.vue'
import CancelOrderDialog from '@/components/order/CancelOrderDialog.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { scrollMyOrders, getMyOrderStats, cancelOrder as apiCancelOrder } from '@/api/order'
import { getServiceDetail } from '@/api/service'
import { PAYMENT_TIMEOUT_REFRESH_INTERVAL_MS, hasExpiredPaymentTimeout } from '@/utils/orderPaymentTimeout'
import { formatDateTime } from '@/utils/format'

const router = useRouter()
const appStore = useAppStore()

const orders = ref([])
const loading = ref(true)
const loadError = ref('')
const activeTab = ref('all')
const activeStatus = ref('')
const searchQuery = ref('')
const sortKey = ref('recent')
const cursor = ref('')
const hasMore = ref(false)
const loadingMore = ref(false)
const pageSize = ref(20)
const pageSizes = [20, 50, 100]
const statusCounts = ref({})
const showReview = ref(null)
const showCancel = ref(null)
const nowMs = ref(Date.now())
const processingOrderId = ref(null)
let countdownTimer = null
let nextPaymentTimeoutRefreshAt = 0
let requestSequence = 0
let loadedViewKey = ''

const GROUPS = [
  { key: 'all', label: '全部', statuses: [] },
  { key: 'todo', label: '待处理', statuses: ['pending', 'paid', 'confirmed'] },
  { key: 'active', label: '寄养中', statuses: ['received', 'in_progress'] },
  { key: 'completed', label: '已完成', statuses: ['completed'] },
  { key: 'closed', label: '已关闭', statuses: ['cancelled', 'refunding', 'refunded'] },
]
const STATUS_LABELS = {
  pending: '待付款', paid: '已支付', confirmed: '待接收', received: '已接收',
  in_progress: '服务中', completed: '已完成', cancelled: '已取消',
  refunding: '退款中', refunded: '已退款',
}
const SORT_OPTIONS = [
  { key: 'recent', label: '最近下单' },
  { key: 'schedule', label: '服务时间' },
  { key: 'amount', label: '金额从高到低' },
]

const activeGroup = computed(() => GROUPS.find(group => group.key === activeTab.value) || GROUPS[0])
const statsTotal = computed(() => Object.values(statusCounts.value || {}).reduce((sum, value) => sum + (Number(value) || 0), 0))
const totalCount = computed(() => Math.max(statsTotal.value, orders.value.length))
const pendingCount = computed(() => (
  Number(statusCounts.value?.pending)
  || orders.value.filter(order => order.status_wsh === 'pending').length
))
const activeGroupSubStatuses = computed(() => {
  const statuses = activeGroup.value.statuses
  if (!statuses.length) return []
  const present = statuses.filter(key => (Number(statusCounts.value?.[key]) || 0) > 0)
  return present.length > 1 ? present.map(key => ({ key, label: STATUS_LABELS[key] })) : []
})
const activeStay = computed(() => orders.value.find(order => ['in_progress', 'received'].includes(order.status_wsh)) || null)
const stayTotal = computed(() => {
  const order = activeStay.value
  return order ? Math.max(nightsBetween(order.start_date_wsh, order.end_date_wsh), 1) : 1
})
const stayElapsed = computed(() => {
  const order = activeStay.value
  const start = order?.start_date_wsh ? new Date(order.start_date_wsh).getTime() : NaN
  return Number.isNaN(start) ? 1 : clamp(Math.ceil((nowMs.value - start) / 86400000), 1, stayTotal.value)
})
const stayRatio = computed(() => clamp(stayElapsed.value / stayTotal.value, 0.06, 1))
const filteredOrders = computed(() => {
  let list = orders.value
  const keyword = searchQuery.value.trim().toLocaleLowerCase()
  if (keyword) {
    list = list.filter(order => [
      order.order_no_wsh, order.service_name_wsh, order.merchant_name_wsh,
      order.keeper_name_wsh, order.pet_name_wsh, order.pet_breed_wsh,
    ].filter(Boolean).some(field => String(field).toLocaleLowerCase().includes(keyword)))
  }
  const sorted = [...list]
  if (sortKey.value === 'recent') {
    sorted.sort((a, b) => time(b.created_at_wsh) - time(a.created_at_wsh) || (Number(b.id_wsh) || 0) - (Number(a.id_wsh) || 0))
  } else if (sortKey.value === 'schedule') {
    sorted.sort((a, b) => time(a.start_date_wsh) - time(b.start_date_wsh))
  } else {
    sorted.sort((a, b) => orderAmount(b) - orderAmount(a))
  }
  return sorted
})
const hasFilters = computed(() => Boolean(searchQuery.value || activeStatus.value || activeTab.value !== 'all' || sortKey.value !== 'recent'))
const viewKey = computed(() => `${activeTab.value}-${activeStatus.value}-${pageSize.value}`)
const summaryText = computed(() => {
  if (loading.value && !orders.value.length) return '正在同步你的订单记录…'
  if (!totalCount.value) return '下单后，订单进度、实拍与费用都会集中在这里。'
  const parts = [`共 ${totalCount.value} 张订单`]
  if (groupCount('active')) parts.push(`${groupCount('active')} 张正在寄养`)
  if (pendingCount.value) parts.push(`${pendingCount.value} 张待付款`)
  return parts.join('，')
})

function groupCount(groupKey) {
  const group = GROUPS.find(item => item.key === groupKey)
  if (groupKey === 'all') return totalCount.value
  const statsCount = (group?.statuses || []).reduce((sum, key) => sum + (Number(statusCounts.value?.[key]) || 0), 0)
  if (statsCount || statsTotal.value) return statsCount
  return orders.value.filter(order => group?.statuses?.includes(order.status_wsh)).length
}

function currentStatusParam() {
  if (activeStatus.value) return activeStatus.value
  return activeGroup.value.statuses.join(',')
}

function selectGroup(key) {
  activeTab.value = key
  activeStatus.value = ''
}

function clearFilters() {
  activeTab.value = 'all'
  activeStatus.value = ''
  searchQuery.value = ''
  sortKey.value = 'recent'
}

async function loadOrders(refreshStats = false) {
  const requestId = ++requestSequence
  const view = viewKey.value
  loadingMore.value = false
  if (loadedViewKey && loadedViewKey !== view) {
    orders.value = []
    cursor.value = ''
    hasMore.value = false
  }
  loading.value = true
  loadError.value = ''
  try {
    const params = { size: pageSize.value }
    const status = currentStatusParam()
    if (status) params.status = status
    const statsPromise = refreshStats
      ? getMyOrderStats().catch(() => null)
      : Promise.resolve(null)
    const [listRes, statsRes] = await Promise.all([scrollMyOrders(params), statsPromise])
    if (requestId !== requestSequence) return
    if (listRes.code !== 200) {
      loadError.value = listRes.message || '订单加载失败'
      return
    }
    const payload = listRes.data || {}
    const list = Array.isArray(payload.list_wsh) ? payload.list_wsh : []
    await enrichServiceImages(list)
    if (requestId !== requestSequence) return
    orders.value = list
    cursor.value = payload.next_cursor_wsh || ''
    hasMore.value = Boolean(payload.has_more_wsh)
    loadedViewKey = view
    if (statsRes?.code === 200) statusCounts.value = statsRes.data || {}
  } catch (error) {
    if (requestId !== requestSequence) return
    loadError.value = error?.message || '订单加载失败，请检查网络连接后重试'
  } finally {
    if (requestId === requestSequence) loading.value = false
  }
}

async function loadMore() {
  if (loadingMore.value || loading.value || !hasMore.value) return
  const requestId = requestSequence
  const view = loadedViewKey
  loadingMore.value = true
  try {
    const params = { size: pageSize.value, cursor: cursor.value }
    const status = currentStatusParam()
    if (status) params.status = status
    const res = await scrollMyOrders(params)
    if (requestId !== requestSequence || view !== loadedViewKey) return
    if (res.code !== 200) throw new Error(res.message || '加载更多失败')
    const payload = res.data || {}
    const list = Array.isArray(payload.list_wsh) ? payload.list_wsh : []
    await enrichServiceImages(list)
    if (requestId !== requestSequence || view !== loadedViewKey) return
    orders.value = [...orders.value, ...list]
    cursor.value = payload.next_cursor_wsh || ''
    hasMore.value = Boolean(payload.has_more_wsh)
  } catch (error) {
    appStore.addToast(error?.message || '加载更多失败', 'error')
  } finally {
    if (requestId === requestSequence) loadingMore.value = false
  }
}

watch([activeTab, activeStatus, pageSize], () => {
  loadOrders(false)
})

async function enrichServiceImages(orderList) {
  const missingIds = [...new Set(orderList.filter(order => !order.service_images_wsh && order.service_id_wsh).map(order => order.service_id_wsh))]
  if (!missingIds.length) return
  try {
    const details = await Promise.all(missingIds.map(id => getServiceDetail(id).catch(() => null)))
    const serviceImages = new Map()
    details.forEach((response, index) => {
      if (response?.code === 200 && response.data?.images_wsh) serviceImages.set(missingIds[index], response.data.images_wsh)
    })
    orderList.forEach(order => {
      if (!order.service_images_wsh && serviceImages.has(order.service_id_wsh)) {
        order.service_images_wsh = serviceImages.get(order.service_id_wsh)
      }
    })
  } catch { /* 图片补全失败不影响订单主体 */ }
}

function refreshExpiredPaymentOrders() {
  if (loading.value || nowMs.value < nextPaymentTimeoutRefreshAt || !hasExpiredPaymentTimeout(orders.value, nowMs.value)) return
  nextPaymentTimeoutRefreshAt = nowMs.value + PAYMENT_TIMEOUT_REFRESH_INTERVAL_MS
  void loadOrders(true)
}

function handleViewDetail(order) {
  if (order?.id_wsh) router.push({ name: 'OrderDetail', params: { id: order.id_wsh } })
}

function handlePay(order) {
  router.push({ name: 'Payments', query: { orderId: order.id_wsh } })
}

async function handleCancel(order) {
  if (!order?.id_wsh || processingOrderId.value) return
  processingOrderId.value = order.id_wsh
  try {
    const response = await apiCancelOrder({ order_id_wsh: order.id_wsh })
    appStore.addToast(response.code === 200 ? '订单已取消' : (response.message || '取消失败'), response.code === 200 ? 'success' : 'error')
  } catch (error) {
    appStore.addToast(error?.message || '取消失败', 'error')
  } finally {
    processingOrderId.value = null
    showCancel.value = null
    await loadOrders(true)
  }
}

function activeStayLabel(order) { return STATUS_LABELS[order.status_wsh] || '寄养中' }
function activeStayCover(order) { return parseImages(order.service_images_wsh)[0] || order.start_photo_wsh || '' }
function nightsBetween(start, end) {
  const from = new Date(start).getTime()
  const to = new Date(end).getTime()
  return Number.isNaN(from) || Number.isNaN(to) || to <= from ? 0 : Math.round((to - from) / 86400000)
}
function clamp(value, min, max) { return Math.min(Math.max(value, min), max) }
function time(value) { const stamp = value ? new Date(value).getTime() : NaN; return Number.isNaN(stamp) ? 0 : stamp }
function orderAmount(order) { return Number(order.final_amount_wsh ?? order.total_amount_wsh ?? order.settlement_amount_wsh ?? 0) || 0 }

onMounted(async () => {
  countdownTimer = window.setInterval(() => {
    nowMs.value = Date.now()
    refreshExpiredPaymentOrders()
  }, 1000)
  await loadOrders(true)
})

onUnmounted(() => {
  if (countdownTimer) window.clearInterval(countdownTimer)
})
</script>

<style scoped>
.orders-page { width: 100%; min-width: 0; }
.active-stay { display: grid; gap: var(--space-5); padding: 0; overflow: hidden; }
.active-stay__media { min-height: 200px; background: var(--ref-sand); }
.active-stay__media :deep(img), .active-stay__media :deep(.media-fallback) { width: 100%; height: 100%; object-fit: cover; }
.active-stay__body { display: grid; gap: var(--space-5); padding: var(--space-5); }
.active-stay__heading { display: grid; justify-items: start; gap: var(--space-2); }
.active-stay__heading h2 { font-size: var(--text-lg); line-height: var(--leading-tight); }
.active-stay__heading p { color: var(--ref-muted); font-size: var(--text-xs); line-height: var(--leading-relaxed); }
.active-stay__progress { display: grid; align-self: end; gap: var(--space-3); }
.active-stay__progress-label { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); color: var(--ref-ink-soft); }
.progress-track { height: 6px; overflow: hidden; background: var(--ref-sand); border-radius: var(--radius-full); }
.progress-track span { display: block; height: 100%; background: var(--ref-brand); border-radius: inherit; }

.orders-controls { display: grid; gap: var(--space-4); padding: var(--space-4); }
.order-tabs { display: flex; gap: var(--space-1); overflow-x: auto; border-bottom: 1px solid var(--ref-line); }
.order-tab { display: inline-flex; align-items: center; gap: var(--space-2); padding: var(--space-3) var(--space-4); color: var(--ref-muted); background: transparent; border: 0; border-bottom: 2px solid transparent; font-weight: 600; white-space: nowrap; }
.order-tab:hover { color: var(--ref-ink); }
.order-tab.is-active { color: var(--ref-brand-deep); border-bottom-color: var(--ref-brand); }
.order-tab span { min-width: 24px; padding: 2px var(--space-2); background: var(--ref-sand); border-radius: var(--radius-full); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }
.order-tab.is-active span { background: color-mix(in srgb, var(--ref-brand) 14%, var(--ref-surface)); }
.status-filters { display: flex; align-items: center; gap: var(--space-2); overflow-x: auto; color: var(--ref-muted); font-size: var(--text-xs); }
.filter-chip { min-height: var(--control-height-xs); padding: 0 var(--space-3); color: var(--ref-ink-soft); background: var(--ref-surface); border: 1px solid var(--ref-line); border-radius: var(--radius-full); white-space: nowrap; }
.filter-chip.is-active { color: var(--ref-on-brand); background: var(--ref-brand); border-color: var(--ref-brand); }
.orders-toolbar { min-height: 0; margin: 0; padding: 0; }
.orders-toolbar__filters { flex: 1; }
.search-field { position: relative; display: flex; width: min(100%, 320px); align-items: center; }
.search-field > :first-child { position: absolute; left: var(--space-3); color: var(--ref-muted); pointer-events: none; }
.search-field input { padding-inline: var(--space-10) var(--space-10); }
.search-field button { position: absolute; right: var(--space-2); display: grid; width: var(--control-height-xs); height: var(--control-height-xs); place-items: center; color: var(--ref-muted); background: transparent; border: 0; border-radius: var(--radius-inline); }
.search-field button:hover { color: var(--ref-ink); background: var(--ref-sand); }
.orders-toolbar select { width: auto; min-width: 136px; }
.orders-list-area { min-width: 0; }
.orders-list { display: grid; gap: var(--space-4); }
.inline-alert { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); margin-bottom: var(--space-3); padding: var(--space-3) var(--space-4); color: var(--ref-danger); background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface)); border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line)); border-radius: var(--radius-control); }
.orders-pager { display: flex; align-items: center; justify-content: space-between; gap: var(--space-4); padding-top: var(--space-4); color: var(--ref-muted); font-size: var(--text-xs); }
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; overflow: hidden; clip: rect(0, 0, 0, 0); white-space: nowrap; border: 0; }

@media (min-width: 760px) {
  .active-stay { grid-template-columns: 280px minmax(0, 1fr); }
  .active-stay__media { min-height: 240px; }
  .active-stay__body { align-content: space-between; padding: var(--space-6); }
}

@media (max-width: 720px) {
  .search-field { width: 100%; }
  .orders-toolbar select { flex: 1; }
}
</style>
