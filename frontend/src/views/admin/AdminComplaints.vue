<template>
  <div class="page-shell admin-complaints-page">
    <PageHeader title="投诉管理" description="核对投诉证据和订单记录，向投诉人反馈处理结果。" />
    <div class="complaint-filters">
      <select v-model="filters.status_wsh" aria-label="投诉状态" class="form-control" @change="applyFilter">
        <option value="">全部状态</option>
        <option value="pending">待处理</option>
        <option value="processing">受理中</option>
        <option value="resolved">已处理</option>
        <option value="rejected">已驳回</option>
      </select>
      <input
        v-model="filters.keyword"
        class="form-control"
        aria-label="搜索投诉"
        placeholder="搜索标题或投诉内容"
        @keyup.enter="applyFilter"
      >
      <button class="btn btn-sm btn-primary" type="button" @click="applyFilter">筛选</button>
      <button class="btn btn-sm" type="button" @click="resetFilters">重置</button>
    </div>
    <DataTable :columns="columns" :data="complaints" :loading="loading" :error="listError" @retry="loadComplaints">
      <template #default="{ row }">
        <div class="row-actions">
          <button
            class="btn btn-sm btn-info"
            type="button"
            @click="openEvidence(row)"
          >
            查看证据
          </button>
          <button
            v-if="row.status_wsh === 'pending'"
            :disabled="submitting"
            class="btn btn-sm btn-info"
            type="button"
            @click="accept(row)"
          >
            受理
          </button>
          <button
            v-if="row.status_wsh === 'pending' || row.status_wsh === 'processing'"
            :disabled="submitting"
            class="btn btn-sm btn-success"
            type="button"
            @click="openReview(row, 'resolve')"
          >
            处理
          </button>
          <button
            v-if="row.status_wsh === 'pending' || row.status_wsh === 'processing'"
            :disabled="submitting"
            class="btn btn-sm btn-danger"
            type="button"
            @click="openReview(row, 'reject')"
          >
            驳回
          </button>
        </div>
      </template>
    </DataTable>

    <PaginationBar
      v-model:page="page"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      :loading="loading"
      label="投诉列表分页"
      @update:page="loadComplaints"
    />

    <AppDialog
      :visible="!!pendingReview"
      :width="500"
      :title="pendingReview?.action === 'resolve' ? '处理投诉' : '驳回投诉'"
      :description="pendingReview?.title"
      :show-close="!submitting"
      @close="cancelReview"
    >
      <div class="form-group">
        <label for="review-result">处理意见</label>
        <textarea id="review-result" v-model="reviewResult" rows="4" required :disabled="submitting" placeholder="说明核实情况和处理结果"></textarea>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" type="button" :disabled="submitting" @click="cancelReview">取消</button>
        <button
          :class="['btn', 'btn-sm', pendingReview?.action === 'resolve' ? 'btn-success' : 'btn-danger']"
          type="button"
          :disabled="submitting || !reviewResult.trim()"
          @click="submitReview"
        >
          {{ pendingReview?.action === 'resolve' ? '确认处理' : '确认驳回' }}
        </button>
      </template>
    </AppDialog>

    <AppDialog
      :visible="!!detail"
      :width="920"
      title="投诉证据"
      :description="detail && complaintLabel(detail.row)"
      @close="detail = null"
    >
      <div v-if="detail" class="evidence-content">
        <section class="evidence-section">
          <h3>投诉说明</h3>
          <p>{{ complaint.content_wsh }}</p>
          <div v-if="complaint.images_wsh" class="evidence-photos">
            <a
              v-for="(url, index) in parseImages(complaint.images_wsh).filter(attachment)"
              :key="url"
              :href="url"
              target="_blank"
              rel="noreferrer"
              class="evidence-photo"
            >
              <img :src="url" :alt="`投诉照片 ${index + 1}`" loading="lazy">
            </a>
          </div>
        </section>
        <section v-if="complaint.result_wsh" class="evidence-section">
          <h3>处理意见</h3>
          <p>{{ complaint.result_wsh }}</p>
        </section>

        <p v-if="detail.loading" role="status">正在读取订单记录和历史留言…</p>
        <p v-else-if="!detail.evidence || !detail.messages" role="alert">
          {{ !detail.evidence ? '订单记录' : '历史留言' }}加载失败
          <button type="button" class="btn btn-sm" @click="openEvidence(detail.row)">重试</button>
        </p>

        <section v-if="summary" class="evidence-summary">
          <span>订单状态 {{ getStatusLabel(OrderStatus, summary.order_status_wsh) }}</span>
          <span>聊天 {{ summary.chat_message_count_wsh || 0 }} 条</span>
          <span>照护记录 {{ summary.care_record_count_wsh || 0 }} 条</span>
        </section>
        <p v-else-if="detail.evidence && complaint.order_id_wsh" class="empty-inline">无法核对关联订单，未显示会话与照护记录。</p>

        <section v-for="group in conversations" :key="group.title" class="evidence-section">
          <h3>{{ group.title }}</h3>
          <div v-if="group.messages?.length" class="evidence-list">
            <article v-for="message in group.messages" :key="message.id_wsh" class="evidence-item">
              <div class="item-meta">
                <span>{{ participant(message.from_user_id_wsh, message.from_user_name_wsh) }} → {{ participant(message.to_user_id_wsh, message.to_user_name_wsh) }}</span>
                <time>{{ formatTime(message.created_at_wsh) }}</time>
              </div>
              <p v-if="message.content_wsh">{{ message.content_wsh }}</p>
              <a
                v-if="attachment(message.file_url_wsh)"
                :href="attachment(message.file_url_wsh)"
                target="_blank"
                rel="noreferrer"
                class="evidence-photo"
              >
                <img
                  v-if="message.type_wsh === 'image' || isImageUrl(message.file_url_wsh)"
                  :src="attachment(message.file_url_wsh)"
                  alt="消息附件照片"
                  loading="lazy"
                >
                <span v-else>查看附件</span>
              </a>
            </article>
          </div>
          <p v-else class="empty-inline">暂无该订单的会话记录</p>
        </section>

        <section v-if="summary" class="evidence-section">
          <h3>照护记录</h3>
          <div v-if="detail.evidence.care_records_wsh?.length" class="evidence-list">
            <article v-for="record in detail.evidence.care_records_wsh" :key="record.id_wsh" class="evidence-item">
              <div class="item-meta">
                <span>{{ record.type_wsh || '记录' }}</span>
                <time>{{ formatTime(record.record_time_wsh || record.created_at_wsh) }}</time>
              </div>
              <p v-if="record.content_wsh">{{ record.content_wsh }}</p>
              <div v-if="record.images_wsh" class="evidence-photos">
                <a
                  v-for="(url, index) in parseImages(record.images_wsh).filter(attachment)"
                  :key="url"
                  :href="url"
                  target="_blank"
                  rel="noreferrer"
                  class="evidence-photo"
                >
                  <img :src="url" :alt="`照护照片 ${index + 1}`" loading="lazy">
                </a>
              </div>
            </article>
          </div>
          <p v-else class="empty-inline">暂无照护记录</p>
        </section>
      </div>
    </AppDialog>
  </div>
</template>

<script setup>
import { attachment, parseImages, isImageUrl } from '@/utils/media'
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useAppStore } from '@/stores/app'
import {
  getComplaints,
  getComplaintEvidence,
  getComplaintMessages,
  acceptComplaint,
  resolveComplaint,
  rejectComplaint,
} from '@/api/complaint'
import { ComplaintStatus, OrderStatus, enrichWithStatus, getStatusLabel } from '@/constants/statusMaps'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import PageHeader from '@/components/common/PageHeader.vue'

const appStore = useAppStore()
const route = useRoute()
const complaints = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const listError = ref('')
const filters = reactive({ status_wsh: String(route.query.status_wsh || ''), keyword: '' })
const detail = ref(null)
const complaint = computed(() => detail.value?.evidence?.complaint_wsh || detail.value?.row)
const summary = computed(() => detail.value?.evidence?.summary_wsh)
const conversations = computed(() => {
  const groups = []
  if (detail.value.messages?.length) groups.push({ title: '历史留言', messages: detail.value.messages })
  if (summary.value) groups.push({ title: '订单会话', messages: detail.value.evidence.chat_messages_wsh })
  return groups
})
const pendingReview = ref(null)
const reviewResult = ref('')
const submitting = ref(false)
const columns = [
  { label: 'ID', key: 'id_wsh' },
  { label: '投诉人', key: 'owner_name_wsh' },
  { label: '订单', key: 'order_label_wsh' },
  { label: '标题', key: 'title_wsh' },
  { label: '证据摘要', key: 'evidence_label_wsh' },
  { label: '状态', key: 'status_label_wsh' },
  { label: '时间', key: 'created_at_wsh' },
]

function enrichComplaint(complaint) {
  const enriched = enrichWithStatus(complaint, 'status_wsh', ComplaintStatus)
  const evidence = complaint.evidence_summary_wsh
  enriched.order_label_wsh = evidence?.order_no_wsh || (complaint.order_id_wsh ? `#${complaint.order_id_wsh}` : '-')
  enriched.evidence_label_wsh = evidence
    ? `聊天 ${evidence.chat_message_count_wsh || 0} 条 / 照护 ${evidence.care_record_count_wsh || 0} 条`
    : '-'
  return enriched
}

function complaintLabel(row) {
  const targets = { service: '服务', keeper: '寄养员', merchant: '商家', order: '订单' }
  const target = targets[row.target_type_wsh] || row.title_wsh || '历史投诉'
  return [
    `投诉 #${row.id_wsh}`,
    row.order_id_wsh ? `订单 ${row.order_label_wsh}` : '未关联订单',
    row.target_id_wsh ? `${target} #${row.target_id_wsh}` : target,
  ].join(' · ')
}

function participant(id, name) {
  if (!id) return name || '未记录'
  const label = id === complaint.value.owner_id_wsh ? '投诉人' : name || '对方'
  return `${label} #${id}`
}

function resetFilters() {
  filters.status_wsh = ''
  filters.keyword = ''
  applyFilter()
}

async function loadComplaints() {
  loading.value = true
  listError.value = ''
  try {
    const response = await getComplaints({
      status_wsh: filters.status_wsh,
      keyword: filters.keyword.trim(),
      page: page.value,
      size: size.value,
    })
    if (response.code !== 200) throw new Error(response.message)
    const data = response.data
    complaints.value = data.list.map(enrichComplaint)
    total.value = data.total
    if (data.page) page.value = data.page
  } catch {
    listError.value = '投诉列表加载失败'
  } finally {
    loading.value = false
  }
}

function applyFilter() {
  page.value = 1
  loadComplaints()
}

async function openEvidence(row) {
  // 每次打开只更新自己的详情对象，旧请求返回时不会覆盖另一笔投诉。
  const current = reactive({ row, loading: true })
  detail.value = current
  const [evidence, messages] = await Promise.allSettled([
    getComplaintEvidence(row.id_wsh),
    getComplaintMessages(row.id_wsh),
  ])
  if (evidence.value?.code === 200) current.evidence = evidence.value.data
  if (messages.value?.code === 200) current.messages = messages.value.data
  current.loading = false
}

async function accept(row) {
  if (submitting.value) return
  submitting.value = true
  try {
    const response = await acceptComplaint(row.id_wsh)
    if (response.code === 200) {
      appStore.addToast('已受理', 'success')
      await loadComplaints()
    }
  } catch {
    appStore.addToast('受理失败', 'error')
  } finally {
    submitting.value = false
  }
}

function openReview(row, action) {
  pendingReview.value = { id: row.id_wsh, action, title: complaintLabel(row) }
  reviewResult.value = ''
}

function cancelReview() {
  if (!submitting.value) pendingReview.value = null
}

async function submitReview() {
  const result = reviewResult.value.trim()
  if (submitting.value || !pendingReview.value || !result) return
  submitting.value = true
  try {
    const { action, id } = pendingReview.value
    const review = action === 'resolve' ? resolveComplaint : rejectComplaint
    const response = await review(id, result)
    if (response.code === 200) {
      appStore.addToast(action === 'resolve' ? '已处理' : '已驳回', 'success')
      pendingReview.value = null
      await loadComplaints()
    }
  } catch {
    appStore.addToast('操作失败', 'error')
  } finally {
    submitting.value = false
  }
}

function formatTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString()
}

onMounted(loadComplaints)
</script>

<style scoped>
.admin-complaints-page {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 16px;
}
.complaint-filters {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  align-items: center;
}
.complaint-filters .form-control {
  width: auto;
  min-width: 120px;
}
.row-actions {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
}
.evidence-content {
  display: grid;
  gap: var(--space-4);
  overflow-wrap: anywhere;
}
.evidence-summary {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
}
.evidence-section p {
  white-space: pre-wrap;
}
.evidence-section h3 {
  margin-bottom: 10px;
}
.evidence-list {
  display: grid;
  gap: 10px;
}
.evidence-item {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  padding: 12px;
}
.item-meta {
  color: var(--ref-muted);
  font-size: var(--text-sm);
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}
.evidence-item p {
  margin: 0 0 6px;
}
.evidence-photos {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: var(--space-2);
}
.evidence-photo {
  display: inline-block;
  line-height: 0;
}
.evidence-photo img {
  width: 140px;
  height: 140px;
  object-fit: cover;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  cursor: zoom-in;
}
.evidence-photo span {
  line-height: normal;
  color: var(--color-primary);
  font-size: 13px;
}
.empty-inline {
  color: var(--color-muted-foreground);
  font-size: 13px;
}
@media (max-width: 700px) {
  .item-meta {
    flex-direction: column;
  }
}
</style>
