<template>
  <div class="member-plan-page">
    <div class="member-plan-toolbar">
      <h2>会员套餐管理</h2>
      <div class="toolbar-actions">
        <select v-model="statusFilter" class="filter-select" @change="loadPlans">
          <option value="">全部状态</option>
          <option value="1">启用</option>
          <option value="0">停用</option>
        </select>
        <button class="btn btn-outline btn-sm icon-btn" type="button" :disabled="loading" @click="loadPlans">
          <AppIcon><Refresh /></AppIcon>
          <span>刷新</span>
        </button>
        <button class="btn btn-primary btn-sm icon-btn" type="button" :disabled="submitting" @click="openCreate">
          <AppIcon><Plus /></AppIcon>
          <span>新建套餐</span>
        </button>
      </div>
    </div>

    <div v-if="loading" class="loading">加载中...</div>
    <div v-else class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>编码</th>
            <th>名称</th>
            <th>会员等级</th>
            <th>价格</th>
            <th>有效期</th>
            <th>每次开通或续费赠券</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="plan in plans" :key="plan.id_wsh">
            <td><code>{{ plan.code_wsh }}</code></td>
            <td>{{ plan.name_wsh }}</td>
            <td>{{ levelText(plan.level_wsh) }}</td>
            <td>¥{{ money(plan.price_wsh) }}</td>
            <td>{{ plan.duration_days_wsh }} 天</td>
            <td>{{ plan.coupon_amount_wsh != null
              ? `满 ¥${money(plan.coupon_threshold_wsh)} 减 ¥${money(plan.coupon_amount_wsh)} × ${plan.coupon_count_wsh}`
              : '赠券不可用，请重新配置' }}</td>
            <td>
              <span :class="['badge', plan.status_wsh === 1 ? 'badge-success' : 'badge-disabled']">
                {{ plan.status_wsh === 1 ? '启用' : '停用' }}
              </span>
            </td>
            <td>{{ dateText(plan.updated_at_wsh || plan.created_at_wsh) }}</td>
            <td>
              <div class="row-actions">
                <button class="btn btn-outline btn-sm square-btn" type="button" title="编辑" :disabled="submitting" @click="openEdit(plan)">
                  <AppIcon><Edit /></AppIcon>
                </button>
                <button
                  class="btn btn-sm square-btn"
                  :class="plan.status_wsh === 1 ? 'btn-danger' : 'btn-success'"
                  type="button"
                  :title="plan.status_wsh === 1 ? '停用' : '启用'"
                  :disabled="submitting"
                  @click="toggleStatus(plan)"
                >
                  <AppIcon><SwitchButton /></AppIcon>
                </button>
                <button class="btn btn-danger btn-sm square-btn" type="button" title="删除" :disabled="submitting" @click="removePlan(plan)">
                  <AppIcon><Delete /></AppIcon>
                </button>
              </div>
            </td>
          </tr>
          <tr v-if="plans.length === 0">
            <td colspan="9" class="empty-cell">暂无会员套餐</td>
          </tr>
        </tbody>
      </table>
    </div>

    <AppDialog
      :visible="showForm"
      :width="860"
      :title="editingPlan ? '编辑会员套餐' : '新建会员套餐'"
      @close="closeForm"
    >
        <form id="member-plan-form" @submit.prevent="submitForm">
          <div class="form-grid">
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
            </label>
            <label class="form-field form-field--wide">
              备注
              <textarea v-model.trim="form.remark_wsh" maxlength="500" rows="3"></textarea>
            </label>
          </div>
        </form>
      <template #footer>
        <button class="btn btn-secondary btn-sm" type="button" @click="closeForm">取消</button>
        <button class="btn btn-primary btn-sm" type="submit" form="member-plan-form" :disabled="submitting">
          {{ submitting ? '保存中...' : '保存' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Delete, Edit, Plus, Refresh, SwitchButton } from '@element-plus/icons-vue'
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
// 页面上的开关都集中在上面这几行：谁在加载、谁在提交、弹窗开没开
const loading = ref(false)
const submitting = ref(false)
const showForm = ref(false)
const editingPlan = ref(null)
const statusFilter = ref('')
// 上面是各种开关，下面是两份数据：套餐列表和券库里能选的券
const plans = ref([])
const couponTemplates = ref([])
const couponLoading = ref(false)
const form = reactive(defaultForm())
// 进页面先拉套餐和券库，不然打开编辑时选券那块是空的
onMounted(() => {
  loadPlans()
  loadCouponTemplates()
})

// 按筛选框里的状态拉列表，选“全部状态”时不带这个参数
async function loadPlans() {
  loading.value = true
  try {
    const params = statusFilter.value === '' ? {} : { status_wsh: Number(statusFilter.value) }
    const res = await getAdminMemberPlans(params)
    if (res.code === 200) {
      plans.value = Array.isArray(res.data) ? res.data : []
    } else {
      appStore.addToast(res.message || '会员套餐加载失败', 'error')
    }
  } catch (e) {
    appStore.addToast('会员套餐加载失败', 'error')
  } finally {
    loading.value = false
  }
}

// 券库单独拉一份放内存里，套餐表单选券时直接用，不用每次开弹窗都请求
async function loadCouponTemplates() {
  couponLoading.value = true
  try {
    const res = await getCouponTemplates()
    if (res.code === 200) {
      couponTemplates.value = (res.data || []).filter(c => c.scope_type_wsh === 'membership' && c.status_wsh === 1)
    } else {
      appStore.addToast(res.message || '优惠券加载失败', 'error')
    }
  } catch (e) {
    appStore.addToast('优惠券加载失败', 'error')
  } finally {
    couponLoading.value = false
  }
}

function openCreate() {
  editingPlan.value = null
  Object.assign(form, defaultForm())
  showForm.value = true
}

function openEdit(plan) {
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

// 关弹窗顺手把“正在编辑”清掉，不然下次打开会被当成编辑
function closeForm() {
  showForm.value = false
  editingPlan.value = null
}

// 保存这条线：先跑校验，不通过就弹个提示停在原地；
// 通过后看 editingPlan 有没有值决定是新增还是修改，成功后关弹窗、重拉列表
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
    if (res.code === 200) {
      appStore.addToast(editingPlan.value ? '会员套餐已更新' : '会员套餐已创建', 'success')
      closeForm()
      await loadPlans()
    } else {
      appStore.addToast(res.message || '会员套餐保存失败', 'error')
    }
  } catch (e) {
    appStore.addToast(e?.message || '会员套餐保存失败', 'error')
  } finally {
    submitting.value = false
  }
}

// 启停只动状态这一个值，不用把整张表单重新提交一遍
async function toggleStatus(plan) {
  if (submitting.value) return
  submitting.value = true
  try {
    const nextStatus = plan.status_wsh === 1 ? 0 : 1
    const res = await updateMemberPlanStatus(plan.id_wsh, nextStatus)
    if (res.code === 200) {
      plan.status_wsh = nextStatus
      appStore.addToast(nextStatus === 1 ? '会员套餐已启用' : '会员套餐已停用', 'success')
    } else {
      appStore.addToast(res.message || '状态更新失败', 'error')
    }
  } catch (e) {
    appStore.addToast('状态更新失败', 'error')
  } finally {
    submitting.value = false
  }
}

// 删之前先确认；后端会因为有关联会员或订单拒绝删除，所以错误提示要原样透出来
async function removePlan(plan) {
  if (!confirm(`确定删除会员套餐“${plan.name_wsh}”吗？已有会员或订单引用时后端会拒绝删除。`)) return
  submitting.value = true
  try {
    const res = await deleteMemberPlan(plan.id_wsh)
    if (res.code === 200) {
      appStore.addToast('会员套餐已删除', 'success')
      await loadPlans()
    } else {
      appStore.addToast(res.message || '删除失败', 'error')
    }
  } catch (e) {
    appStore.addToast(e?.message || '删除失败', 'error')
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

</script>

<style scoped>
.member-plan-page {
  display: grid;
  gap: 16px;
}

.member-plan-toolbar {
  align-items: center;
  display: flex;
  gap: 12px;
  justify-content: space-between;
  flex-wrap: wrap;
  min-width: 0;
}

.member-plan-toolbar h2 {
  font-size: 22px;
  margin: 0;
  min-width: 0;
}

.toolbar-actions,
.row-actions {
  align-items: center;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  min-width: 0;
}

.filter-select {
  min-height: 36px;
  padding: 8px 12px;
  width: 120px;
}

.icon-btn :deep(.el-icon),
.square-btn :deep(.el-icon) {
  font-size: 16px;
}

.square-btn {
  height: var(--control-height-sm);
  min-height: 34px;
  padding: 0;
  width: 34px;
}

.member-plan-modal {
  max-width: 860px;
}

.form-grid {
  display: grid;
  gap: 14px;
  grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
}

.form-field {
  color: var(--color-muted-foreground);
  display: grid;
  font-size: 13px;
  gap: 6px;
}

.form-field--wide {
  grid-column: 1 / -1;
}

.field-help {
  color: var(--color-muted-foreground);
  font-size: 12px;
  line-height: 1.5;
}


.muted,
.empty-cell {
  color: var(--color-muted-foreground);
}

.empty-cell {
  padding: 32px;
  text-align: center;
}

code {
  background: var(--color-muted);
  border-radius: var(--radius-inline);
  color: var(--color-foreground);
  font-size: 12px;
  padding: 3px 6px;
}

@media (max-width: 720px) {
  .member-plan-toolbar,
  .toolbar-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .filter-select,
  .toolbar-actions .btn {
    width: 100%;
  }

}
</style>
