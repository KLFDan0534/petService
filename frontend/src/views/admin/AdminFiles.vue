<template>
  <div class="page-shell">
    <PageHeader title="文件资源" description="查看平台上传的文件资源，可按文件名搜索。" />
    <div class="admin-filters">
      <input
        v-model="filters.keyword"
        class="form-control"
        placeholder="搜索文件名"
        @keyup.enter="applyFilters"
      >
      <button class="btn btn-sm btn-primary" type="button" @click="applyFilters">搜索</button>
      <button class="btn btn-sm" type="button" @click="resetFilters">重置</button>
    </div>

    <DataTable :columns="[
      {label:'ID',key:'id_wsh'},
      {label:'文件名',key:'original_name_wsh'},
      {label:'类型',key:'file_type_wsh'},
      {label:'大小',key:'size_label_wsh'},
      {label:'上传时间',key:'created_at_wsh'}
    ]"
      :data="files"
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
      label="文件资源分页"
      @update:page="load"
    />

  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import DataTable from '@/components/common/DataTable.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { getAdminFiles } from '@/api/file'

const files = ref([])
const currentPage = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const errorMessage = ref('')
const filters = reactive({ keyword: '' })

// 把字节数换成 KB / MB，没值就显示横杠
function fmtSize(bytes) {
  if (bytes == null) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(2) + ' MB'
}

// 给每行补一个现成的大小文本，表格列直接读，不用在模板里再算
function enrich(f) {
  return { ...f, size_label_wsh: fmtSize(f.file_size_wsh) }
}

// 拼请求参数：分页固定带上，关键字填了才加
function buildParams() {
  const params = { page: currentPage.value, size: size.value }
  if (filters.keyword && filters.keyword.trim()) params.keyword = filters.keyword.trim()
  return params
}

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const r = await getAdminFiles(buildParams())
    if (r.code === 200) {
      files.value = (r.data.list || []).map(enrich)
      total.value = r.data.total || 0
    }
  } catch (e) {
    errorMessage.value = e?.message || '文件资源加载失败'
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
