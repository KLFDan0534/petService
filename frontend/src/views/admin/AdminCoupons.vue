<template>
  <div class="page-shell">
    <PageHeader title="优惠券管理" description="每笔订单限用一张满减券。会员赠券仅在开通或续费成功后发放。">
      <button class="btn btn-primary" type="button" :disabled="submitting" @click="showCreate = true">新建优惠券</button>
    </PageHeader>

    <DataTable
      :columns="columns"
      :data="pagedTemplates"
      row-key="id_wsh"
      :loading="loading"
      :error="errorMessage"
      empty-text="暂无优惠券"
      empty-description="新建优惠券后，可在这里发放、启停和查看库存。"
      @retry="loadTemplates"
    >
      <template #default="{ row }">
        <div class="row-actions">
          <button
            v-if="row.scope_type_wsh !== 'membership'"
            class="btn btn-sm btn-outline"
            type="button"
            :disabled="submitting"
            @click="openGrant(row)"
          >
            发放
          </button>
          <button
            class="btn btn-sm"
            :class="row.status_wsh === 1 ? 'btn-danger' : 'btn-success'"
            type="button"
            :disabled="submitting"
            @click="toggleStatus(row)"
          >
            {{ row.status_wsh === 1 ? '停用' : '启用' }}
          </button>
        </div>
      </template>
    </DataTable>
    <PaginationBar
      :page="currentPage"
      :page-size="pageSize"
      :total="total"
      :page-sizes="pageSizes"
      label="优惠券列表分页"
      @update:page="setPage"
      @update:page-size="setPageSize"
    />

    <AppDialog :visible="showCreate" size="lg" title="新建优惠券" @close="closeCreate">
      <div class="form-grid">
        <label class="form-field">
          名称
          <input v-model.trim="createForm.name_wsh" maxlength="100" placeholder="例如：平台新人券">
        </label>
        <label class="form-field">
          使用门槛
          <input v-model.number="createForm.threshold_amount_wsh" min="0.01" step="0.01" type="number">
        </label>
        <label class="form-field">
          减免金额
          <input v-model.number="createForm.discount_amount_wsh" min="0.01" step="0.01" type="number">
        </label>
        <label class="form-field">
          总库存
          <input v-model.number="createForm.total_quantity_wsh" min="0" step="1" type="number" placeholder="0 或空为不限">
        </label>
        <label v-if="createForm.scope_type_wsh !== 'membership'" class="form-field">
          每人限领
          <input v-model.number="createForm.per_user_limit_wsh" min="1" step="1" type="number">
        </label>
        <label class="form-field">
          生效时间
          <input v-model="createForm.valid_from_wsh" type="datetime-local">
        </label>
        <label class="form-field">
          失效时间
          <input v-model="createForm.valid_to_wsh" type="datetime-local">
        </label>
        <label class="form-field">
          适用范围
          <select v-model="createForm.scope_type_wsh">
            <option value="platform">全平台</option>
            <option value="merchant">指定商家</option>
            <option value="membership">会员赠券（全平台使用）</option>
          </select>
        </label>
        <label v-if="createForm.scope_type_wsh === 'merchant'" class="form-field">
          商家ID
          <input v-model.number="createForm.merchant_id_wsh" min="1" step="1" type="number">
        </label>
        <label class="form-field form-field--wide">
          备注
          <textarea v-model.trim="createForm.remark_wsh" maxlength="500" rows="3"></textarea>
        </label>
      </div>
      <template #footer>
        <button class="btn btn-outline" type="button" :disabled="submitting" @click="closeCreate">取消</button>
        <button class="btn btn-primary" type="button" :disabled="submitting" @click="submitCreate">
          {{ submitting ? '保存中…' : '保存' }}
        </button>
      </template>
    </AppDialog>

    <AppDialog
      :visible="!!grantTarget"
      size="lg"
      title="发放优惠券"
      :description="grantTarget?.name_wsh || ''"
      @close="closeGrant"
    >
      <div class="grant-body">
        <div class="toolbar__group" role="group" aria-label="发放方式">
          <button
            type="button"
            :class="['btn', 'btn-sm', grantMode === 'selected' ? 'btn-primary' : 'btn-outline']"
            :aria-pressed="grantMode === 'selected'"
            :disabled="submitting"
            @click="grantMode = 'selected'"
          >
            选择用户
          </button>
          <button
            type="button"
            :class="['btn', 'btn-sm', grantMode === 'all' ? 'btn-primary' : 'btn-outline']"
            :aria-pressed="grantMode === 'all'"
            :disabled="submitting"
            @click="grantMode = 'all'"
          >
            全部正常用户
          </button>
        </div>

        <label class="form-field grant-quantity">
          数量
          <input v-model.number="grantForm.quantity_wsh" min="1" step="1" type="number">
        </label>

        <template v-if="grantMode === 'selected'">
          <div class="grant-search">
            <input
              v-model.trim="userSearch"
              type="search"
              placeholder="搜索用户名、昵称、手机号或真实姓名"
              aria-label="搜索用户"
              @keyup.enter="searchGrantUsers"
            >
            <button class="btn btn-outline" type="button" :disabled="userSearchLoading || submitting" @click="searchGrantUsers">
              {{ userSearchLoading ? '搜索中…' : '搜索' }}
            </button>
          </div>

          <div v-if="selectedUsers.length" class="selected-users">
            <span v-for="user in selectedUsers" :key="user.id_wsh" class="selected-user">
              {{ userLabel(user) }}
              <button type="button" :disabled="submitting" :aria-label="`移除 ${userLabel(user)}`" @click="removeSelectedUser(user.id_wsh)">×</button>
            </span>
          </div>

          <div class="grant-user-list">
            <div v-if="userSearchLoading" class="grant-empty">搜索中…</div>
            <div v-else-if="userOptions.length === 0" class="grant-empty">请输入关键词搜索用户</div>
            <label v-else v-for="user in userOptions" :key="user.id_wsh" class="grant-user-row">
              <input
                type="checkbox"
                :checked="isUserSelected(user.id_wsh)"
                :disabled="submitting"
                @change="toggleSelectedUser(user)"
              >
              <span>
                <strong>{{ userLabel(user) }}</strong>
                <small>ID {{ user.id_wsh }} · {{ user.phone_wsh || '无手机号' }} · {{ user.status_wsh === 1 ? '正常' : '禁用' }}</small>
              </span>
            </label>
          </div>
        </template>

        <p v-else class="grant-all-panel">
          将发给所有正常状态用户，仍受库存和每人限领限制。
        </p>
      </div>

      <template #footer>
        <button class="btn btn-outline" type="button" :disabled="submitting" @click="closeGrant">取消</button>
        <button
          v-if="grantMode === 'selected'"
          class="btn btn-primary"
          type="button"
          :disabled="submitting || selectedUsers.length === 0"
          @click="submitGrantSelected"
        >
          {{ submitting ? '发放中…' : `发给已选用户(${selectedUsers.length})` }}
        </button>
        <button
          v-else
          class="btn btn-primary"
          type="button"
          :disabled="submitting"
          @click="confirmGrantAll"
        >
          发给全部正常用户
        </button>
      </template>
    </AppDialog>

    <AppDialog
      :visible="grantAllConfirming"
      size="sm"
      title="确认发给全部正常用户"
      @close="closeGrantAllConfirm"
    >
      <p class="confirm-text">
        将把「{{ grantTarget?.name_wsh }}」按每人 {{ Number(grantForm.quantity_wsh || 1) }} 张发放给所有正常状态用户。
      </p>
      <template #footer>
        <button class="btn btn-outline" type="button" :disabled="submitting" @click="closeGrantAllConfirm">取消</button>
        <button class="btn btn-primary" type="button" :disabled="submitting" @click="submitGrantAll">
          {{ submitting ? '发放中…' : '确认发放' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { useAppStore } from '@/stores/app'
import {
  createCouponTemplate,
  getCouponTemplates,
  grantCouponToAll,
  grantCouponToUser,
  updateCouponTemplateStatus,
} from '@/api/coupon'
import { getUsers } from '@/api/admin'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

const appStore = useAppStore()
// 页面开关：列表加载、提交中、新建弹窗、发放弹窗指向哪张券
const loading = ref(false)
const errorMessage = ref('')
const submitting = ref(false)
const showCreate = ref(false)
const templates = ref([])
const { currentPage, pageSize, pageSizes, total, paged: pagedTemplates, setPage, setPageSize } = usePagination(templates)
const grantTarget = ref(null)
const grantMode = ref('selected')
const grantAllConfirming = ref(false)
const userSearch = ref('')
const userSearchLoading = ref(false)
const userOptions = ref([])
const selectedUsers = ref([])
const createForm = reactive(defaultCreateForm())
const grantForm = reactive(defaultGrantForm())

const columns = [
  { label: '编号', key: 'id_wsh' },
  { label: '名称', key: 'name_wsh' },
  { label: '类型', key: 'scope_label_wsh' },
  { label: '门槛', key: 'threshold_label_wsh' },
  { label: '优惠', key: 'discount_label_wsh' },
  { label: '库存', key: 'stock_label_wsh' },
  { label: '有效期', key: 'valid_label_wsh' },
  { label: '状态', key: 'status_badge_wsh' },
]

onMounted(loadTemplates)

function statusBadge(status) {
  return {
    label: status === 1 ? '启用' : '停用',
    badge: status === 1 ? 'badge-success' : 'badge-disabled',
  }
}

function scopeText(scope) {
  if (scope === 'membership') return '会员赠券'
  if (scope === 'merchant') return '商家满减券'
  return '平台满减券'
}

// 把展示用的文案提前算好挂在券上，表格直接渲染
function enrichTemplate(item) {
  return {
    ...item,
    scope_label_wsh: scopeText(item.scope_type_wsh),
    threshold_label_wsh: `¥${money(item.threshold_amount_wsh)}`,
    discount_label_wsh: discountText(item),
    stock_label_wsh: stockText(item),
    valid_label_wsh: `${dateText(item.valid_from_wsh)} 至 ${dateText(item.valid_to_wsh)}`,
    status_badge_wsh: statusBadge(item.status_wsh),
  }
}

// 拉券列表，进页面和每次增改之后都靠它刷新
async function loadTemplates() {
  if (loading.value) return
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await getCouponTemplates()
    if (res.code !== 200) throw new Error(res.message || '优惠券列表加载失败')
    templates.value = (Array.isArray(res.data) ? res.data : []).map(enrichTemplate)
  } catch (caught) {
    errorMessage.value = caught?.message || '优惠券列表加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

function closeCreate() {
  if (submitting.value) return
  showCreate.value = false
}

// 新建这条线：先校验，通过再拼参数提交，成功就清空表单、关弹窗、重拉列表
async function submitCreate() {
  if (submitting.value) return
  const error = validateCreateForm()
  if (error) return appStore.addToast(error, 'warning')
  submitting.value = true
  try {
    const res = await createCouponTemplate(buildCreatePayload())
    if (res.code !== 200) throw new Error(res.message || '优惠券保存失败')
    appStore.addToast('优惠券已创建', 'success')
    Object.assign(createForm, defaultCreateForm())
    showCreate.value = false
    await loadTemplates()
  } catch (caught) {
    appStore.addToast(caught?.message || '优惠券保存失败', 'error')
  } finally {
    submitting.value = false
  }
}

// 启停只改状态一个值，成功后直接改本地这一行，不用整表重拉
async function toggleStatus(item) {
  if (submitting.value) return
  submitting.value = true
  try {
    const nextStatus = item.status_wsh === 1 ? 0 : 1
    const res = await updateCouponTemplateStatus(item.id_wsh, nextStatus)
    if (res.code !== 200) throw new Error(res.message || '状态更新失败')
    item.status_wsh = nextStatus
    item.status_badge_wsh = statusBadge(nextStatus)
    appStore.addToast('状态已更新', 'success')
  } catch (caught) {
    appStore.addToast(caught?.message || '状态更新失败', 'error')
  } finally {
    submitting.value = false
  }
}

function openGrant(item) {
  grantTarget.value = item
  grantMode.value = 'selected'
  grantAllConfirming.value = false
  userSearch.value = ''
  userOptions.value = []
  selectedUsers.value = []
  Object.assign(grantForm, defaultGrantForm())
}

// 清空发放相关的全部临时状态
function resetGrant() {
  grantTarget.value = null
  grantAllConfirming.value = false
  selectedUsers.value = []
  userOptions.value = []
  userSearch.value = ''
}

function closeGrant() {
  if (submitting.value) return
  resetGrant()
}

function closeGrantAllConfirm() {
  if (submitting.value) return
  grantAllConfirming.value = false
}

// 搜用户：关键词为空就不发请求；接口可能返回 {list:[]} 也可能直接返回数组
async function searchGrantUsers() {
  if (!userSearch.value) {
    userOptions.value = []
    return appStore.addToast('请输入用户名、昵称或手机号', 'warning')
  }
  if (userSearchLoading.value) return
  userSearchLoading.value = true
  try {
    const res = await getUsers({ page: 1, size: 20, q: userSearch.value })
    if (res.code !== 200) throw new Error(res.message || '用户搜索失败')
    const data = Array.isArray(res.data?.list || res.data) ? (res.data.list || res.data) : []
    userOptions.value = data
  } catch (caught) {
    appStore.addToast(caught?.message || '用户搜索失败', 'error')
  } finally {
    userSearchLoading.value = false
  }
}

// 勾一下就是加人，再勾一下就是删人，勾选状态靠 id 比对算出来
function toggleSelectedUser(user) {
  if (isUserSelected(user.id_wsh)) {
    removeSelectedUser(user.id_wsh)
    return
  }
  selectedUsers.value = [...selectedUsers.value, user]
}

function removeSelectedUser(userId) {
  selectedUsers.value = selectedUsers.value.filter(user => Number(user.id_wsh) !== Number(userId))
}

function isUserSelected(userId) {
  return selectedUsers.value.some(user => Number(user.id_wsh) === Number(userId))
}

// 昵称、用户名都没有就退回显示 id，保证列表里总有字可看
function userLabel(user) {
  return user.nickname_wsh || user.username_wsh || `用户 ${user.id_wsh}`
}

// 发给选中的人：一个用户一次请求，中途有一个失败就抛错整体停下，
// 最后把发出去的张数加起来当作总数返回
async function submitGrantSelected() {
  if (!grantTarget.value) return
  if (selectedUsers.value.length === 0) return appStore.addToast('请选择用户', 'warning')
  await submitGrant(async () => {
    let issued = 0
    for (const user of selectedUsers.value) {
      const res = await grantCouponToUser(grantTarget.value.id_wsh, {
        user_id_wsh: Number(user.id_wsh),
        quantity_wsh: Number(grantForm.quantity_wsh || 1),
      })
      if (res.code !== 200) {
        throw new Error(res.message || '优惠券发放失败')
      }
      issued += Number(res.data || 0)
    }
    return { code: 200, data: issued }
  })
}

// 发全体用户影响面太大，先弹二次确认，确认了才真发
function confirmGrantAll() {
  if (!grantTarget.value || submitting.value) return
  if (Number(grantForm.quantity_wsh || 0) <= 0) return appStore.addToast('数量必须大于0', 'warning')
  grantAllConfirming.value = true
}

// 发给全部正常用户：只传数量，具体发给谁由后端自己筛
async function submitGrantAll() {
  if (!grantTarget.value) return
  await submitGrant(() => grantCouponToAll(grantTarget.value.id_wsh, {
    quantity_wsh: Number(grantForm.quantity_wsh || 1),
  }))
}

async function submitGrant(action) {
  if (submitting.value) return
  if (Number(grantForm.quantity_wsh || 0) <= 0) return appStore.addToast('数量必须大于0', 'warning')
  submitting.value = true
  try {
    const res = await action()
    if (res.code !== 200) throw new Error(res.message || '优惠券发放失败')
    appStore.addToast(`已发放 ${res.data || 0} 张`, 'success')
    resetGrant()
    await loadTemplates()
  } catch (caught) {
    appStore.addToast(caught?.message || '优惠券发放失败', 'error')
  } finally {
    submitting.value = false
  }
}

function validateCreateForm() {
  if (!createForm.name_wsh) return '请填写优惠券名称'
  if (!createForm.valid_from_wsh || !createForm.valid_to_wsh) return '请选择有效期'
  if (new Date(createForm.valid_to_wsh) <= new Date(createForm.valid_from_wsh)) return '失效时间必须晚于生效时间'
  if (Number(createForm.discount_amount_wsh || 0) <= 0) return '减免金额必须大于0'
  if (Number(createForm.threshold_amount_wsh) < Number(createForm.discount_amount_wsh)) return '使用门槛不能低于减免金额'
  if (createForm.scope_type_wsh === 'merchant' && !createForm.merchant_id_wsh) return '指定商家券需要填写商家ID'
  return ''
}

function buildCreatePayload() {
  return {
    name_wsh: createForm.name_wsh,
    type_wsh: createForm.type_wsh,
    threshold_amount_wsh: moneyNumber(createForm.threshold_amount_wsh),
    discount_amount_wsh: moneyNumber(createForm.discount_amount_wsh),
    total_quantity_wsh: createForm.total_quantity_wsh === '' ? null : Number(createForm.total_quantity_wsh),
    per_user_limit_wsh: Number(createForm.per_user_limit_wsh || 1),
    valid_from_wsh: toApiDateTime(createForm.valid_from_wsh),
    valid_to_wsh: toApiDateTime(createForm.valid_to_wsh),
    status_wsh: 1,
    scope_type_wsh: createForm.scope_type_wsh,
    merchant_id_wsh: createForm.scope_type_wsh === 'merchant' ? Number(createForm.merchant_id_wsh) : null,
    remark_wsh: createForm.remark_wsh || null,
  }
}

// 默认有效期直接给 30 天，省得每次开弹窗都要手动挑时间
function defaultCreateForm() {
  const now = new Date()
  const end = new Date(now)
  end.setDate(end.getDate() + 30)
  return {
    name_wsh: '',
    type_wsh: 'amount',
    threshold_amount_wsh: 100,
    discount_amount_wsh: 10,
    total_quantity_wsh: '',
    per_user_limit_wsh: 1,
    valid_from_wsh: toInputDateTime(now),
    valid_to_wsh: toInputDateTime(end),
    scope_type_wsh: 'platform',
    merchant_id_wsh: '',
    remark_wsh: '',
  }
}

function defaultGrantForm() {
  return {
    quantity_wsh: 1,
  }
}

function discountText(item) {
  return `减¥${money(item.discount_amount_wsh)}`
}

// 总库存是 0 或者没填就表示不限量，只显示已经发了多少
function stockText(item) {
  const total = Number(item.total_quantity_wsh || 0)
  if (!total) return `已发 ${item.issued_quantity_wsh || 0} / 不限`
  return `已发 ${item.issued_quantity_wsh || 0} / ${total}`
}

// 后端给的时间带 T 带秒，这里换成空格再截到分钟
function dateText(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

function money(value) {
  return Number(value || 0).toFixed(2)
}

// 金额先保留两位小数再转回数字，避免浮点尾巴传给后端
function moneyNumber(value) {
  return Number(Number(value || 0).toFixed(2))
}

// 输入框给的是 2026-01-01T10:00，后端要带秒，补一个 :00
function toApiDateTime(value) {
  return value ? `${value}:00` : null
}

// 反过来把日期对象转成输入框认识的格式，用来填默认有效期
function toInputDateTime(date) {
  const pad = value => String(value).padStart(2, '0')
  return [
    date.getFullYear(),
    pad(date.getMonth() + 1),
    pad(date.getDate()),
  ].join('-') + `T${pad(date.getHours())}:${pad(date.getMinutes())}`
}
</script>

<style scoped>
.row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}

.form-field {
  display: grid;
  align-content: start;
  gap: var(--space-2);
  min-width: 0;
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  font-weight: 600;
}

.form-field--wide {
  grid-column: 1 / -1;
}

.grant-body {
  display: grid;
  gap: var(--space-4);
}

.grant-quantity {
  max-width: 180px;
}

.grant-search {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: var(--space-2);
}

.selected-users {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.selected-user {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-2);
  color: var(--ref-brand-deep);
  background: color-mix(in srgb, var(--ref-brand) 12%, var(--ref-surface));
  border-radius: var(--radius-full);
  font-size: var(--text-xs);
  font-weight: 600;
}

.selected-user button {
  display: inline-grid;
  width: 24px;
  height: 24px;
  place-items: center;
  color: inherit;
  background: transparent;
  border-radius: var(--radius-full);
  font-size: var(--text-sm);
  line-height: 1;
}

.grant-user-list {
  max-height: 260px;
  overflow-y: auto;
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
}

.grant-user-row {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  border-bottom: 1px solid var(--ref-line);
  color: var(--ref-ink);
  font-size: var(--text-sm);
}

.grant-user-row:last-child {
  border-bottom: 0;
}

.grant-user-row input {
  width: auto;
}

.grant-user-row small {
  display: block;
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.grant-empty,
.grant-all-panel {
  padding: var(--space-4);
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.confirm-text {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

@media (max-width: 640px) {
  .form-grid {
    grid-template-columns: 1fr;
  }

  .grant-search {
    grid-template-columns: 1fr;
  }

  .grant-quantity {
    max-width: none;
  }
}
</style>
