<template>
  <div class="page-shell">
    <PageHeader title="支付记录" description="查看平台支付流水，跟踪每笔订单的支付状态。" />
    <div class="admin-filters">
      <input
        v-model="filters.keyword"
        class="form-control"
        placeholder="搜索订单号/支付编号"
        @keyup.enter="applyFilters"
      >
      <button class="btn btn-sm btn-primary" type="button" @click="applyFilters">搜索</button>
      <button class="btn btn-sm" type="button" @click="resetFilters">重置</button>
    </div>

    <DataTable :columns="[
      {label:'ID',key:'id_wsh'},
      {label:'订单号',key:'order_no_wsh'},
      {label:'支付编号',key:'pay_no_wsh'},
      {label:'用途',key:'purpose_label_wsh'},
      {label:'金额',key:'amount_label_wsh'},
      {label:'支付方式',key:'method_wsh'},
      {label:'状态',key:'status_label_wsh'},
      {label:'创建时间',key:'created_at_wsh'}
    ]"
      :data="payments"
      :loading="loading"
      :error="errorMessage"
      @retry="load"
    />

    <PaginationBar
      v-model:page="currentPage"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      :loading="loading"
      label="支付记录分页"
      @update:page="load"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import DataTable from '@/components/common/DataTable.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { getAdminPayments } from '@/api/payment'
import { PaymentStatus, enrichWithStatus } from '@/constants/statusMaps'

// 支付流水只读，出问题就靠它查，页面不给改也不给删
const payments = ref([])
const currentPage = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const errorMessage = ref('')
const filters = reactive({ keyword: '' })

function fmtAmount(v) {
  if (v == null) return '-'
  return '¥' + Number(v).toFixed(2)
}

// 状态码换成中文标签，金额补成 ¥xx.xx，并标出预付/晚接补费
function enrich(p) {
  const e = enrichWithStatus(p, 'status_wsh', PaymentStatus)
  e.amount_label_wsh = fmtAmount(p.amount_wsh)
  e.purpose_label_wsh = p.purpose_wsh === 'night_overtime' ? '晚接补费' : '预付'
  return e
}

function buildParams() {
  const params = { page: currentPage.value, size: size.value }
  if (filters.keyword && filters.keyword.trim()) params.keyword = filters.keyword.trim()
  return params
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const r = await getAdminPayments(buildParams())
    if (r.code === 200) {
      payments.value = (r.data.list || []).map(enrich)
      total.value = r.data.total || 0
    }
  } catch (e) {
    errorMessage.value = e?.message || '支付记录加载失败'
  } finally {
    loading.value = false
  }
}

function applyFilters() { currentPage.value = 1; load() }
function resetFilters() { filters.keyword = ''; applyFilters() }

onMounted(load)
</script>

<style scoped>
.admin-filters { display: flex; gap: 8px; flex-wrap: wrap; align-items: center; margin-bottom: 14px; }
.admin-filters .form-control { width: auto; min-width: 220px; }
</style>
