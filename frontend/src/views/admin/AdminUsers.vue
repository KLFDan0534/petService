<template>
  <div class="page-shell">
    <PageHeader title="用户管理" description="查看平台注册用户，并管理账号启用状态。" />

    <div class="toolbar">
      <div class="toolbar__group">
        <input
          v-model="searchQuery"
          class="user-search"
          type="search"
          placeholder="搜索用户名、昵称或手机号"
          aria-label="搜索用户"
          @keyup.enter="applySearch"
        >
        <button class="btn btn-outline" type="button" :disabled="loading" @click="applySearch">搜索</button>
      </div>
    </div>

    <DataTable
      :columns="columns"
      :data="users"
      row-key="id_wsh"
      :loading="loading"
      :error="errorMessage"
      empty-text="暂无用户"
      empty-description="调整搜索条件后再试，或等待新用户注册。"
      @retry="loadUsers"
    >
      <template #default="{ row }">
        <button
          :class="['btn', 'btn-sm', row.status_wsh === 1 ? 'btn-danger' : 'btn-success']"
          type="button"
          :disabled="loading || submitting"
          @click="confirmToggle(row.id_wsh, row.status_wsh === 1 ? 0 : 1)"
        >
          {{ row.status_wsh === 1 ? '禁用' : '启用' }}
        </button>
      </template>
    </DataTable>

    <PaginationBar
      v-model:page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      :loading="loading"
      label="用户列表分页"
      @update:page="loadUsers"
    />

    <AppDialog
      :visible="!!pendingToggle"
      size="sm"
      :title="'确认' + (pendingToggle?.newStatus === 0 ? '禁用' : '启用')"
      @close="closeToggle"
    >
      <p class="confirm-text">
        确定{{ pendingToggle?.newStatus === 0 ? '禁用' : '启用' }}该用户吗？
      </p>
      <template #footer>
        <button class="btn btn-outline" type="button" :disabled="submitting" @click="closeToggle">取消</button>
        <button
          :class="['btn', pendingToggle?.newStatus === 0 ? 'btn-danger' : 'btn-success']"
          type="button"
          :disabled="submitting"
          @click="doToggle"
        >
          {{ submitting ? '处理中…' : '确认' + (pendingToggle?.newStatus === 0 ? '禁用' : '启用') }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { useAppStore } from '@/stores/app'
import { getUsers as apiGetUsers, updateUserStatus } from '@/api/admin'
import { UserStatus, enrichWithStatus } from '@/constants/statusMaps'

const appStore = useAppStore()
const route = useRoute()
// pendingToggle 存着"要改谁、改成什么"，等弹窗确认了才真发请求
const users = ref([])
const searchQuery = ref('')
const pendingToggle = ref(null)
const submitting = ref(false)
const errorMessage = ref('')

// 分页状态：原来写死 page=1/size=100，超过 100 个用户就看不到
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)

const columns = [
  { label: 'ID', key: 'id_wsh' },
  { label: '用户名', key: 'username_wsh' },
  { label: '昵称', key: 'nickname_wsh' },
  { label: '角色', key: 'role_label_wsh' },
  { label: '状态', key: 'status_label_wsh' },
]

// 按搜索词拉用户，拉回来先补上人能看懂的角色和状态文字
async function loadUsers() {
  if (loading.value) return
  loading.value = true
  errorMessage.value = ''
  try {
    const response = await apiGetUsers({
      page: page.value,
      size: size.value,
      q: searchQuery.value || undefined,
    })
    if (response.code !== 200) throw new Error(response.message || '用户列表加载失败')
    const data = response.data || {}
    const list = data.list || []
    users.value = Array.isArray(list) ? list.map(enrichUser) : []
    total.value = data.total || 0
    if (data.page) page.value = data.page
  } catch (caught) {
    errorMessage.value = caught?.message || '用户列表加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

// 搜索回到第一页
async function applySearch() {
  if (loading.value) return
  page.value = 1
  await loadUsers()
}

// 后端给的是状态码和角色原串，这里转成表格能直接显示的文字
function enrichUser(user) {
  const enriched = enrichWithStatus(user, 'status_wsh', UserStatus)
  enriched.role_label_wsh = normalizeRoles(enriched.roles_wsh).join(', ') || '-'
  return enriched
}

// roles 有时候给数组，有时候给逗号串，两种都得能读
function normalizeRoles(value) {
  if (!value) return []
  if (Array.isArray(value)) return value.map(cleanRole).filter(Boolean)
  return String(value).split(',').map(cleanRole).filter(Boolean)
}

// 去掉 ROLE_ 前缀再统一大写，显示成 ADMIN 这种
function cleanRole(role) {
  return String(role || '').replace('ROLE_', '').trim().toUpperCase()
}

// 只记下这次要改什么，先弹窗问一句，别点了就立刻生效
function confirmToggle(id, newStatus) {
  if (submitting.value) return
  pendingToggle.value = { id, newStatus }
}

function closeToggle() {
  if (submitting.value) return
  pendingToggle.value = null
}

// 请求期间弹窗保持打开并禁用按钮，避免重复提交
async function doToggle() {
  if (!pendingToggle.value || submitting.value) return
  submitting.value = true
  try {
    const response = await updateUserStatus(pendingToggle.value.id, pendingToggle.value.newStatus)
    if (response.code !== 200) throw new Error(response.message || '操作失败')
    appStore.addToast('操作成功', 'success')
    pendingToggle.value = null
    await loadUsers()
  } catch (caught) {
    appStore.addToast(caught?.message || '操作失败', 'error')
  } finally {
    submitting.value = false
  }
}

// 路由复用时重新加载当前页
watch(() => route?.fullPath, (next, prev) => {
  if (prev && next !== prev && route?.name === 'AdminUsers') loadUsers()
})

onMounted(loadUsers)
</script>

<style scoped>
.user-search {
  width: min(320px, 100%);
}

.confirm-text {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}
</style>
