<template>
  <div class="addresses-page section-stack">
    <PageHeader title="联系方式" description="预约时会自动填入默认联系人和联系电话，可在确认订单时修改。">
      <button class="btn btn-primary" type="button" @click="openForm()">添加联系人</button>
    </PageHeader>

    <LoadingSpinner v-if="loading && !addresses.length" text="正在加载联系人…" />

    <EmptyState v-else-if="loadError && !addresses.length" icon="!" title="联系人加载失败" :description="loadError">
      <button class="btn btn-primary" type="button" @click="loadAddresses()">重新加载</button>
    </EmptyState>

    <EmptyState
      v-else-if="!addresses.length"
      icon="联"
      title="还没有联系人"
      description="首次添加的联系人会自动设为默认。"
    >
      <button class="btn btn-primary" type="button" @click="openForm()">添加联系人</button>
    </EmptyState>

    <template v-else>
      <div v-if="loadError" class="inline-alert" role="alert">
        <span>{{ loadError }}</span>
        <button class="btn btn-sm btn-secondary" type="button" @click="loadAddresses(true)">重试</button>
      </div>
      <div class="address-grid">
        <article v-for="address in pagedAddresses" :key="address.id_wsh" class="card address-card" :class="{ 'is-default': address.is_default_wsh }">
          <header class="address-card__header">
            <div>
              <h2>{{ address.name_wsh || '未填写联系人' }}</h2>
              <p>{{ address.phone_wsh || '未填写电话' }}</p>
            </div>
            <span v-if="address.is_default_wsh" class="badge badge-primary">默认联系人</span>
          </header>
          <footer class="address-card__actions">
            <button v-if="!address.is_default_wsh" class="btn btn-secondary btn-sm" type="button" :disabled="defaultingId === address.id_wsh" @click="setDefault(address.id_wsh)">
              {{ defaultingId === address.id_wsh ? '设置中…' : '设为默认' }}
            </button>
            <span v-else class="address-card__note">下单时默认使用</span>
            <div>
              <button class="btn btn-secondary btn-sm" type="button" @click="openForm(address)">编辑</button>
              <button class="btn btn-secondary btn-sm text-danger" type="button" @click="requestDelete(address)">删除</button>
            </div>
          </footer>
        </article>
      </div>
      <PaginationBar
        :page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="pageSizes"
        label="联系人列表分页"
        @update:page="setPage"
        @update:page-size="setPageSize"
      />
    </template>

    <AppDialog
      :visible="showForm"
      :title="editingId ? '编辑联系人' : '添加联系人'"
      :width="560"
      :show-close="!saving"
      :close-on-overlay="!saving"
      @close="closeForm"
    >
      <form id="address-form" class="address-form" @submit.prevent="saveAddress">
        <div v-if="formError" class="inline-alert" role="alert">{{ formError }}</div>
        <div class="form-row">
          <div class="form-group">
            <label for="address-name">联系人</label>
            <input id="address-name" v-model.trim="form.name_wsh" required maxlength="50" autocomplete="name">
          </div>
          <div class="form-group">
            <label for="address-phone">联系电话</label>
            <input id="address-phone" v-model.trim="form.phone_wsh" type="tel" required maxlength="20" autocomplete="tel">
          </div>
        </div>
      </form>
      <template #footer>
        <button class="btn btn-secondary" type="button" :disabled="saving" @click="closeForm">取消</button>
        <button class="btn btn-primary" type="submit" form="address-form" :disabled="saving">{{ saving ? '保存中…' : '保存联系人' }}</button>
      </template>
    </AppDialog>

    <AppDialog
      :visible="!!deleteTarget"
      title="删除这个联系人？"
      description="已提交订单的联系方式不会改变。"
      :show-close="!deleting"
      :close-on-overlay="!deleting"
      @close="closeDeleteDialog"
    >
      <p v-if="deleteError" class="inline-alert" role="alert">{{ deleteError }}</p>
      <template #footer>
        <button class="btn btn-secondary" type="button" :disabled="deleting" @click="closeDeleteDialog">取消</button>
        <button class="btn btn-danger" type="button" :disabled="deleting" @click="deleteAddress">{{ deleting ? '删除中…' : '确认删除' }}</button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { useAppStore } from '@/stores/app'
import { getAddresses, createAddress, updateAddress, deleteAddress as deleteAddressApi, setDefaultAddress } from '@/api/address'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'
import { isContactPhone } from '@/composables/useBookingContact'

const appStore = useAppStore()
const addresses = ref([])
const loading = ref(true)
const loadError = ref('')
const showForm = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formError = ref('')
const defaultingId = ref(null)
const deleteTarget = ref(null)
const deleting = ref(false)
const deleteError = ref('')
const form = reactive({ name_wsh: '', phone_wsh: '' })

const sortedAddresses = computed(() => [...addresses.value].sort((a, b) => Number(Boolean(b.is_default_wsh)) - Number(Boolean(a.is_default_wsh))))
const { currentPage, pageSize, pageSizes, total, paged: pagedAddresses, setPage, setPageSize } = usePagination(sortedAddresses)

function errorText(error, fallback) { return error?.response?.data?.message || error?.message || fallback }

async function loadAddresses(silent = false) {
  if (!silent) loading.value = true
  loadError.value = ''
  try {
    const response = await getAddresses()
    if (response.code !== 200) throw new Error(response.message || '联系人加载失败')
    addresses.value = Array.isArray(response.data) ? response.data : []
  } catch (error) {
    loadError.value = errorText(error, '联系人加载失败')
  } finally {
    loading.value = false
  }
}

function openForm(contact) {
  form.name_wsh = contact?.name_wsh || ''
  form.phone_wsh = contact?.phone_wsh || ''
  editingId.value = contact?.id_wsh ?? null
  formError.value = ''
  showForm.value = true
}
function closeForm() { if (!saving.value) showForm.value = false }

async function saveAddress() {
  if (saving.value) return
  formError.value = ''
  if (!form.name_wsh || !form.phone_wsh) {
    formError.value = '请填写联系人和联系电话。'
    return
  }
  if (!isContactPhone(form.phone_wsh)) {
    formError.value = '请填写至少含 6 位数字的有效联系电话。'
    return
  }
  saving.value = true
  try {
    const payload = { ...form }
    const response = editingId.value ? await updateAddress(editingId.value, payload) : await createAddress(payload)
    if (response.code !== 200) throw new Error(response.message || '保存失败')
    const index = addresses.value.findIndex(item => item.id_wsh === editingId.value)
    if (editingId.value && index !== -1) {
      addresses.value.splice(index, 1, { ...addresses.value[index], ...payload, ...(response.data || {}) })
    } else if (response.data) {
      addresses.value.push({ ...payload, ...response.data })
    } else {
      await loadAddresses(true)
    }
    appStore.addToast(editingId.value ? '联系人已更新' : '联系人已添加', 'success')
    showForm.value = false
  } catch (error) {
    formError.value = errorText(error, '保存失败')
  } finally {
    saving.value = false
  }
}

function requestDelete(address) { deleteTarget.value = address; deleteError.value = '' }
function closeDeleteDialog() { if (!deleting.value) { deleteTarget.value = null; deleteError.value = '' } }

async function deleteAddress() {
  if (!deleteTarget.value || deleting.value) return
  deleting.value = true
  deleteError.value = ''
  try {
    const response = await deleteAddressApi(deleteTarget.value.id_wsh)
    if (response.code !== 200) throw new Error(response.message || '删除失败')
    addresses.value = addresses.value.filter(item => item.id_wsh !== deleteTarget.value.id_wsh)
    if (deleteTarget.value.is_default_wsh && addresses.value.length) await loadAddresses(true)
    deleteTarget.value = null
    appStore.addToast('联系人已删除', 'success')
  } catch (error) {
    deleteError.value = errorText(error, '删除失败')
  } finally {
    deleting.value = false
  }
}

async function setDefault(id) {
  if (defaultingId.value) return
  defaultingId.value = id
  try {
    const response = await setDefaultAddress(id)
    if (response.code !== 200) throw new Error(response.message || '设置失败')
    addresses.value.forEach(address => { address.is_default_wsh = address.id_wsh === id })
    appStore.addToast('已设为默认联系人', 'success')
  } catch (error) {
    appStore.addToast(errorText(error, '设置默认联系人失败'), 'error')
  } finally {
    defaultingId.value = null
  }
}

onMounted(() => loadAddresses())
</script>

<style scoped>
.addresses-page { width: 100%; }
.address-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: var(--space-4); }
.address-card { display: flex; flex-direction: column; gap: var(--space-4); }
.address-card.is-default { border-color: color-mix(in srgb, var(--ref-brand) 36%, var(--ref-line)); }
.address-card__header { display: flex; align-items: flex-start; justify-content: space-between; gap: var(--space-3); }
.address-card__header h2 { font-size: var(--text-base); line-height: var(--leading-tight); }
.address-card__header p { margin-top: var(--space-1); color: var(--ref-muted); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }
.address-card__header > div { overflow-wrap: anywhere; }
.address-card__header .badge { flex-shrink: 0; }
.address-card__actions { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); padding-top: var(--space-4); border-top: 1px solid var(--ref-line); }
.address-card__actions > div { display: flex; gap: var(--space-2); }
.address-card__note { color: var(--ref-muted); font-size: var(--text-xs); }
.text-danger { color: var(--ref-danger); }
.address-form { display: grid; }
.inline-alert { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); padding: var(--space-3) var(--space-4); color: var(--ref-danger); background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface)); border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line)); border-radius: var(--radius-control); }

@media (max-width: 800px) {
  .address-grid { grid-template-columns: 1fr; }
}
@media (max-width: 520px) {
  .address-card__actions { align-items: flex-start; flex-direction: column; }
}
</style>
