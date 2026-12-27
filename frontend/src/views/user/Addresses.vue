<template>
  <div class="addresses-page section-stack">
    <PageHeader title="接送地址" description="上门接送、送回和到家服务会使用这里的地址。默认地址会在下单时自动带入。">
      <button class="btn btn-primary" type="button" @click="openAdd">添加地址</button>
    </PageHeader>

    <LoadingSpinner v-if="loading && !addresses.length" text="正在加载接送地址…" />

    <EmptyState v-else-if="loadError && !addresses.length" icon="!" title="地址加载失败" :description="loadError">
      <button class="btn btn-primary" type="button" @click="loadAddresses()">重新加载</button>
    </EmptyState>

    <EmptyState
      v-else-if="!addresses.length"
      icon="址"
      title="还没有接送地址"
      description="添加常用地址后，预约上门接送时不必重复填写联系人和门牌号。"
    >
      <button class="btn btn-primary" type="button" @click="openAdd">添加地址</button>
    </EmptyState>

    <template v-else>
      <div v-if="loadError" class="inline-alert" role="alert">
        <span>{{ loadError }}</span>
        <button class="btn btn-sm btn-secondary" type="button" @click="loadAddresses(true)">重试</button>
      </div>
      <div class="address-grid">
        <article v-for="address in sortedAddresses" :key="address.id_wsh" class="card address-card" :class="{ 'is-default': address.is_default_wsh }">
          <header class="address-card__header">
            <div>
              <h2>{{ address.name_wsh || '未填写联系人' }}</h2>
              <p>{{ address.phone_wsh || '未填写电话' }}</p>
            </div>
            <span v-if="address.is_default_wsh" class="badge badge-primary">默认地址</span>
          </header>
          <div class="address-card__body">
            <p>{{ address.address_wsh || '未填写地址' }}</p>
            <strong>{{ address.detail_wsh || '未填写详细地址' }}</strong>
            <small v-if="hasCoordinates(address)">{{ Number(address.latitude_wsh).toFixed(4) }}, {{ Number(address.longitude_wsh).toFixed(4) }}</small>
          </div>
          <footer class="address-card__actions">
            <button v-if="!address.is_default_wsh" class="btn btn-secondary btn-sm" type="button" :disabled="defaultingId === address.id_wsh" @click="setDefault(address.id_wsh)">
              {{ defaultingId === address.id_wsh ? '设置中…' : '设为默认' }}
            </button>
            <span v-else class="address-card__note">下单时默认使用</span>
            <div>
              <button class="btn btn-secondary btn-sm" type="button" @click="openEdit(address)">编辑</button>
              <button class="btn btn-secondary btn-sm text-danger" type="button" @click="requestDelete(address)">删除</button>
            </div>
          </footer>
        </article>
      </div>
    </template>

    <AppDialog
      :visible="showForm"
      :title="editingId ? '编辑地址' : '添加地址'"
      description="地址和坐标用于接送司机导航，保存后可在下单时选用。"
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
            <input id="address-name" v-model.trim="form.name_wsh" required autocomplete="name">
          </div>
          <div class="form-group">
            <label for="address-phone">电话</label>
            <input id="address-phone" v-model.trim="form.phone_wsh" type="tel" required autocomplete="tel">
          </div>
        </div>
        <div class="form-group">
          <label>所在地址</label>
          <AmapAddressPicker
            v-model="form.address_wsh"
            v-model:latitude="form.latitude_wsh"
            v-model:longitude="form.longitude_wsh"
            placeholder="搜索地址或点击定位"
          />
        </div>
        <div class="form-group">
          <label for="address-detail">门牌号与补充说明</label>
          <input id="address-detail" v-model.trim="form.detail_wsh" required placeholder="例如：3 号楼 502 室，请提前联系">
        </div>
      </form>
      <template #footer>
        <button class="btn btn-secondary" type="button" :disabled="saving" @click="closeForm">取消</button>
        <button class="btn btn-primary" type="submit" form="address-form" :disabled="saving">{{ saving ? '保存中…' : '保存地址' }}</button>
      </template>
    </AppDialog>

    <AppDialog
      :visible="!!deleteTarget"
      title="删除这个接送地址？"
      description="删除后，下单时将无法再直接选择该地址。"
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
import AmapAddressPicker from '@/components/common/AmapAddressPicker.vue'
import { useAppStore } from '@/stores/app'
import { getAddresses, createAddress, updateAddress, deleteAddress as deleteAddressApi, setDefaultAddress } from '@/api/address'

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
const form = reactive({ name_wsh: '', phone_wsh: '', address_wsh: '', detail_wsh: '', latitude_wsh: null, longitude_wsh: null })

const sortedAddresses = computed(() => [...addresses.value].sort((a, b) => Number(Boolean(b.is_default_wsh)) - Number(Boolean(a.is_default_wsh))))

function errorText(error, fallback) { return error?.response?.data?.message || error?.message || fallback }
function hasCoordinates(address) { return address.latitude_wsh != null && address.longitude_wsh != null }
function resetForm() {
  Object.assign(form, { name_wsh: '', phone_wsh: '', address_wsh: '', detail_wsh: '', latitude_wsh: null, longitude_wsh: null })
  editingId.value = null
  formError.value = ''
}

async function loadAddresses(silent = false) {
  if (!silent) loading.value = true
  loadError.value = ''
  try {
    const response = await getAddresses()
    if (response.code !== 200) throw new Error(response.message || '地址加载失败')
    addresses.value = Array.isArray(response.data) ? response.data : []
  } catch (error) {
    loadError.value = errorText(error, '地址加载失败')
  } finally {
    loading.value = false
  }
}

function openAdd() { resetForm(); showForm.value = true }
function openEdit(address) {
  Object.assign(form, {
    name_wsh: address.name_wsh || '', phone_wsh: address.phone_wsh || '',
    address_wsh: address.address_wsh || '', detail_wsh: address.detail_wsh || '',
    latitude_wsh: address.latitude_wsh ?? null, longitude_wsh: address.longitude_wsh ?? null,
  })
  editingId.value = address.id_wsh
  formError.value = ''
  showForm.value = true
}
function closeForm() { if (!saving.value) showForm.value = false }

async function saveAddress() {
  if (saving.value) return
  formError.value = ''
  if (!form.name_wsh || !form.phone_wsh || !form.address_wsh || !form.detail_wsh) {
    formError.value = '请完整填写联系人、电话、地址和门牌号。'
    return
  }
  if (!hasCoordinates(form)) {
    formError.value = '请从地图搜索结果中选择地址，或重新定位后再保存。'
    return
  }
  saving.value = true
  try {
    const existing = addresses.value.find(item => item.id_wsh === editingId.value)
    const payload = {
      ...form,
      ...(existing ? { is_default_wsh: Boolean(existing.is_default_wsh) } : {}),
    }
    const response = existing ? await updateAddress(existing.id_wsh, payload) : await createAddress(payload)
    if (response.code !== 200) throw new Error(response.message || '保存失败')
    const index = addresses.value.findIndex(item => item.id_wsh === editingId.value)
    if (editingId.value && index !== -1) {
      addresses.value.splice(index, 1, { ...addresses.value[index], ...payload, ...(response.data || {}) })
    } else if (response.data) {
      addresses.value.push({ ...payload, ...response.data })
    } else {
      await loadAddresses(true)
    }
    appStore.addToast(editingId.value ? '地址已更新' : '地址已添加', 'success')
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
    deleteTarget.value = null
    appStore.addToast('地址已删除', 'success')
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
    appStore.addToast('已设为默认地址', 'success')
  } catch (error) {
    appStore.addToast(errorText(error, '设置默认地址失败'), 'error')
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
.address-card__body { display: grid; flex: 1; gap: var(--space-1); }
.address-card__body p { color: var(--ref-ink-soft); overflow-wrap: anywhere; }
.address-card__body strong { font-weight: 600; overflow-wrap: anywhere; }
.address-card__body small { margin-top: var(--space-2); color: var(--ref-muted); font-size: var(--text-xs); font-variant-numeric: tabular-nums; }
.address-card__actions { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); padding-top: var(--space-4); border-top: 1px solid var(--ref-line); }
.address-card__actions > div { display: flex; gap: var(--space-2); }
.address-card__note { color: var(--ref-muted); font-size: var(--text-xs); }
.text-danger { color: var(--ref-danger); }
.address-form { display: grid; }
.address-form :deep(.amap-address-picker .form-control) { min-height: var(--control-height); padding-inline: var(--space-3); border: 1px solid var(--ref-line); border-radius: var(--radius-control); background: var(--ref-surface); color: var(--ref-ink); }
.address-form :deep(.amap-address-picker .btn) { min-height: var(--control-height); padding-inline: var(--space-3); border: 1px solid var(--ref-line); border-radius: var(--radius-control); background: var(--ref-surface); color: var(--ref-ink-soft); }
.inline-alert { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); padding: var(--space-3) var(--space-4); color: var(--ref-danger); background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface)); border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line)); border-radius: var(--radius-control); }

@media (max-width: 800px) {
  .address-grid { grid-template-columns: 1fr; }
}
@media (max-width: 520px) {
  .address-card__actions { align-items: flex-start; flex-direction: column; }
}
</style>
