<template>
  <div class="page-shell">
    <PageHeader title="角色管理" description="维护后台角色及其职责说明。客服角色由商家申请流程自动管理。">
      <button class="btn btn-primary" type="button" @click="openCreate">创建角色</button>
    </PageHeader>

    <DataTable
      :columns="columns"
      :data="roles"
      row-key="id_wsh"
      :loading="loading"
      :error="error"
      empty-description="创建第一个角色后，可在这里分配和维护。"
      @retry="loadRoles"
    >
      <template #default="{ row }">
        <div class="role-actions">
          <button
            v-if="!isManagedCustomerServiceRole(row)"
            class="btn btn-sm btn-outline"
            type="button"
            @click="editRole(row)"
          >
            编辑
          </button>
          <button
            v-if="!isManagedCustomerServiceRole(row)"
            class="btn btn-sm btn-danger"
            type="button"
            @click="deleteRole(row.id_wsh)"
          >
            删除
          </button>
        </div>
      </template>
    </DataTable>

    <AppDialog
      :visible="showForm"
      :title="editingRole ? '编辑角色' : '创建角色'"
      description="角色编码用于权限判断，创建后不可修改。"
      @close="closeForm"
    >
      <form id="role-form" class="role-form" @submit.prevent="saveRole">
        <label for="role-name">角色名</label>
        <input id="role-name" v-model.trim="form.name_wsh" required autocomplete="off">

        <label for="role-code">编码</label>
        <input id="role-code" v-model.trim="form.code_wsh" required autocomplete="off" :disabled="Boolean(editingRole)">

        <label for="role-description">描述</label>
        <textarea id="role-description" v-model.trim="form.description_wsh" rows="3" />
      </form>

      <template #footer>
        <button type="button" class="btn btn-outline" :disabled="saving" @click="closeForm">取消</button>
        <button type="submit" form="role-form" class="btn btn-primary" :disabled="saving">
          {{ saving ? '保存中…' : editingRole ? '保存' : '创建' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { useAppStore } from '@/stores/app'
import { getRoles, createRole, updateRole, deleteRole as apiDeleteRole } from '@/api/admin'

const appStore = useAppStore()
const roles = ref([])
const loading = ref(false)
const error = ref('')
const saving = ref(false)
const showForm = ref(false)
const editingRole = ref(null)
const columns = [
  { label: 'ID', key: 'id_wsh' },
  { label: '角色名', key: 'name_wsh' },
  { label: '编码', key: 'code_wsh' },
  { label: '描述', key: 'description_wsh' },
  { label: '用户数', key: 'user_count_wsh' },
]
const form = reactive({ name_wsh: '', code_wsh: '', description_wsh: '' })
onMounted(loadRoles)

async function loadRoles() {
  loading.value = true
  error.value = ''
  try {
    const response = await getRoles()
    if (response.code !== 200) throw new Error(response.message || '角色列表加载失败')
    roles.value = Array.isArray(response.data) ? response.data : []
  } catch (caught) {
    error.value = caught?.message || '角色列表加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

function resetForm() {
  Object.assign(form, { name_wsh: '', code_wsh: '', description_wsh: '' })
}

function openCreate() {
  editingRole.value = null
  resetForm()
  showForm.value = true
}

function closeForm() {
  if (saving.value) return
  showForm.value = false
  editingRole.value = null
  resetForm()
}

function editRole(role) {
  editingRole.value = role
  Object.assign(form, {
    name_wsh: role.name_wsh || '',
    code_wsh: role.code_wsh || '',
    description_wsh: role.description_wsh || '',
  })
  showForm.value = true
}

function isManagedCustomerServiceRole(role) {
  return String(role?.code_wsh || '').trim().toUpperCase() === 'CUSTOMER_SERVICE'
}

async function saveRole() {
  if (saving.value) return
  if (!editingRole.value && isManagedCustomerServiceRole(form)) {
    appStore.addToast('客服角色由商家申请流程自动管理', 'error')
    return
  }

  saving.value = true
  try {
    if (editingRole.value) {
      await updateRole(editingRole.value.id_wsh, {
        name_wsh: form.name_wsh,
        description_wsh: form.description_wsh,
      })
      appStore.addToast('更新成功', 'success')
    } else {
      await createRole({
        name_wsh: form.name_wsh,
        code_wsh: form.code_wsh,
        description_wsh: form.description_wsh,
      })
      appStore.addToast('创建成功', 'success')
    }
    saving.value = false
    closeForm()
    await loadRoles()
  } catch {
    saving.value = false
    appStore.addToast('操作失败', 'error')
  }
}

async function deleteRole(id) {
  if (!window.confirm('确定删除该角色吗？')) return
  try {
    await apiDeleteRole(id)
    appStore.addToast('删除成功', 'success')
    await loadRoles()
  } catch {
    appStore.addToast('删除失败', 'error')
  }
}
</script>

<style scoped>
.role-actions {
  display: flex;
  gap: var(--space-2);
}

.role-form {
  display: grid;
  gap: var(--space-2);
}

.role-form label {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.role-form label:not(:first-child) {
  margin-top: var(--space-3);
}
</style>
