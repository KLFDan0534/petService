<template>
  <div class="page-shell">
    <PageHeader title="交易记录" description="查看全平台资金流水，可按类型筛选充值记录、余额调整记录。">
      <button class="btn btn-outline" type="button" :disabled="loading" @click="load">{{ loading ? '刷新中…' : '刷新' }}</button>
    </PageHeader>

    <section class="filter-bar">
      <button
        v-for="opt in filters"
        :key="opt.value"
        class="btn btn-sm"
        :class="type === opt.value ? 'btn-primary' : 'btn-ghost'"
        type="button"
        @click="setType(opt.value)"
      >{{ opt.label }}</button>
    </section>

    <DataTable :columns="columns" :data="transactions" :loading="loading">
      <template #default="{ row }">
        <span class="tag" :class="typeTagClass(row.type_wsh)">{{ typeLabel(row.type_wsh) }}</span>
      </template>
    </DataTable>

    <PaginationBar
      v-model:page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      :loading="loading"
      label="交易记录分页"
      @update:page="load"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getTransactionsPage } from '@/api/wallet'
import DataTable from '@/components/common/DataTable.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { TransactionStatus, enrichWithStatus } from '@/constants/statusMaps'

const transactions = ref([])
const type = ref('')
// 分页状态：流水表无限增长，必须服务端分页
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const filters = [
  { value: '', label: '全部' },
  { value: 'recharge', label: '充值记录' },
  { value: 'admin_adjust', label: '余额调整' },
  { value: 'payment', label: '订单支付' },
]

const columns = [
  { label: 'ID', key: 'id_wsh' },
  { label: '类型', slot: true },
  { label: '金额', key: 'amount_wsh' },
  { label: '变动前', key: 'balance_before_wsh' },
  { label: '变动后', key: 'balance_after_wsh' },
  { label: '用户ID', key: 'user_id_wsh' },
  { label: '创建时间', key: 'created_at_wsh' },
]

// 类型码对照表，后端以后加了新类型也不会显示成空白
const TYPE_LABELS = {
  recharge: '充值',
  admin_adjust: '余额调整',
  payment: '订单支付',
  withdrawal: '提现',
}

// 没登记过的类型直接显示原值，总比空着好
function typeLabel(t) {
  return TYPE_LABELS[t] || t || '-'
}
function typeTagClass(t) {
  if (t === 'recharge') return 'tag-success'
  if (t === 'payment') return 'tag-info'
  if (t === 'admin_adjust') return 'tag-warning'
  return 'tag-neutral'
}

onMounted(load)

// 点筛选项就换类型，并回到第一页
async function setType(t) {
  type.value = t
  page.value = 1
  await load()
}

// 选"全部"时类型传 undefined，让后端别加这个筛选条件
async function load() {
  loading.value = true
  try {
    const r = await getTransactionsPage({
      type: type.value || undefined,
      page: page.value,
      size: size.value,
    })
    if (r.code === 200) {
      const data = r.data || {}
      transactions.value = (Array.isArray(data.list) ? data.list : [])
        .map(t => enrichWithStatus(t, 'status_wsh', TransactionStatus))
      total.value = data.total || 0
      if (data.page) page.value = data.page
    }
  } catch (e) {
    // 失败时保留上一次结果，避免表格瞬间清空
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.filter-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: var(--radius-pill);
  font-size: 12px;
  line-height: 18px;
}
.tag-success { background: color-mix(in srgb, var(--ref-success) 16%, transparent); color: var(--ref-success); }
.tag-info { background: color-mix(in srgb, var(--ref-info) 16%, transparent); color: var(--ref-info); }
.tag-warning { background: color-mix(in srgb, var(--ref-warning) 16%, transparent); color: var(--ref-warning); }
.tag-neutral { background: var(--ref-sand); color: var(--ref-muted); }
</style>
