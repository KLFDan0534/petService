<template>
  <div class="page-shell">
    <PageHeader title="资质审核" description="审核服务人员提交的资质材料。" />
    <DataTable :columns="[
      { key: 'id_wsh', label: 'ID' },
      { key: 'title_wsh', label: '资质类型' },
      { key: 'user_id_wsh', label: '提交用户ID' },
      { key: 'summary_wsh', label: '说明' },
      { key: 'status_wsh', label: '状态' },
      { key: 'created_at_wsh', label: '提交时间' },
    ]" :data="pagedList">
      <template #default="{ row }">
        <div style="display:flex;gap:4px;flex-wrap:wrap">
          <template v-if="row.file_url_wsh">
            <a v-for="(url, i) in parseImages(row.file_url_wsh)" :key="i" :href="url" target="_blank" class="btn btn-sm btn-outline" style="text-decoration:none">文件{{ parseImages(row.file_url_wsh).length > 1 ? i + 1 : '' }}</a>
          </template>
          <button v-if="row.status_wsh === 'pending'" class="btn btn-sm btn-success" @click="approve(row)">通过</button>
          <button v-if="row.status_wsh === 'pending'" class="btn btn-sm btn-danger" @click="showReject(row)">驳回</button>
        </div>
      </template>
    </DataTable>
    <PaginationBar
      :page="currentPage"
      :page-size="pageSize"
      :total="total"
      :page-sizes="pageSizes"
      label="资质列表分页"
      @update:page="setPage"
      @update:page-size="setPageSize"
    />
    <div v-if="!list.length" style="text-align:center;padding:40px;color:var(--color-muted-foreground)">暂无待审核资质</div>
    <Teleport to="body">
      <AppDialog
        :visible="showRejectDialog"
        :width="400"
        title="驳回资质"
        @close="showRejectDialog = false"
      >
        <p style="font-size:13px;color:var(--color-muted-foreground);margin-bottom:12px">资质：{{ rejectTarget?.title_wsh }}</p>
        <textarea v-model="rejectRemark" class="form-control" rows="3" placeholder="驳回原因（选填）"></textarea>
        <template #footer>
          <button class="btn btn-outline btn-sm" @click="showRejectDialog = false">取消</button>
          <button class="btn btn-danger btn-sm" @click="doReject">确认驳回</button>
        </template>
      </AppDialog>
    </Teleport>
  </div>
</template>

<script setup>
import { parseImages } from '@/utils/media'
import { ref, onMounted } from 'vue'
import { useAppStore } from '@/stores/app'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { getPendingQualifications, approveQualification, rejectQualification } from '@/api/qualification'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

const appStore = useAppStore()
const list = ref([])
const { currentPage, pageSize, pageSizes, total, paged: pagedList, setPage, setPageSize } = usePagination(list)
const showRejectDialog = ref(false)
const rejectTarget = ref(null)
const rejectRemark = ref('')

onMounted(loadList)

async function loadList() {
  try {
    const r = await getPendingQualifications()
    if (r.code === 200) list.value = r.data || []
  } catch (e) {}
}

// 审核人要一起报给后端，方便查是谁批的，所以从本地登录信息里取当前用户 id
async function approve(row) {
  if (!confirm(`确定通过该资质？`)) return
  try {
    const userStr = localStorage.getItem('user')
    const user = userStr ? JSON.parse(userStr) : null
    const r = await approveQualification(row.id_wsh, user?.id_wsh || 0)
    if (r.code === 200) { appStore.addToast('已通过', 'success'); await loadList() }
  } catch (e) { appStore.addToast('操作失败', 'error') }
}

// 驳回要填原因，所以先把当前这条存住，等弹窗里点确认再一起提交
function showReject(row) {
  rejectTarget.value = row
  rejectRemark.value = ''
  showRejectDialog.value = true
}

async function doReject() {
  try {
    const userStr = localStorage.getItem('user')
    const user = userStr ? JSON.parse(userStr) : null
    const r = await rejectQualification(rejectTarget.value.id_wsh, user?.id_wsh || 0, rejectRemark.value || undefined)
    if (r.code === 200) { appStore.addToast('已驳回', 'success'); showRejectDialog.value = false; await loadList() }
  } catch (e) { appStore.addToast('操作失败', 'error') }
}
</script>
