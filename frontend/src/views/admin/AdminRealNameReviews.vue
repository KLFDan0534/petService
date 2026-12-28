<template>
  <div class="page-shell">
    <PageHeader title="实名认证审核" description="审核用户实名认证资料，保障交易安全。" />
    <div style="display:flex;gap:8px;margin-bottom:16px">
      <button v-for="t in tabs" :key="t.key" :class="['btn', activeTab === t.key ? 'btn-primary' : 'btn-outline', 'btn-sm']"
        type="button" @click="changeTab(t.key)">{{ t.label }}</button>
    </div>
    <div style="margin-bottom:12px">
      <input v-model="keyword" class="form-control" placeholder="搜索用户名/昵称/真实姓名" style="width:280px"
        @keyup.enter="applySearch">
    </div>
    <DataTable :columns="[
      { key: 'id_wsh', label: 'ID' },
      { key: 'username_wsh', label: '用户名' },
      { key: 'nickname_wsh', label: '昵称' },
      { key: 'real_name_wsh', label: '真实姓名' },
      { key: 'id_card_no_wsh', label: '身份证号' },
      { key: 'phone_wsh', label: '手机号' },
      { key: 'status_label_wsh', label: '状态' },
      { key: 'reject_reason_wsh', label: '驳回原因' },
      { key: 'created_at_wsh', label: '注册时间' },
    ]"
      :data="reviews"
      :loading="loading"
    >
      <template #default="{ row }">
        <div style="display:flex;gap:4px;flex-wrap:wrap">
          <button v-if="row.real_name_status_wsh === 1" class="btn btn-sm btn-success" @click="approve(row)">通过</button>
          <button v-if="row.real_name_status_wsh === 1" class="btn btn-sm btn-danger" @click="showReject(row)">驳回</button>
        </div>
      </template>
    </DataTable>
    <PaginationBar
      v-model:page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      :loading="loading"
      label="实名认证列表分页"
      @update:page="loadList"
    />
    <Teleport to="body">
      <AppDialog
        :visible="showRejectDialog"
        :width="400"
        title="驳回实名认证"
        @close="showRejectDialog = false"
      >
        <p style="font-size:13px;color:var(--color-muted-foreground);margin-bottom:12px">用户：{{ rejectTarget?.real_name_wsh || rejectTarget?.username_wsh }}</p>
        <textarea v-model="rejectReason" class="form-control" rows="3" placeholder="驳回原因（选填）"></textarea>
        <template #footer>
          <button class="btn btn-outline btn-sm" @click="showRejectDialog = false">取消</button>
          <button class="btn btn-danger btn-sm" @click="doReject">确认驳回</button>
        </template>
      </AppDialog>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useAppStore } from '@/stores/app'
import { getRealNameReviews, approveRealNameReview, rejectRealNameReview } from '@/api/realNameReview'
import { RealNameStatus, enrichWithStatus } from '@/constants/statusMaps'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import PageHeader from '@/components/common/PageHeader.vue'

const appStore = useAppStore()
// 当前 tab、页码、搜索词都在这，切换 tab 会重新拉一次
const reviews = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const loading = ref(false)
const keyword = ref('')
const activeTab = ref('pending')
const tabs = [
  { key: 'pending', label: '待审核' },
  { key: 'all', label: '全部' },
  { key: 'approved', label: '已通过' },
  { key: 'rejected', label: '未通过' },
]
const showRejectDialog = ref(false)
const rejectTarget = ref(null)
const rejectReason = ref('')

// tab 换成接口要的数字状态，"全部"给 null 表示不加这个条件
const statusMap = { pending: 1, all: null, approved: 2, rejected: 3 }

onMounted(loadList)

// 这里是就地改这一行再返回，表格拿到的就直接带状态文字
function enrich(r) {
  enrichWithStatus(r, 'real_name_status_wsh', RealNameStatus, 'status_label_wsh')
  return r
}

// 页码和总页数用后端返回的，本地自己算容易算错
async function loadList() {
  loading.value = true
  try {
    const r = await getRealNameReviews({ page: page.value, size: size.value, status: statusMap[activeTab.value], q: keyword.value || undefined })
    if (r.code === 200) {
      reviews.value = (r.data.list || []).map(enrich)
      total.value = r.data.total || 0
      page.value = r.data.page || 1
    }
  } catch (e) {
    // 失败保留当前列表
  } finally {
    loading.value = false
  }
}

function changeTab(key) {
  activeTab.value = key
  page.value = 1
  loadList()
}

function applySearch() {
  page.value = 1
  loadList()
}

// 实名通过点错了不好撤回，先让管理员确认一遍
async function approve(row) {
  if (!confirm(`确定通过 ${row.real_name_wsh || row.username_wsh} 的实名认证？`)) return
  try {
    const r = await approveRealNameReview(row.id_wsh, { remark_wsh: '' })
    if (r.code === 200) { appStore.addToast('已通过', 'success'); await loadList() }
  } catch (e) { appStore.addToast('操作失败', 'error') }
}

function showReject(row) {
  rejectTarget.value = row
  rejectReason.value = ''
  showRejectDialog.value = true
}

// 驳回原因选填，没填就不带这个参数
async function doReject() {
  try {
    const r = await rejectRealNameReview(rejectTarget.value.id_wsh, { remark_wsh: rejectReason.value || undefined })
    if (r.code === 200) { appStore.addToast('已驳回', 'success'); showRejectDialog.value = false; await loadList() }
  } catch (e) { appStore.addToast('操作失败', 'error') }
}
</script>
