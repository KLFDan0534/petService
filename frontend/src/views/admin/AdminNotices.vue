<template>
  <div class="page-shell">
    <PageHeader title="公告管理" description="发布平台公告，可按渠道推送给用户。">
      <button class="btn btn-primary" type="button" @click="showForm = true">+ 发布公告</button>
    </PageHeader>
    <div v-for="n in pagedNotices" :key="n.id_wsh" class="card" style="margin-bottom:12px">
      <div style="display:flex;justify-content:space-between;align-items:center">
        <strong>{{ n.title_wsh }}</strong>
        <span>
          <button class="btn btn-sm btn-secondary" @click="editNotice(n)">编辑</button>
          <button class="btn btn-sm btn-danger" style="margin-left:4px" @click="deleteNotice(n.id_wsh)">删除</button>
          <span style="font-size:12px;color:var(--color-muted-foreground);margin-left:8px">{{ deliveryLabel(n.delivery_type_wsh) }} · {{ new Date(n.created_at_wsh).toLocaleDateString() }}</span>
        </span>
      </div>
      <p style="margin-top:8px;font-size:14px;color:var(--color-muted-foreground)">{{ n.content_wsh }}</p>
    </div>
    <PaginationBar
      :page="currentPage"
      :page-size="pageSize"
      :total="total"
      :page-sizes="pageSizes"
      label="公告列表分页"
      @update:page="setPage"
      @update:page-size="setPageSize"
    />

    <AppDialog :visible="showForm" :title="editingId ? '编辑公告' : '发布公告'" @close="showForm = false">
        <form id="noticeForm" @submit.prevent="editingId ? updateNotice() : createNotice()">
          <div class="form-group"><label>标题</label><input v-model="form.title_wsh" required></div>
          <div class="form-group"><label>内容</label><textarea v-model="form.content_wsh" rows="4" required></textarea></div>
          <div class="form-group">
            <label>发送方式</label>
            <div style="display:flex;flex-wrap:wrap;gap:12px;margin-top:8px">
              <label
                v-for="option in deliveryOptions"
                :key="option.value"
                style="display:inline-flex;align-items:center;gap:6px;font-size:14px"
              >
                <input v-model="form.delivery_types_wsh" type="checkbox" :value="option.value">
                <span>{{ option.label }}</span>
              </label>
            </div>
            <div style="margin-top:6px;color:var(--color-muted-foreground);font-size:12px">至少选择一项，可同时勾选。</div>
          </div>
        </form>
        <template #footer>
          <button type="button" class="btn btn-secondary btn-sm" @click="cancelForm">取消</button>
          <button type="submit" form="noticeForm" class="btn btn-primary btn-sm" :disabled="!form.delivery_types_wsh.length">{{ editingId ? '保存' : '发布' }}</button>
        </template>
      </AppDialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useAppStore } from '@/stores/app'
import { getNotices, createNotice as apiCreateNotice, updateNotice as apiUpdateNotice, deleteNotice as apiDeleteNotice } from '@/api/notice'
import AppDialog from '@/components/common/AppDialog.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

const appStore = useAppStore()
// 可选的发送方式，存库时是这些 value 用逗号拼起来的一串
const deliveryOptions = [
  { value: 'notification', label: '消息通知' },
  { value: 'popup', label: '弹窗' },
]
const notices = ref([])
const { currentPage, pageSize, pageSizes, total, paged: pagedNotices, setPage, setPageSize } = usePagination(notices)
const showForm = ref(false)
const editingId = ref(null)
const form = reactive({ title_wsh: '', content_wsh: '', type_wsh: 'notice', delivery_types_wsh: [] })

// 把存下来的那串还原成中文，认不出来的值原样带出来，别吞掉
function deliveryLabel(type) {
  const parsed = parseDeliveryTypes(type)
  const selected = new Set(parsed)
  const labels = deliveryOptions
    .filter(option => selected.has(option.value))
    .map(option => option.label)
  const extra = parsed.filter(value => !deliveryOptions.some(option => option.value === value))
  return [...labels, ...extra].join('、') || '公告'
}

// 库里存的是逗号串，读出来得拆成数组，多选框才勾得上
function parseDeliveryTypes(type) {
  return String(type || '')
    .split(',')
    .map(item => item.trim().toLowerCase())
    .filter(Boolean)
}

// 勾选的值去掉重复再拼回逗号串，这就是最终写库的样子
function buildDeliveryTypeValue() {
  return [...new Set(form.delivery_types_wsh.map(item => item.trim().toLowerCase()).filter(Boolean))].join(',')
}

// 一项都没勾就抛错，交给外面 catch 弹提示
function getDeliveryPayload() {
  const delivery_type_wsh = buildDeliveryTypeValue()
  if (!delivery_type_wsh) {
    throw new Error('请至少选择一种发送方式')
  }
  return delivery_type_wsh
}

// 带时间戳是为了让浏览器每次真去问后端，不然可能拿到缓存里的旧公告
async function loadNotices() {
  try {
    const r = await getNotices({ type: 'notice', _t: Date.now() })
    if (r.code === 200) notices.value = (r.data || []).filter(n => n.type_wsh === 'notice')
  }
  catch (e) {}
}

onMounted(loadNotices)

function resetForm() {
  editingId.value = null
  Object.assign(form, { title_wsh: '', content_wsh: '', type_wsh: 'notice', delivery_types_wsh: [] })
}

function cancelForm() {
  showForm.value = false
  resetForm()
}

// 新建成功后直接塞到列表最前面，省一次请求
async function createNotice() {
  try {
    const payload = { title_wsh: form.title_wsh, content_wsh: form.content_wsh, type_wsh: 'notice', delivery_type_wsh: getDeliveryPayload() }
    const r = await apiCreateNotice(payload)
    if (r.code === 200) {
      appStore.addToast('发布成功', 'success')
      showForm.value = false
      resetForm()
      notices.value.unshift(r.data)
    }
  }
  catch (e) { appStore.addToast(e?.message || '发布失败', 'error') }
}

// 编辑回填：把库里那串逗号值拆开，多选框才会勾上原来选的项
function editNotice(n) {
  editingId.value = n.id_wsh
  form.title_wsh = n.title_wsh
  form.content_wsh = n.content_wsh
  form.delivery_types_wsh = parseDeliveryTypes(n.delivery_type_wsh)
  showForm.value = true
}

async function updateNotice() {
  try {
    const payload = { title_wsh: form.title_wsh, content_wsh: form.content_wsh, type_wsh: 'notice', delivery_type_wsh: getDeliveryPayload() }
    const r = await apiUpdateNotice(editingId.value, payload)
    if (r.code === 200) {
      appStore.addToast('保存成功', 'success')
      showForm.value = false
      resetForm()
      await loadNotices()
    }
  }
  catch (e) { appStore.addToast(e?.message || '保存失败', 'error') }
}

async function deleteNotice(id) {
  if (!confirm('确定删除该公告？')) return
  try {
    await apiDeleteNotice(id)
    appStore.addToast('删除成功', 'success')
    await loadNotices()
  }
  catch (e) { appStore.addToast('删除失败', 'error') }
}
</script>
