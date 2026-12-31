<template>
  <div class="page-shell">
    <PageHeader title="商家管理" description="审核商家入驻申请，并维护商家状态。">
      <button class="btn btn-outline" type="button" :disabled="loading" @click="loadMerchants">
        {{ loading ? '刷新中…' : '刷新' }}
      </button>
    </PageHeader>

    <DataTable
      :columns="columns"
      :data="pagedMerchants"
      row-key="id_wsh"
      :loading="loading"
      :error="errorMessage"
      empty-text="暂无商家"
      empty-description="新的商家入驻申请会出现在这里。"
      @retry="loadMerchants"
    >
      <template #default="{ row }">
        <div class="row-actions">
          <button
            v-if="row.status_wsh === 0"
            class="btn btn-sm btn-success"
            type="button"
            :disabled="submitting"
            @click="runDirect(row.id_wsh, approveMerchant, '已通过')"
          >
            通过
          </button>
          <button
            v-if="row.status_wsh === 0"
            class="btn btn-sm btn-danger"
            type="button"
            :disabled="submitting"
            @click="runDirect(row.id_wsh, rejectMerchant, '已拒绝')"
          >
            拒绝
          </button>
          <select
            class="merchant-status"
            :value="row.status_wsh"
            :disabled="submitting"
            aria-label="商家状态"
            @change="confirmChangeStatus(row, $event)"
          >
            <option :value="0">待审核</option>
            <option :value="1">已通过</option>
            <option :value="2">已拒绝</option>
          </select>
          <button
            class="btn btn-sm btn-danger"
            type="button"
            :disabled="submitting"
            @click="askDelete(row)"
          >
            删除
          </button>
        </div>
      </template>
    </DataTable>
    <PaginationBar
      :page="currentPage"
      :page-size="pageSize"
      :total="total"
      :page-sizes="pageSizes"
      label="门店列表分页"
      @update:page="setPage"
      @update:page-size="setPageSize"
    />

    <AppDialog
      :visible="!!pendingAction"
      size="sm"
      :title="pendingAction?.title"
      @close="closePending"
    >
      <p class="confirm-text">{{ pendingAction?.description }}</p>
      <template #footer>
        <button class="btn btn-outline" type="button" :disabled="submitting" @click="closePending">取消</button>
        <button
          :class="['btn', pendingAction?.danger ? 'btn-danger' : 'btn-primary']"
          type="button"
          :disabled="submitting"
          @click="runPending"
        >
          {{ submitting ? '处理中…' : pendingAction?.confirmText || '确认' }}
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
import { useAppStore } from '@/stores/app'
import {
  getMerchants,
  approveMerchant,
  rejectMerchant,
  updateMerchantStatus,
  deleteMerchant as deleteMerchantApi,
} from '@/api/merchant'
import { MerchantStatus, enrichWithStatus } from '@/constants/statusMaps'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

const appStore = useAppStore()
const route = useRoute()
// 商家状态就三种：待审核 / 已通过 / 已拒绝
const merchants = ref([])
const { currentPage, pageSize, pageSizes, total, paged: pagedMerchants, setPage, setPageSize } = usePagination(merchants)
const loading = ref(false)
const errorMessage = ref('')
const submitting = ref(false)
const pendingAction = ref(null)

const columns = [
  { key: 'id_wsh', label: 'ID' },
  { key: 'name_wsh', label: '商家名称' },
  { key: 'phone_wsh', label: '联系人' },
  { key: 'status_label_wsh', label: '状态' },
]

function enrichMerchant(merchant) {
  return enrichWithStatus(merchant, 'status_wsh', MerchantStatus)
}

async function loadMerchants() {
  if (loading.value) return
  loading.value = true
  errorMessage.value = ''
  try {
    const response = await getMerchants()
    if (response.code !== 200) throw new Error(response.message || '商家列表加载失败')
    merchants.value = (Array.isArray(response.data) ? response.data : []).map(enrichMerchant)
  } catch (caught) {
    errorMessage.value = caught?.message || '商家列表加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

// 后端业务失败也按异常处理，避免界面提示成功但实际没改
function ensureOk(response) {
  if (response && typeof response.code === 'number' && response.code !== 200) {
    throw new Error(response.message || '操作失败')
  }
  return response
}

async function execute(request, successMessage) {
  try {
    ensureOk(await request())
    appStore.addToast(successMessage, 'success')
    await loadMerchants()
  } catch (caught) {
    appStore.addToast(caught?.message || '操作失败', 'error')
  }
}

// 通过 / 拒绝直接执行，提交期间禁用所有行操作防止连点
async function runDirect(id, request, successMessage) {
  if (submitting.value) return
  submitting.value = true
  try {
    await execute(() => request(id), successMessage)
  } finally {
    submitting.value = false
  }
}

// 下拉框先回退到当前值，确认后再提交，取消或失败都不会显示错误状态
function confirmChangeStatus(row, event) {
  const nextStatus = Number(event.target.value)
  event.target.value = row.status_wsh
  if (nextStatus === row.status_wsh || submitting.value) return
  const label = MerchantStatus[nextStatus]?.label || String(nextStatus)
  pendingAction.value = {
    title: '变更商家状态',
    description: `确定将「${row.name_wsh || row.id_wsh}」的状态变更为“${label}”？`,
    confirmText: '确认变更',
    run: () => execute(() => updateMerchantStatus(row.id_wsh, nextStatus), `状态已变更为 ${label}`),
  }
}

function askDelete(row) {
  if (submitting.value) return
  pendingAction.value = {
    title: '删除商家',
    description: `确定删除商家「${row.name_wsh || row.id_wsh}」吗？删除后无法恢复。`,
    confirmText: '删除',
    danger: true,
    run: () => execute(() => deleteMerchantApi(row.id_wsh), '已删除'),
  }
}

function closePending() {
  if (submitting.value) return
  pendingAction.value = null
}

async function runPending() {
  const pending = pendingAction.value
  if (!pending || submitting.value) return
  submitting.value = true
  try {
    await pending.run()
  } finally {
    submitting.value = false
    pendingAction.value = null
  }
}

// 路由复用时重新加载
watch(() => route?.fullPath, (next, prev) => {
  if (prev && next !== prev && route?.name === 'AdminMerchants') loadMerchants()
})

onMounted(loadMerchants)
</script>

<style scoped>
.row-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
}

.merchant-status {
  width: 112px;
}

.confirm-text {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}
</style>
