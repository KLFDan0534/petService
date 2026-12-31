<template>
  <div class="page-shell">
    <PageHeader title="订单管理" description="按状态、订单号和创建日期查询订单，查看详情或修正履约状态。">
      <button class="btn btn-outline" type="button" :disabled="loading" @click="loadOrders">
        {{ loading ? '刷新中…' : '刷新' }}
      </button>
    </PageHeader>

    <div class="order-tabs" role="tablist" aria-label="订单状态">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        :class="['btn', 'btn-sm', activeTab === tab.key ? 'btn-primary' : 'btn-outline']"
        type="button"
        role="tab"
        :aria-selected="activeTab === tab.key"
        :disabled="loading"
        @click="activeTab = tab.key"
      >
        {{ tab.label }}
      </button>
    </div>

    <div class="toolbar order-filters">
      <div class="toolbar__group">
        <input
          v-model="keyword"
          class="order-keyword"
          type="search"
          placeholder="订单号搜索"
          aria-label="订单号搜索"
          @keyup.enter="applyFilter"
        >
        <input v-model="startDate" class="order-date" type="date" title="创建日期起" aria-label="创建日期起">
        <span class="filter-sep">至</span>
        <input v-model="endDate" class="order-date" type="date" title="创建日期止" aria-label="创建日期止">
        <button class="btn btn-primary" type="button" :disabled="loading" @click="applyFilter">查询</button>
        <button class="btn btn-outline" type="button" :disabled="loading" @click="resetFilter">重置</button>
      </div>
    </div>

    <DataTable
      :columns="columns"
      :data="orders"
      row-key="id_wsh"
      :loading="loading"
      :error="errorMessage"
      empty-text="暂无订单"
      empty-description="当前筛选条件下没有订单，可调整条件后重试。"
      @retry="loadOrders"
    >
      <template #default="{ row }">
        <div class="row-actions">
          <select
            class="order-status-select"
            :value="row.status_wsh"
            :disabled="loading || submitting || allowedStatuses(row.status_wsh).length <= 1"
            :title="allowedStatuses(row.status_wsh).length <= 1 ? '该状态只能通过支付、取消、退款、完成等专用入口变更' : ''"
            :aria-label="`订单 ${row.id_wsh} 状态`"
            @change="changeStatus(row, $event)"
          >
            <option
              v-for="status in allowedStatuses(row.status_wsh)"
              :key="status"
              :value="status"
              :disabled="status === row.status_wsh"
            >
              {{ statusLabels[status] || status }}
            </option>
          </select>
          <button
            class="btn btn-sm btn-outline"
            type="button"
            :disabled="detailLoadingId === row.id_wsh"
            @click="showDetail(row.id_wsh)"
          >
            {{ detailLoadingId === row.id_wsh ? '加载中…' : '详情' }}
          </button>
          <button class="btn btn-sm btn-danger" type="button" :disabled="submitting" @click="askDelete(row.id_wsh)">
            删除
          </button>
        </div>
      </template>
    </DataTable>

    <PaginationBar
      v-model:page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      :loading="loading"
      label="订单列表分页"
      @update:page="loadOrders"
    />

    <AppDialog
      :visible="showDetailModal"
      size="xl"
      :title="`订单详情 #${detailOrder?.id_wsh ?? '-'}`"
      @close="showDetailModal = false"
    >
      <div v-if="detailOrder" class="detail-sections">
        <section class="detail-section">
          <h3>订单信息</h3>
          <dl class="detail-grid">
            <div class="detail-item"><dt>订单编号</dt><dd>{{ detailOrder.order_no_wsh || '-' }}</dd></div>
            <div class="detail-item">
              <dt>状态</dt>
              <dd><span :class="['badge', detailStatus.badge]">{{ detailStatus.label }}</span></dd>
            </div>
            <div class="detail-item"><dt>订单金额</dt><dd>¥{{ detailOrder.total_amount_wsh ?? '-' }}</dd></div>
            <div class="detail-item"><dt>优惠</dt><dd>¥{{ detailOrder.discount_wsh || 0 }}</dd></div>
            <div class="detail-item"><dt>实付金额</dt><dd>¥{{ detailOrder.final_amount_wsh ?? '-' }}</dd></div>
            <div class="detail-item"><dt>计费</dt><dd>{{ billingText(detailOrder) }}</dd></div>
            <div class="detail-item"><dt>开始日期</dt><dd>{{ detailOrder.start_date_wsh || '-' }}</dd></div>
            <div class="detail-item"><dt>结束日期</dt><dd>{{ detailOrder.end_date_wsh || '-' }}</dd></div>
          </dl>
        </section>

        <section class="detail-section">
          <h3>用户信息</h3>
          <dl class="detail-grid">
            <div class="detail-item"><dt>用户名</dt><dd>{{ detailOrder.owner_name_wsh || '-' }}</dd></div>
          </dl>
        </section>

        <section v-if="detailOrder.service_name_wsh" class="detail-section">
          <h3>服务信息</h3>
          <dl class="detail-grid">
            <div class="detail-item"><dt>服务名称</dt><dd>{{ detailOrder.service_name_wsh }}</dd></div>
            <div class="detail-item"><dt>服务描述</dt><dd>{{ detailOrder.service_description_wsh || '-' }}</dd></div>
          </dl>
        </section>

        <section v-if="detailOrder.pet_name_wsh" class="detail-section">
          <h3>宠物信息</h3>
          <dl class="detail-grid detail-grid--three">
            <div class="detail-item"><dt>名称</dt><dd>{{ detailOrder.pet_name_wsh }}</dd></div>
            <div class="detail-item"><dt>种类</dt><dd>{{ detailOrder.pet_type_wsh || '-' }}</dd></div>
            <div class="detail-item"><dt>品种</dt><dd>{{ detailOrder.pet_breed_wsh || '-' }}</dd></div>
            <div class="detail-item"><dt>年龄</dt><dd>{{ detailOrder.pet_age_wsh ?? '-' }} 岁</dd></div>
            <div class="detail-item"><dt>体重</dt><dd>{{ detailOrder.pet_weight_wsh ?? '-' }} kg</dd></div>
          </dl>
        </section>

        <section v-if="detailOrder.keeper_name_wsh" class="detail-section">
          <h3>看护人信息</h3>
          <dl class="detail-grid">
            <div class="detail-item"><dt>姓名</dt><dd>{{ detailOrder.keeper_name_wsh }}</dd></div>
            <div class="detail-item"><dt>电话</dt><dd>{{ detailOrder.keeper_phone_wsh || '-' }}</dd></div>
          </dl>
        </section>

        <section v-if="detailOrder.merchant_name_wsh" class="detail-section">
          <h3>商家信息</h3>
          <dl class="detail-grid">
            <div class="detail-item"><dt>名称</dt><dd>{{ detailOrder.merchant_name_wsh }}</dd></div>
            <div class="detail-item"><dt>电话</dt><dd>{{ detailOrder.merchant_phone_wsh || '-' }}</dd></div>
          </dl>
        </section>
      </div>

      <template #footer>
        <button class="btn btn-outline" type="button" @click="showDetailModal = false">关闭</button>
      </template>
    </AppDialog>

    <AppDialog :visible="!!pendingDelete" size="sm" title="删除订单" @close="closeDelete">
      <p class="confirm-text">确定删除订单 #{{ pendingDelete }} 吗？删除后无法恢复。</p>
      <template #footer>
        <button class="btn btn-outline" type="button" :disabled="submitting" @click="closeDelete">取消</button>
        <button class="btn btn-danger" type="button" :disabled="submitting" @click="confirmDelete">
          {{ submitting ? '删除中…' : '确认删除' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { useAppStore } from '@/stores/app'
import { pageAdminOrders, getOrder, updateOrderStatus, deleteOrder as apiDeleteOrder } from '@/api/order'
import { OrderStatus, enrichWithStatus, getStatusBadge, getStatusLabel, makeStatusBadge } from '@/constants/statusMaps'
import { billingText } from '@/domain/BookingUnit'

const appStore = useAppStore()
const route = useRoute()
// 当前页数据、筛选条件、分页与弹窗状态
const orders = ref([])
const activeTab = ref('all')
const showDetailModal = ref(false)
const detailOrder = ref(null)
const detailLoadingId = ref(null)

// 分页与筛选交给后端，前端只保存当前条件
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const errorMessage = ref('')
const submitting = ref(false)
const pendingDelete = ref(null)
const keyword = ref('')
const startDate = ref('')
const endDate = ref('')

const columns = [
  { label: 'ID', key: 'id_wsh' },
  { label: '用户', key: 'owner_name_wsh' },
  { label: '服务', key: 'service_name_wsh' },
  { label: '金额', key: 'total_amount_wsh' },
  { label: '状态', key: 'status_label_wsh' },
  { label: '时间', key: 'created_at_wsh' },
]

const tabs = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待付款' },
  { key: 'paid', label: '已支付' },
  { key: 'confirmed', label: '待接收' },
  { key: 'received', label: '已接收' },
  { key: 'in_progress', label: '服务中' },
  { key: 'completed', label: '已完成' },
  { key: 'refunding', label: '退款中' },
  { key: 'refunded', label: '已退款' },
  { key: 'cancelled', label: '已取消' },
]

// 状态下拉只列「当前状态 + 允许的下一个状态」。
// 这张表必须与后端 OrderStatus.MANUAL_TRANSITIONS 保持一致：手动修正只能沿履约链向前一步，
// 跳步会绕过交接码/开始照片，资金态必须走专用接口。
const MANUAL_TRANSITIONS = {
  confirmed: ['received'],
  received: ['in_progress'],
}

function allowedStatuses(current) {
  return [current, ...(MANUAL_TRANSITIONS[current] || [])]
}

const statuses = Object.keys(OrderStatus)
const statusLabels = Object.fromEntries(statuses.map(status => [status, getStatusLabel(OrderStatus, status)]))

const detailStatus = computed(() => ({
  label: getStatusLabel(OrderStatus, detailOrder.value?.status_wsh),
  badge: getStatusBadge(OrderStatus, detailOrder.value?.status_wsh),
}))

// 把状态码换成「中文名 + 徽章样式」挂到每条订单上
function enrichOrder(order) {
  return enrichWithStatus(order, 'status_wsh', OrderStatus)
}

// 分页查询：状态/订单号/日期都交给后端，前端只负责传条件和页码。
// 后端不传日期时默认只看最近 30 天，翻页深度超过 2000 条会直接拒绝。
async function loadOrders() {
  if (loading.value) return
  loading.value = true
  errorMessage.value = ''
  try {
    const params = { page: page.value, size: size.value }
    if (activeTab.value !== 'all') params.status = activeTab.value
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    if (startDate.value) params.start_date = startDate.value
    if (endDate.value) params.end_date = endDate.value

    const response = await pageAdminOrders(params)
    if (response.code !== 200) throw new Error(response.message || '获取订单列表失败')
    const data = response.data || {}
    orders.value = (Array.isArray(data.list) ? data.list : []).map(enrichOrder)
    total.value = data.total || 0
    if (data.page) page.value = data.page
  } catch (caught) {
    errorMessage.value = caught?.message || '获取订单列表失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

// 改筛选条件一定回到第 1 页，否则会停在一个已经不存在的页码上
function applyFilter() {
  if (loading.value) return
  page.value = 1
  loadOrders()
}

function resetFilter() {
  if (loading.value) return
  keyword.value = ''
  startDate.value = ''
  endDate.value = ''
  activeTab.value = 'all'
  page.value = 1
  loadOrders()
}

// 标签切换即重新查询并回到第 1 页
watch(activeTab, () => {
  if (loading.value) return
  page.value = 1
  loadOrders()
})

// 路由复用时重新查询
watch(() => route?.fullPath, (next, prev) => {
  if (prev && next !== prev && route?.name === 'AdminOrders') loadOrders()
})

onMounted(loadOrders)

function ensureOk(response) {
  if (response && typeof response.code === 'number' && response.code !== 200) {
    throw new Error(response.message || '操作失败')
  }
  return response
}

// 管理员手动修正状态：只能沿履约链向前一步（与后端转移表一致）。
// 待付款 → 已支付 → 待接收 → 已接收 → 服务中 → 已完成；取消与退款走各自的专用接口。
async function changeStatus(order, event) {
  const newStatus = event.target.value
  if (submitting.value || newStatus === order.status_wsh) return
  submitting.value = true
  try {
    ensureOk(await updateOrderStatus(order.id_wsh, { status_wsh: newStatus }))
    // 只改本地这一条，不重新拉列表，页面不会跳、滚动位置也不会丢
    order.status_wsh = newStatus
    order.status_label_wsh = makeStatusBadge(OrderStatus, newStatus)
    appStore.addToast(`状态已变更为 ${statusLabels[newStatus] || newStatus}`, 'success')
  } catch (caught) {
    // 后端拒绝时把下拉恢复成原值，否则界面会显示一个并不存在的状态
    event.target.value = order.status_wsh
    appStore.addToast(caught?.message || '操作失败', 'error')
  } finally {
    submitting.value = false
  }
}

// 列表里没有宠物、看护人、商家这些细项，所以详情要单独再请求一次
async function showDetail(id) {
  if (detailLoadingId.value) return
  detailLoadingId.value = id
  try {
    const response = await getOrder(id)
    if (response.code !== 200) throw new Error(response.message || '获取详情失败')
    detailOrder.value = response.data
    showDetailModal.value = true
  } catch (caught) {
    appStore.addToast(caught?.message || '获取详情失败', 'error')
  } finally {
    detailLoadingId.value = null
  }
}

// 删除是不可逆的，用统一确认弹窗确认后再提交
function askDelete(id) {
  if (submitting.value) return
  pendingDelete.value = id
}

function closeDelete() {
  if (submitting.value) return
  pendingDelete.value = null
}

async function confirmDelete() {
  if (!pendingDelete.value || submitting.value) return
  submitting.value = true
  try {
    ensureOk(await apiDeleteOrder(pendingDelete.value))
    appStore.addToast('已删除', 'success')
    pendingDelete.value = null
    // 当前页只剩这一条时先回退一页，避免落在空页上
    if (orders.value.length === 1 && page.value > 1) page.value -= 1
    await loadOrders()
  } catch (caught) {
    appStore.addToast(caught?.message || '删除失败', 'error')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.order-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-bottom: var(--space-3);
}

.order-filters {
  justify-content: flex-start;
}

.order-keyword {
  width: 200px;
}

.order-date {
  width: 150px;
}

.filter-sep {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.row-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
}

.order-status-select {
  width: 128px;
}

.detail-sections {
  display: grid;
  gap: var(--space-4);
}

.detail-section + .detail-section {
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.detail-section h3 {
  margin-bottom: var(--space-3);
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.detail-grid {
  display: grid;
  gap: var(--space-3) var(--space-4);
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.detail-grid--three {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.detail-item {
  display: grid;
  gap: var(--space-1);
  min-width: 0;
}

.detail-item dt {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.detail-item dd {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  overflow-wrap: anywhere;
}

.confirm-text {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

@media (max-width: 768px) {
  .detail-grid,
  .detail-grid--three {
    grid-template-columns: 1fr;
  }
}
</style>
