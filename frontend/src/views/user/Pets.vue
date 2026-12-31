<template>
  <div class="pets-page section-stack">
    <PageHeader title="我的宠物" :description="summaryText">
      <button class="btn btn-secondary" type="button" :disabled="loading || refreshing" @click="loadPets(true)">
        {{ refreshing ? '同步中…' : '刷新' }}
      </button>
      <button class="btn btn-primary" type="button" @click="openAddForm">添加宠物</button>
    </PageHeader>

    <div v-if="typeGroups.length > 1 && !loading" class="filter-bar" role="tablist" aria-label="按宠物类型筛选">
      <button
        v-for="group in [{ type: 'all', count: pets.length }, ...typeGroups]"
        :key="group.type"
        type="button"
        role="tab"
        class="filter-chip"
        :class="{ 'is-active': typeFilter === group.type }"
        :aria-selected="typeFilter === group.type"
        @click="typeFilter = group.type"
      >
        {{ group.type === 'all' ? '全部' : petTypeLabel(group.type) }}
        <span>{{ group.count }}</span>
      </button>
    </div>

    <LoadingSpinner v-if="loading && !pets.length" text="正在加载宠物档案…" />

    <EmptyState v-else-if="loadError && !pets.length" icon="!" title="宠物档案加载失败" :description="loadError">
      <button class="btn btn-primary" type="button" @click="loadPets()">重新加载</button>
    </EmptyState>

    <EmptyState
      v-else-if="!pets.length"
      icon="宠"
      title="还没有宠物档案"
      description="添加第一只宠物后，下单时会自动带入品种、体重与照护要求。"
    >
      <button class="btn btn-primary" type="button" @click="openAddForm">添加宠物</button>
      <router-link to="/services" class="btn btn-secondary">浏览照护服务</router-link>
    </EmptyState>

    <EmptyState
      v-else-if="!visiblePets.length"
      icon="无"
      title="当前类型下没有宠物"
      description="切换筛选条件即可查看其他宠物档案。"
    >
      <button class="btn btn-secondary" type="button" @click="typeFilter = 'all'">查看全部</button>
    </EmptyState>

    <template v-else>
      <div v-if="loadError" class="inline-alert" role="alert">
        <span>{{ loadError }}</span>
        <button class="btn btn-sm btn-secondary" type="button" @click="loadPets(true)">重试</button>
      </div>
      <PetList :pets="pagedPets" @edit="editPet" @delete="requestDelete" @view="viewPet" />
      <PaginationBar
        :page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="pageSizes"
        label="宠物列表分页"
        @update:page="setPage"
        @update:page-size="setPageSize"
      />

    </template>

    <PetFormDialog
      :visible="showAddForm"
      :pet="editingPet"
      :saving="saving"
      :server-error="serverError"
      @save="handleSave"
      @close="closeForm"
    />

    <AppDialog
      :visible="confirmDelete !== null"
      title="删除这份宠物档案？"
      description="照片、照护说明与健康信息会一并移除。已完成订单不受影响。"
      :show-close="!deleting"
      :close-on-overlay="!deleting"
      @close="closeDeleteDialog"
    >
      <p v-if="deleteError" class="inline-alert" role="alert">{{ deleteError }}</p>
      <template #footer>
        <button class="btn btn-secondary" type="button" :disabled="deleting" @click="closeDeleteDialog">取消</button>
        <button class="btn btn-danger" type="button" :disabled="deleting" @click="doDelete">{{ deleting ? '删除中…' : '确认删除' }}</button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import PetList from '@/components/pet/PetList.vue'
import PetFormDialog from '@/components/pet/PetFormDialog.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { ensureProfileRequirement, PROFILE_ACTIONS } from '@/utils/profileRequirements'
import { getPets, createPet, updatePet, deletePet as deletePetApi } from '@/api/pet'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()
const pets = ref([])
const loading = ref(true)
const refreshing = ref(false)
const loadError = ref('')
const saving = ref(false)
const showAddForm = ref(false)
const editingPet = ref(null)
const serverError = ref('')
const confirmDelete = ref(null)
const deleting = ref(false)
const deleteError = ref('')
const typeFilter = ref('all')
const typeMap = { dog: '狗', cat: '猫', rabbit: '兔子', bird: '鸟', fish: '鱼', hamster: '仓鼠', other: '其他' }

const typeGroups = computed(() => {
  const counts = new Map()
  pets.value.forEach(pet => {
    const type = normalizeType(pet.type_wsh)
    counts.set(type, (counts.get(type) || 0) + 1)
  })
  return [...counts].map(([type, count]) => ({ type, count }))
})
const visiblePets = computed(() => typeFilter.value === 'all' ? pets.value : pets.value.filter(pet => normalizeType(pet.type_wsh) === typeFilter.value))
const { currentPage, pageSize, pageSizes, total, paged: pagedPets, setPage, setPageSize } = usePagination(visiblePets)
watch(typeFilter, () => { currentPage.value = 1 })
const incompleteCount = computed(() => pets.value.filter(pet => !pet.description_wsh).length)
const summaryText = computed(() => {
  if (loading.value && !pets.value.length) return '正在同步宠物档案…'
  if (!pets.value.length) return '添加宠物后，下单时可直接选择它的档案。'
  return incompleteCount.value ? `共 ${pets.value.length} 只宠物，其中 ${incompleteCount.value} 份档案待完善。` : `共 ${pets.value.length} 只宠物，档案信息完整。`
})

function normalizeType(type) { return String(type || 'other').toLowerCase() }
function petTypeLabel(type) { return typeMap[normalizeType(type)] || type || '其他' }
function errorText(error, fallback) { return error?.response?.data?.message || error?.message || fallback }

async function loadPets(silent = false) {
  if (refreshing.value) return
  if (silent) refreshing.value = true
  else loading.value = true
  loadError.value = ''
  try {
    const response = await getPets()
    if (response.code !== 200) throw new Error(response.message || '加载宠物失败')
    pets.value = Array.isArray(response.data) ? response.data : []
  } catch (error) {
    loadError.value = errorText(error, '加载宠物失败')
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

async function openAddForm() {
  const allowed = await ensureProfileRequirement(PROFILE_ACTIONS.ADD_PET, { authStore, appStore, router })
  if (!allowed) return
  editingPet.value = null
  serverError.value = ''
  showAddForm.value = true
}

function viewPet(id) { router.push(`/pets/${id}`) }
function editPet(pet) { editingPet.value = pet; serverError.value = ''; showAddForm.value = true }
function closeForm() { if (!saving.value) { showAddForm.value = false; editingPet.value = null; serverError.value = '' } }

async function handleSave(payload) {
  if (saving.value) return
  saving.value = true
  serverError.value = ''
  try {
    const response = editingPet.value ? await updatePet(editingPet.value.id_wsh, payload) : await createPet(payload)
    if (response.code !== 200) {
      serverError.value = response.message || '保存失败'
      return
    }
    appStore.addToast(editingPet.value ? '更新成功' : '添加成功', 'success')
    showAddForm.value = false
    editingPet.value = null
    await loadPets(true)
  } catch (error) {
    serverError.value = errorText(error, '操作失败')
    appStore.addToast(serverError.value, 'error')
  } finally {
    saving.value = false
  }
}

function requestDelete(id) { confirmDelete.value = id; deleteError.value = '' }
function closeDeleteDialog() { if (!deleting.value) { confirmDelete.value = null; deleteError.value = '' } }

async function doDelete() {
  if (!confirmDelete.value || deleting.value) return
  deleting.value = true
  deleteError.value = ''
  try {
    const response = await deletePetApi(confirmDelete.value)
    if (response.code !== 200) throw new Error(response.message || '删除失败')
    appStore.addToast('删除成功', 'success')
    confirmDelete.value = null
    await loadPets(true)
  } catch (error) {
    deleteError.value = errorText(error, '删除失败')
  } finally {
    deleting.value = false
  }
}

onMounted(() => loadPets())
</script>

<style scoped>
.pets-page { width: 100%; }
.filter-bar { display: flex; gap: var(--space-2); overflow-x: auto; }
.filter-chip { display: inline-flex; min-height: var(--control-height-xs); flex: 0 0 auto; align-items: center; gap: var(--space-2); padding: 0 var(--space-3); color: var(--ref-ink-soft); background: var(--ref-surface); border: 1px solid var(--ref-line); border-radius: var(--radius-full); font-size: var(--text-xs); }
.filter-chip.is-active { color: var(--ref-on-brand); background: var(--ref-brand); border-color: var(--ref-brand); }
.filter-chip span { font-variant-numeric: tabular-nums; opacity: 0.78; }
.inline-alert { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); padding: var(--space-3) var(--space-4); color: var(--ref-danger); background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface)); border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line)); border-radius: var(--radius-control); }
</style>
