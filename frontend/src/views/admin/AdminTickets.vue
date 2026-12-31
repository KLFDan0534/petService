<template>
  <div class="page-shell">
    <PageHeader title="历史工单" description="仅供查阅。新投诉请在投诉管理中处理。" />
    <div class="ticket-filters">
      <select v-model="filters.status_wsh" aria-label="工单状态" class="form-control" @change="applyFilters">
        <option value="">全部状态</option>
        <option value="pending">待处理</option>
        <option value="processing">处理中</option>
        <option value="resolved">已解决</option>
        <option value="closed">已关闭</option>
      </select>
      <select v-model="filters.category_wsh" aria-label="工单分类" class="form-control" @change="applyFilters">
        <option value="">全部分类</option>
        <option v-for="(category, key) in TicketCategory" :key="key" :value="key">{{ category.label }}</option>
      </select>
      <input
        v-model.trim="filters.keyword"
        class="form-control"
        aria-label="搜索工单"
        placeholder="搜索标题或内容"
        @keyup.enter="applyFilters"
      >
      <button class="btn btn-sm btn-primary" type="button" @click="applyFilters">筛选</button>
      <button class="btn btn-sm" type="button" @click="resetFilters">重置</button>
    </div>

    <DataTable :columns="[
      {label:'ID',key:'id_wsh'},
      {label:'标题',key:'title_wsh'},
      {label:'分类',key:'category_label_wsh'},
      {label:'用户',key:'user_name_wsh'},
      {label:'商家',key:'merchant_name_wsh'},
      {label:'状态',key:'status_label_wsh'},
      {label:'创建时间',key:'created_at_wsh'}
    ]"
      :data="tickets"
      :loading="loading"
      :error="errorMessage"
      @retry="loadTickets"
    >
      <template #default="{ row }">
        <button type="button" class="btn btn-sm btn-info" @click="openDetail(row)">查看详情</button>
      </template>
    </DataTable>

    <AppDialog :visible="!!detail" title="工单详情" @close="detail = null">
      <div v-if="detail" class="ticket-detail">
        <h3>{{ detail.row.title_wsh }}</h3>
        <p>{{ detail.row.content_wsh }}</p>
        <p v-if="detail.row.result_wsh">处理结果　{{ detail.row.result_wsh }}</p>
        <h3>历史留言</h3>
        <div v-if="detail.error" role="alert">
          {{ detail.error }}
          <button class="btn btn-sm" type="button" @click="openDetail(detail.row)">重试</button>
        </div>
        <p v-else-if="!detail.messages" role="status">正在加载留言…</p>
        <p v-else-if="!detail.messages.length">暂无留言</p>
        <article v-for="message in detail.messages" :key="message.id_wsh">
          <strong>{{ message.user_id_wsh === detail.row.user_id_wsh ? '发起人' : '处理方' }}</strong>
          <time>{{ message.created_at_wsh }}</time>
          <p v-if="message.content_wsh">{{ message.content_wsh }}</p>
          <a v-if="attachment(message.file_url_wsh)" :href="attachment(message.file_url_wsh)" target="_blank" rel="noreferrer">查看附件</a>
        </article>
      </div>
    </AppDialog>

    <PaginationBar
      v-model:page="currentPage"
      v-model:page-size="size"
      :total="total"
      :page-sizes="[20, 50, 100]"
      :loading="loading"
      label="工单列表分页"
      @update:page="loadTickets"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { attachment } from '@/utils/media'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { getTickets, getTicketMessages } from '@/api/ticket'
import { TicketStatus, TicketCategory, enrichWithStatus } from '@/constants/statusMaps'

const tickets = ref([])
const currentPage = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const errorMessage = ref('')
const detail = ref(null)
const filters = reactive({ status_wsh: '', category_wsh: '', keyword: '', merchant_id_wsh: null })
const route = useRoute()

function enrichTicket(t) {
  const enriched = enrichWithStatus(t, 'status_wsh', TicketStatus)
  enriched.category_label_wsh = TicketCategory[t.category_wsh]?.label || t.category_wsh || '-'
  return enriched
}

async function loadTickets() {
  loading.value = true
  errorMessage.value = ''
  try {
    const r = await getTickets(currentPage.value, size.value, filters)
    if (r.code !== 200) throw new Error(r.message)
    tickets.value = (r.data.list || []).map(enrichTicket)
    total.value = r.data.total || 0
  } catch (e) {
    errorMessage.value = e?.message || '工单列表加载失败'
  } finally {
    loading.value = false
  }
}

// 换了筛选条件一定回到第一页，否则可能停在一个已经不存在的页码上
function applyFilters() {
  currentPage.value = 1
  loadTickets()
}

function resetFilters() {
  filters.status_wsh = ''
  filters.category_wsh = ''
  filters.keyword = ''
  filters.merchant_id_wsh = null
  applyFilters()
}

onMounted(() => {
  if (route.query.status_wsh) filters.status_wsh = String(route.query.status_wsh)
  if (route.query.merchant_id_wsh) filters.merchant_id_wsh = Number(route.query.merchant_id_wsh)
  loadTickets()
})

async function openDetail(row) {
  const current = reactive({ row, messages: null, error: '' })
  detail.value = current
  try {
    const r = await getTicketMessages(row.id_wsh)
    if (r.code !== 200) throw new Error(r.message)
    current.messages = r.data || []
  } catch (e) {
    current.error = e?.message || '历史留言加载失败'
  }
}
</script>

<style scoped>
.ticket-filters {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  align-items: center;
  margin-bottom: 14px;
}
.ticket-filters .form-control {
  width: auto;
  min-width: 120px;
}
.ticket-detail {
  display: grid;
  gap: var(--space-3);
  overflow-wrap: anywhere;
}
.ticket-detail p {
  white-space: pre-wrap;
}
.ticket-detail time {
  margin-left: var(--space-2);
  color: var(--color-muted-foreground);
}
</style>
