<template>
  <div class="page-shell">
    <PageHeader title="通知记录" description="查看系统下发的用户通知与已读情况。" />
    <div class="admin-filters">
      <select v-model="filters.type_wsh" class="form-control" @change="applyFilters">
        <option value="">全部类型</option>
        <option v-for="option in NotificationTypeOptions" :key="option.value" :value="option.value">
          {{ option.label }}
        </option>
      </select>
      <select v-model="filters.is_read_wsh" class="form-control" @change="applyFilters">
        <option value="">全部状态</option>
        <option value="0">未读</option>
        <option value="1">已读</option>
      </select>
      <button class="btn btn-sm btn-primary" type="button" @click="applyFilters">筛选</button>
      <button class="btn btn-sm" type="button" @click="resetFilters">重置</button>
    </div>

    <DataTable :columns="[
      {label:'ID',key:'id_wsh'},
      {label:'标题',key:'title_wsh'},
      {label:'内容',key:'content_wsh'},
      {label:'类型',key:'type_label_wsh'},
      {label:'目标用户',key:'user_name_wsh'},
      {label:'已读状态',key:'read_label_wsh'},
      {label:'发送时间',key:'created_at_wsh'}
    ]"
      :data="notifications"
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
      label="通知记录分页"
      @update:page="load"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import DataTable from '@/components/common/DataTable.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { getAdminNotifications } from '@/api/notification'
import { NotificationTypeMap, NotificationTypeOptions, ReadStatus, enrichWithStatus } from '@/constants/statusMaps'

// 通知是只读的，管理员只能看和筛，改不了内容
const notifications = ref([])
const currentPage = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const errorMessage = ref('')
const filters = reactive({ type_wsh: '', is_read_wsh: '' })

// 后端只给类型编码和 0/1 的已读标记，这里翻成中文，表格列直接显示
function enrich(n) {
  const e = enrichWithStatus(n, 'type_wsh', NotificationTypeMap, 'type_label_wsh')
  e.read_label_wsh = { label: ReadStatus[e.is_read_wsh]?.label || (e.is_read_wsh ? '已读' : '未读'), badge: ReadStatus[e.is_read_wsh]?.badge || 'badge-info' }
  e.user_name_wsh = e.user_name_wsh || '-'
  return e
}

function buildParams() {
  const params = { page: currentPage.value, size: size.value }
  if (filters.type_wsh) params.type_wsh = filters.type_wsh
  if (filters.is_read_wsh !== '') params.is_read_wsh = filters.is_read_wsh
  return params
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const r = await getAdminNotifications(buildParams())
    if (r.code === 200) {
      notifications.value = (r.data.list || []).map(enrich)
      total.value = r.data.total || 0
    }
  } catch (e) {
    errorMessage.value = e?.message || '通知记录加载失败'
  } finally {
    loading.value = false
  }
}

function applyFilters() { currentPage.value = 1; load() }
function resetFilters() { filters.type_wsh = ''; filters.is_read_wsh = ''; applyFilters() }

onMounted(load)
</script>

<style scoped>
.admin-filters { display: flex; gap: 8px; flex-wrap: wrap; align-items: center; margin-bottom: 14px; }
.admin-filters .form-control { width: auto; min-width: 120px; }
</style>
