<template>
  <div class="merchant-cs-page">
    <PageHeader title="客服人员" description="审核客服申请。通过后，客服可代表本店回复用户消息。">
      <button class="btn btn-outline" type="button" :disabled="loading" @click="loadData">
        {{ loading ? '加载中...' : '刷新' }}
      </button>
    </PageHeader>

    <LoadingSpinner v-if="loading" text="正在取数据..." />

    <EmptyState
      v-else-if="loadError"
      tone="error"
      icon="!"
      title="客服人员没有加载出来"
      :description="loadError"
    >
      <button class="btn btn-primary" type="button" @click="loadData">重新加载</button>
    </EmptyState>

    <template v-else>
      <section class="cs-section" aria-label="待审核申请">
        <h2 class="section-title">待审核申请</h2>
        <DataTable :columns="pendingColumns" :data="pagedPending" row-key="id_wsh" empty-text="暂无待审核的申请">
          <template #default="{ row }">
            <div class="row-actions">
              <button class="btn btn-success btn-sm" type="button" @click="openReview(row, 'approve')">通过</button>
              <button class="btn btn-danger btn-sm" type="button" @click="openReview(row, 'reject')">拒绝</button>
            </div>
          </template>
        </DataTable>
      <PaginationBar
        :page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="pageSizes"
        label="待审核申请分页"
        @update:page="setPage"
        @update:page-size="setPageSize"
      />
      </section>

      <section class="cs-section" aria-label="已通过客服">
        <h2 class="section-title">已通过客服</h2>
        <DataTable :columns="staffColumns" :data="pagedStaff" row-key="id_wsh" empty-text="还没有通过审核的客服" />
        <PaginationBar
          :page="staffPage"
          :page-size="staffPageSize"
          :total="staffTotal"
          :page-sizes="staffPageSizes"
          label="已通过客服分页"
          @update:page="setStaffPage"
          @update:page-size="setStaffPageSize"
        />
      </section>
    </template>

    <!-- 通过和拒绝共用一个弹窗，标题和按钮文字跟着 action 变 -->
    <AppDialog
      :visible="!!pendingReview"
      :width="440"
      :title="pendingReview?.action === 'approve' ? '通过客服申请' : '拒绝客服申请'"
      @close="cancelReview"
    >
      <p class="review-target">{{ pendingReview?.name }}</p>
      <div class="form-group">
        <label for="cs-review-note">审核意见</label>
        <textarea id="cs-review-note" v-model="reviewNote" rows="4" placeholder="填写给申请人的审核意见" />
      </div>
      <template #footer>
        <button class="btn btn-secondary" type="button" @click="cancelReview">取消</button>
        <button
          :class="['btn', pendingReview?.action === 'approve' ? 'btn-success' : 'btn-danger']"
          type="button"
          :disabled="submitting"
          @click="submitReview"
        >
          {{ submitting ? '提交中...' : `确认${pendingReview?.action === 'approve' ? '通过' : '拒绝'}` }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useAppStore } from '@/stores/app'
import PageHeader from '@/components/common/PageHeader.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import DataTable from '@/components/common/DataTable.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import {
  approveCustomerServiceApplication,
  getMerchantCustomerServiceStaff,
  getPendingCustomerServiceApplications,
  rejectCustomerServiceApplication,
} from '@/api/merchantCustomerService'

const appStore = useAppStore()
const loading = ref(true)
const loadError = ref('')
const submitting = ref(false)
// 两份数据：还没审的申请，和已经通过、能干活儿的客服
const pendingApplications = ref([])
const staffList = ref([])
const { currentPage, pageSize, pageSizes, total, paged: pagedPending, setPage, setPageSize } = usePagination(pendingApplications)
const { currentPage: staffPage, pageSize: staffPageSize, pageSizes: staffPageSizes, total: staffTotal, paged: pagedStaff, setPage: setStaffPage, setPageSize: setStaffPageSize } = usePagination(staffList)
const pendingReview = ref(null)   // 正在审的那条，null 就是没开弹窗
const reviewNote = ref('')

// 表格要显示哪几列，key 对应下面补出来的那几个名字
const pendingColumns = [
  { label: '申请人', key: 'display_name_wsh' },
  { label: '账号', key: 'username_wsh' },
  { label: '申请说明', key: 'applicant_note_wsh' },
  { label: '申请时间', key: 'created_at_wsh' },
]

const staffColumns = [
  { label: '客服', key: 'display_name_wsh' },
  { label: '账号', key: 'username_wsh' },
  { label: '审核意见', key: 'review_note_wsh' },
  { label: '通过时间', key: 'reviewed_at_wsh' },
]

// 两个列表一起拉，省得来回跑两趟
async function loadData() {
  loading.value = true
  loadError.value = ''
  try {
    const [pendingResponse, staffResponse] = await Promise.all([
      getPendingCustomerServiceApplications(),
      getMerchantCustomerServiceStaff(),
    ])
    if (pendingResponse.code === 200) {
      pendingApplications.value = (pendingResponse.data || []).map(enrichApplication)
    }
    if (staffResponse.code === 200) {
      staffList.value = (staffResponse.data || []).map(enrichApplication)
    }
  } catch (error) {
    loadError.value = error?.message || '网络不可用，请稍后重试。'
  } finally {
    loading.value = false
  }
}

// 补一个能显示的名字和几个占位符，免得表格里出现空白格子
function enrichApplication(item) {
  const displayName = item.nickname_wsh || item.username_wsh || `用户 #${item.user_id_wsh}`
  return {
    ...item,
    display_name_wsh: displayName,
    applicant_note_wsh: item.applicant_note_wsh || '-',
    review_note_wsh: item.review_note_wsh || '-',
  }
}

// 点通过或拒绝先把这条记下来，弹窗再按 action 换标题和默认意见
function openReview(row, action) {
  pendingReview.value = {
    id: row.id_wsh,
    action,
    name: row.display_name_wsh,
  }
  reviewNote.value = action === 'approve' ? '欢迎加入客服团队' : ''
}

function cancelReview() {
  pendingReview.value = null
  reviewNote.value = ''
}

// 审核结果就两条路：通过的人进下面客服名单，拒绝的人从待审表里彻底消失
// 提交完关掉弹窗再重新拉两份列表，页面上的状态跟着一起变
async function submitReview() {
  if (!pendingReview.value || submitting.value) return
  submitting.value = true
  const action = pendingReview.value.action
  try {
    const response = action === 'approve'
      ? await approveCustomerServiceApplication(pendingReview.value.id, reviewNote.value.trim())
      : await rejectCustomerServiceApplication(pendingReview.value.id, reviewNote.value.trim())
    if (response.code === 200) {
      appStore.addToast(action === 'approve' ? '已通过客服申请' : '已拒绝客服申请', 'success')
      cancelReview()
      await loadData()
    }
  } catch {
    appStore.addToast('审核操作失败', 'error')
  } finally {
    submitting.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.merchant-cs-page {
  display: flex;
  flex-direction: column;
  gap: var(--space-8);
}

.section-title {
  margin-bottom: var(--space-3);
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-section);
  font-weight: 400;
  line-height: 1.33;
}

.row-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: var(--space-2);
}

.review-target {
  margin-bottom: var(--space-4);
  padding: var(--space-2) var(--space-3);
  color: var(--ref-ink);
  background: var(--ref-sand);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble-sm);
  font-weight: 700;
}
</style>
