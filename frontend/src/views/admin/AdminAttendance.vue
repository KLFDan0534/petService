<template>
  <div class="page-shell">
    <PageHeader title="看护出勤" description="查看寄养员的签到签退记录，可按日期与状态筛选。" />
    <div class="admin-filters">
      <button class="btn btn-sm btn-primary" type="button" @click="applyFilters">筛选</button>
      <button class="btn btn-sm" type="button" @click="resetFilters">重置</button>
    </div>

    <DataTable :columns="[
      {label:'寄养员',key:'keeper_name_wsh'},
      {label:'商家',key:'merchant_name_wsh'},
      {label:'签到时间',key:'check_in_at_wsh'},
      {label:'签退时间',key:'check_out_at_wsh'},
      {label:'状态',key:'duty_label_wsh'}
    ]"
      :data="attendance"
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
      label="看护出勤分页"
      @update:page="load"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import DataTable from '@/components/common/DataTable.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { getAdminAttendance } from '@/api/attendance'

const attendance = ref([])
const currentPage = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const errorMessage = ref('')
// 筛选条件目前是空的，这两个按钮实际只是把列表重新拉一遍
const filters = reactive({})

// 没有签退时间就是人还在岗，据此给出状态标签；空名字统一显示横杠
function enrich(a) {
  const onDuty = a.on_duty_wsh === true
  return {
    ...a,
    keeper_name_wsh: a.keeper_name_wsh || '-',
    merchant_name_wsh: a.merchant_name_wsh || '-',
    check_out_at_wsh: a.check_out_at_wsh || '-',
    duty_label_wsh: onDuty
      ? { label: '在岗', badge: 'badge-success' }
      : { label: '已签退', badge: 'badge-secondary' },
  }
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const r = await getAdminAttendance({ page: currentPage.value, size: size.value })
    if (r.code === 200) {
      attendance.value = (r.data.list || []).map(enrich)
      total.value = r.data.total || 0
    }
  } catch (e) {
    errorMessage.value = e?.message || '看护出勤加载失败'
  } finally {
    loading.value = false
  }
}

function applyFilters() { currentPage.value = 1; load() }
function resetFilters() { applyFilters() }

onMounted(load)
</script>

<style scoped>
.admin-filters { display: flex; gap: 8px; flex-wrap: wrap; align-items: center; margin-bottom: 14px; }
.admin-filters .form-control { width: auto; min-width: 120px; }
</style>
