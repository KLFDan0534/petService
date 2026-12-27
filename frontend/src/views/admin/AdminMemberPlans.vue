<template>
  <div class="page-shell">
    <PageHeader title="会员套餐" description="维护会员等级、价格、有效期与开通或续费时赠送的优惠券。">
      <button class="btn btn-primary" type="button" :disabled="submitting" @click="openCreate">
        <AppIcon aria-hidden="true"><Plus /></AppIcon>
        <span>新建套餐</span>
      </button>
    </PageHeader>

    <div class="toolbar">
      <div class="toolbar__group">
        <select v-model="statusFilter" class="plan-filter" aria-label="按状态筛选" :disabled="loading" @change="loadPlans">
          <option value="">全部状态</option>
          <option value="1">启用</option>
          <option value="0">停用</option>
        </select>
        <button class="btn btn-outline" type="button" :disabled="loading" @click="loadPlans">
          <AppIcon aria-hidden="true"><Refresh /></AppIcon>
          <span>{{ loading ? '刷新中…' : '刷新' }}</span>
        </button>
      </div>
    </div>

    <DataTable
      :columns="columns"
      :data="plans"
      row-key="id_wsh"
      :loading="loading"
      :error="errorMessage"
      empty-text="暂无会员套餐"
      empty-description="新建会员套餐后，用户即可在会员中心购买。"
      @retry="loadPlans"
    >
      <template #default="{ row }">
        <div class="row-actions">
          <button class="btn btn-sm btn-outline" type="button" :disabled="submitting" @click="openEdit(row)">
            编辑
          </button>
          <button
            :class="['btn', 'btn-sm', row.status_wsh === 1 ? 'btn-danger' : 'btn-success']"
            type="button"
            :disabled="submitting"
            @click="toggleStatus(row)"
          >
            {{ row.status_wsh === 1 ? '停用' : '启用' }}
          </button>
          <button class="btn btn-sm btn-danger" type="button" :disabled="submitting" @click="askDelete(row)">
            删除
          </button>
        </div>
      </template>
    </DataTable>

    <AppDialog
      :visible="showForm"
      size="lg"
      :title="editingPlan ? '编辑会员套餐' : '新建会员套餐'"
      @close="closeForm"
    >
      <form id="member-plan-form" class="form-grid" @submit.prevent="submitForm">
        <label class="form-field">
          套餐编码
          <input v-model.trim="form.code_wsh" required maxlength="50" placeholder="GOLD_MONTH" @input="normalizeCodeInput">
        </label>
        <label class="form-field">
          套餐名称
          <input v-model.trim="form.name_wsh" required maxlength="100" placeholder="月度黄金会员">
        </label>
        <label class="form-field">
          会员等级
          <input v-model.number="form.level_wsh" required min="1" step="1" type="number">
          <small class="field-help">管理员手动设置，数字越大等级越高。</small>
        </label>
        <label class="form-field">
          价格
          <input v-model.number="form.price_wsh" required min="0" step="0.01" type="number">
        </label>
        <label class="form-field">
          有效天数
          <input v-model.number="form.duration_days_wsh" required min="1" step="1" type="number">
        </label>
        <label class="form-field">
          每次赠送张数
          <select v-model.number="form.coupon_count_wsh">
            <option :value="1">1 张</option>
            <option :value="2">2 张</option>
          </select>
        </label>
        <label class="form-field">
          排序
          <input v-model.number="form.sort_order_wsh" min="0" step="1" type="number">
        </label>
        <label class="form-field">
          状态
          <select v-model.number="form.status_wsh">
            <option :value="1">启用</option>
            <option :value="0">停用</option>
          </select>
        </label>
        <label class="form-field form-field--wide">
          会员满减券
          <select v-model.number="form.coupon_template_id_wsh" required :disabled="couponLoading">
            <option disabled value="">请选择会员赠券</option>
            <option v-for="coupon in couponTemplates" :key="coupon.id_wsh" :value="coupon.id_wsh">
              {{ coupon.name_wsh }} · 满 ¥{{ money(coupon.threshold_amount_wsh) }} 减 ¥{{ money(coupon.discount_amount_wsh) }}
            </option>
          </select>
          <small class="field-help">在优惠券管理中新建会员赠券。支付成功后一次发放，最长有效 30 天，且不超过模板有效期。</small>
          <small v-if="!couponLoading && couponTemplates.length === 0" class="field-help">
            暂无可用会员赠券，请先在优惠券管理中创建并启用会员赠券。
          </small>
        </label>
        <label class="form-field form-field--wide">
          备注
          <textarea v-model.trim="form.remark_wsh" maxlength="500" rows="3"></textarea>
        </label>
      </form>
      <template #footer>
        <button class="btn btn-outline" type="button" :disabled="submitting" @click="closeForm">取消</button>
        <button class="btn btn-primary" type="submit" form="member-plan-form" :disabled="submitting">
          {{ submitting ? '保存中…' : '保存' }}
        </button>
      </template>
    </AppDialog>

    <AppDialog :visible="!!pendingDelete" size="sm" title="删除会员套餐" @close="closeDelete">
      <p class="confirm-text">
        确定删除会员套餐「{{ pendingDelete?.name_wsh }}」吗？已有会员或订单引用时后端会拒绝删除。
      </p>
      <template #footer>
        <button class="btn btn-outline" type="button" :disabled="submitting" @click="closeDelete">取消</button>
        <button class="btn btn-danger" type="button" :disabled="submitting" @click="confirmDelete">
          {{ submitting ? '删除中…' : '确认删除' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Plus, Refresh } from '@element-plus/icons-vue'
import AppIcon from '@/components/common/AppIcon.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { useAppStore } from '@/stores/app'
import { getCouponTemplates } from '@/api/coupon'
import {
  createMemberPlan,
  deleteMemberPlan,
  getAdminMemberPlans,
  updateMemberPlan,
  updateMemberPlanStatus,
} from '@/api/membership'

const appStore = useAppStore()
const route = useRoute()
// 页面开关：列表加载、提交中、表单弹窗、待删除套餐
const loading = ref(false)
const errorMessage = ref('')
const submitting = ref(false)
const showForm = ref(false)
const editingPlan = ref(null)
const pendingDelete = ref(null)
const statusFilter = ref('')
// 套餐列表和券库里可选的会员赠券
const plans = ref([])
const couponTemplates = ref([])
const couponLoading = ref(false)
const form = reactive(defaultForm())

const columns = [
  { label: '编码', key: 'code_wsh' },
  { label: '名称', key: 'name_wsh' },
  { label: '会员等级', key: 'level_label_wsh' },
  { label: '价格', key: 'price_label_wsh' },
  { label: '有效期', key: 'duration_label_wsh' },
  { label: '每次开通或续费赠券', key: 'coupon_label_wsh' },
  { label: '状态', key: 'status_badge_wsh' },
  { label: '更新时间', key: 'updated_label_wsh' },
]

function planStatusBadge(status) {
  return {
    label: status === 1 ? '启用' : '停用',
    badge: status === 1 ? 'badge-success' : 'badge-disabled',
  }
}

// 把展示用的文案提前算好挂在套餐上，表格直接渲染
function enrichPlan(plan) {
  return {
    ...plan,
    level_label_wsh: levelText(plan.level_wsh),
    price_label_wsh: `¥${money(plan.price_wsh)}`,
    duration_label_wsh: `${plan.duration_days_wsh} 天`,
    coupon_label_wsh: plan.coupon_amount_wsh != null
      ? `满 ¥${money(plan.coupon_threshold_wsh)} 减 ¥${money(plan.coupon_amount_wsh)} × ${plan.coupon_count_wsh}`
      : '赠券不可用，请重新配置',
    status_badge_wsh: planStatusBadge(plan.status_wsh),
    updated_label_wsh: dateText(plan.updated_at_wsh || plan.created_at_wsh),
  }
}

onMounted(() => {
  loadPlans()
  loadCouponTemplates()
})

// 按筛选框里的状态拉列表，选“全部状态”时不带这个参数
async function loadPlans() {
  if (loading.value) return
  loading.value = true
  errorMessage.value = ''
  try {
    const params = statusFilter.value === '' ? {} : { status_wsh: Number(statusFilter.value) }
    const res = await getAdminMemberPlans(params)
    if (res.code !== 200) throw new Error(res.message || '会员套餐加载失败')
    plans.value = (Array.isArray(res.data) ? res.data : []).map(enrichPlan)
  } catch (caught) {
    errorMessage.value = caught?.message || '会员套餐加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

// 券库单独拉一份放内存里，套餐表单选券时直接用
async function loadCouponTemplates() {
  if (couponLoading.value) return
  couponLoading.value = true
  try {
    const res = await getCouponTemplates()
    if (res.code !== 200) throw new Error(res.message || '优惠券加载失败')
    couponTemplates.value = (Array.isArray(res.data) ? res.data : [])
      .filter(coupon => coupon.scope_type_wsh === 'membership' && coupon.status_wsh === 1)
  } catch (caught) {
    appStore.addToast(caught?.message || '优惠券加载失败', 'error')
  } finally {
    couponLoading.value = false
  }
}

function openCreate() {
  if (submitting.value) return
  editingPlan.value = null
  Object.assign(form, defaultForm())
  showForm.value = true
}

function openEdit(plan) {
  if (submitting.value) return
  editingPlan.value = plan
  Object.assign(form, {
    code_wsh: plan.code_wsh || '',
    name_wsh: plan.name_wsh || '',
    level_wsh: plan.level_wsh || 1,
    price_wsh: Number(plan.price_wsh || 0),
    duration_days_wsh: plan.duration_days_wsh || 30,
    coupon_template_id_wsh: plan.coupon_template_id_wsh,
    coupon_count_wsh: plan.coupon_count_wsh,
    status_wsh: plan.status_wsh ?? 1,
    sort_order_wsh: plan.sort_order_wsh || 0,
    remark_wsh: plan.remark_wsh || '',
  })
  showForm.value = true
}

// 关弹窗顺手把“正在编辑”清掉，提交中不允许关闭
function closeForm() {
  if (submitting.value) return
  showForm.value = false
  editingPlan.value = null
}

// 保存：先校验，通过后看 editingPlan 决定新增还是修改，成功后关弹窗、重拉列表
async function submitForm() {
  if (submitting.value) return
  const error = validateForm()
  if (error) {
    appStore.addToast(error, 'warning')
    return
  }
  submitting.value = true
  try {
    const payload = buildPayload()
    const res = editingPlan.value
      ? await updateMemberPlan(editingPlan.value.id_wsh, payload)
      : await createMemberPlan(payload)
    if (res.code !== 200) throw new Error(res.message || '会员套餐保存失败')
    appStore.addToast(editingPlan.value ? '会员套餐已更新' : '会员套餐已创建', 'success')
    showForm.value = false
    editingPlan.value = null
    await loadPlans()
  } catch (caught) {
    appStore.addToast(caught?.message || '会员套餐保存失败', 'error')
  } finally {
    submitting.value = false
  }
}

// 启停只动状态这一个值，成功后直接更新本地这一行
async function toggleStatus(plan) {
  if (submitting.value) return
  submitting.value = true
  try {
    const nextStatus = plan.status_wsh === 1 ? 0 : 1
    const res = await updateMemberPlanStatus(plan.id_wsh, nextStatus)
    if (res.code !== 200) throw new Error(res.message || '状态更新失败')
    plan.status_wsh = nextStatus
    plan.status_badge_wsh = planStatusBadge(nextStatus)
    appStore.addToast(nextStatus === 1 ? '会员套餐已启用' : '会员套餐已停用', 'success')
  } catch (caught) {
    appStore.addToast(caught?.message || '状态更新失败', 'error')
  } finally {
    submitting.value = false
  }
}

function askDelete(plan) {
  if (submitting.value) return
  pendingDelete.value = plan
}

function closeDelete() {
  if (submitting.value) return
  pendingDelete.value = null
}

// 删之前用统一确认弹窗；后端会因为有关联会员或订单拒绝删除，错误提示原样透出
async function confirmDelete() {
  if (!pendingDelete.value || submitting.value) return
  submitting.value = true
  try {
    const res = await deleteMemberPlan(pendingDelete.value.id_wsh)
    if (res.code !== 200) throw new Error(res.message || '删除失败')
    appStore.addToast('会员套餐已删除', 'success')
    pendingDelete.value = null
    await loadPlans()
  } catch (caught) {
    appStore.addToast(caught?.message || '删除失败', 'error')
  } finally {
    submitting.value = false
  }
}

function validateForm() {
  if (!/^[A-Z0-9_]{2,50}$/.test(form.code_wsh || '')) return '套餐编码只能使用大写字母、数字和下划线'
  if (!form.name_wsh) return '请填写套餐名称'
  if (Number(form.level_wsh || 0) <= 0) return '等级必须大于0'
  if (Number(form.price_wsh) < 0) return '价格不能为负数'
  if (Number(form.duration_days_wsh || 0) <= 0) return '有效天数必须大于0'
  if (!form.coupon_template_id_wsh) return '请选择会员满减券'
  if (![1, 2].includes(form.coupon_count_wsh)) return '赠券数量只能为 1 或 2 张'
  return ''
}

// 拼后端要的对象：数字统一转成 Number，备注空着就传 null
function buildPayload() {
  return {
    code_wsh: form.code_wsh,
    name_wsh: form.name_wsh,
    level_wsh: Number(form.level_wsh),
    price_wsh: moneyNumber(form.price_wsh),
    duration_days_wsh: Number(form.duration_days_wsh),
    coupon_template_id_wsh: form.coupon_template_id_wsh,
    coupon_count_wsh: form.coupon_count_wsh,
    status_wsh: Number(form.status_wsh),
    sort_order_wsh: Number(form.sort_order_wsh || 0),
    remark_wsh: blankToNull(form.remark_wsh),
  }
}

function defaultForm() {
  return {
    code_wsh: '',
    name_wsh: '',
    level_wsh: 1,
    price_wsh: 0,
    duration_days_wsh: 30,
    coupon_template_id_wsh: '',
    coupon_count_wsh: 1,
    status_wsh: 1,
    sort_order_wsh: 0,
    remark_wsh: '',
  }
}

// 边输边转大写、顺手把非法字符抹掉，省得提交完才被告知格式不对
function normalizeCodeInput() {
  form.code_wsh = String(form.code_wsh || '').toUpperCase().replace(/[^A-Z0-9_]/g, '')
}

// 空白字符串统一转成 null，别让库里存一堆空串
function blankToNull(value) {
  return value && String(value).trim() ? String(value).trim() : null
}

function levelText(value) {
  const level = Number(value || 1)
  return `Lv${level}`
}

// 金额先保留两位小数再转回数字，避免 0.1+0.2 那种尾巴传给后端
function moneyNumber(value) {
  return Number(Number(value || 0).toFixed(2))
}

function money(value) {
  return Number(value || 0).toFixed(2)
}

// 后端给的是 2026-01-01T10:00:00 这种，截成“日期 时分”就够了
function dateText(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

// 路由复用时重新加载列表和券库
watch(() => route?.fullPath, (next, prev) => {
  if (prev && next !== prev && route?.name === 'AdminMemberPlans') {
    loadPlans()
    loadCouponTemplates()
  }
})
</script>

<style scoped>
.plan-filter {
  width: 140px;
}

.row-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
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

.field-help {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 400;
  line-height: var(--leading-normal);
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
}
</style>
