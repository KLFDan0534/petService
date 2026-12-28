<template>
  <div class="page-shell">
    <PageHeader title="内容审核" description="审核用户提交的评价，维护平台内容质量。" />
    <DataTable :columns="[{key:'id_wsh',label:'ID'},{key:'target_type_wsh',label:'内容类型'},{key:'reporter_id_wsh',label:'提交者'},{key:'status_label_wsh',label:'状态'}]" :data="reviews" :loading="loading">
      <template #default="{ row }">
        <div style="display:flex;gap:8px">
          <button v-if="row.status_wsh === 'pending'" class="btn btn-sm btn-success" @click="approve(row.id_wsh)">通过</button>
          <button v-if="row.status_wsh === 'pending'" class="btn btn-sm btn-danger" @click="reject(row.id_wsh)">拒绝</button>
        </div>
      </template>
    </DataTable>

    <PaginationBar
      v-model:page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      :loading="loading"
      label="内容审核分页"
      @update:page="loadReviews"
    />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useAppStore } from '@/stores/app'
import DataTable from '@/components/common/DataTable.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { getReviews, approveReview, rejectReview } from '@/api/rating'
import { ReviewStatus, enrichWithStatus } from '@/constants/statusMaps'


const appStore = useAppStore()
// 审核列表：后端 /api/reviews 已支持分页，这里补上翻页
const reviews = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)

function enrichReview(r) {
  return enrichWithStatus(r, 'status_wsh', ReviewStatus)
}

async function loadReviews() {
  loading.value = true
  try {
    const r = await getReviews({ page: page.value, size: size.value })
    if (r.code === 200) {
      const data = r.data || {}
      reviews.value = (data.list || []).map(enrichReview)
      total.value = data.total || 0
      if (data.page) page.value = data.page
    }
  } catch (e) {
    // 失败保留上一次结果
  } finally {
    loading.value = false
  }
}

onMounted(loadReviews)

// 通过和拒绝都只是改状态，改完重新拉一遍列表
async function approve(id) { try { await approveReview(id); appStore.addToast('已通过', 'success'); await loadReviews() } catch (e) { appStore.addToast('操作失败', 'error') } }
async function reject(id) { try { await rejectReview(id); appStore.addToast('已拒绝', 'success'); await loadReviews() } catch (e) { appStore.addToast('操作失败', 'error') } }
</script>
