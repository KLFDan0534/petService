<template>
  <div class="customer-service-apply-page page-shell section-stack">
    <PageHeader
      title="申请成为商家客服"
      description="客服负责处理某个商家的用户工单与投诉。通过审核后，你会获得该商家的客服工作台权限。"
    >
      <span class="badge badge-info">
        已提交 {{ loading ? '—' : applications.length }} 份申请
      </span>
    </PageHeader>

    <LoadingSpinner v-if="loading" text="正在加载商家与申请记录…" />

    <EmptyState
      v-else-if="error"
      icon="!"
      title="申请内容加载失败"
      :description="error"
    >
      <button type="button" class="btn btn-primary" @click="loadMerchantsAndApplications">重新加载</button>
    </EmptyState>

    <template v-else>
      <section class="section-block" aria-label="申请流程">
        <header class="section-heading">
          <div>
            <h2>申请流程</h2>
            <p>三步完成，审核结果会在这个页面更新。</p>
          </div>
        </header>

        <ol class="process-list">
          <li v-for="step in steps" :key="step.label" class="card step-card">
            <h3>{{ step.label }}</h3>
            <p>{{ step.detail }}</p>
          </li>
        </ol>
      </section>

      <section class="section-block" aria-label="填写申请">
        <header class="section-heading">
          <div>
            <h2>填写申请</h2>
            <p>选择服务商家，并说明你的经验与可投入时间。</p>
          </div>
        </header>

        <form class="card application-form" novalidate @submit.prevent="submitApplication">
          <p v-if="pending" class="inline-alert inline-alert--info">
            你已有一份申请正在审核中。可以继续申请其他商家，同一商家请等待当前结果。
          </p>
          <p v-if="submitError" class="inline-alert" role="alert">{{ submitError }}</p>

          <div class="form-group">
            <label for="csa-merchant">
              服务商家 <span class="required-mark" aria-hidden="true">*</span>
            </label>
            <select
              id="csa-merchant"
              v-model="form.merchant_id_wsh"
              :class="{ 'is-invalid': errors.merchant }"
              :aria-invalid="Boolean(errors.merchant)"
              :aria-describedby="errors.merchant ? 'csa-merchant-error' : 'csa-merchant-hint'"
              @change="errors.merchant = ''"
            >
              <option value="" disabled>选择你要服务的商家</option>
              <option v-for="merchant in merchants" :key="merchant.id_wsh" :value="merchant.id_wsh">
                {{ merchant.name_wsh || `商家 #${merchant.id_wsh}` }}
              </option>
            </select>
            <p v-if="errors.merchant" id="csa-merchant-error" class="field-error" role="alert">
              {{ errors.merchant }}
            </p>
            <p v-else id="csa-merchant-hint" class="field-hint">
              客服权限按商家隔离，你只能处理所服务商家的工单与投诉。
            </p>
          </div>

          <div class="form-group">
            <label for="csa-note">
              申请说明 <span class="required-mark" aria-hidden="true">*</span>
            </label>
            <textarea
              id="csa-note"
              v-model="form.applicant_note_wsh"
              rows="6"
              maxlength="500"
              :class="{ 'is-invalid': errors.note }"
              :aria-invalid="Boolean(errors.note)"
              :aria-describedby="errors.note ? 'csa-note-error' : 'csa-note-hint'"
              placeholder="介绍你的客服或宠物服务经验、每天可投入的时间段，以及为什么想服务这家门店。"
              @input="errors.note = ''"
            />
            <p v-if="errors.note" id="csa-note-error" class="field-error" role="alert">
              {{ errors.note }}
            </p>
            <p v-else id="csa-note-hint" class="field-hint">
              {{ form.applicant_note_wsh.length }}/500 · 商家主要依据这段说明做判断。
            </p>
          </div>

          <div class="form-actions">
            <button
              type="submit"
              class="btn btn-primary"
              :disabled="submitting || !merchants.length"
            >
              {{ submitting ? '提交中…' : '提交申请' }}
            </button>
            <p v-if="!merchants.length" class="field-hint">暂时没有可申请的商家。</p>
          </div>
        </form>
      </section>

      <section class="section-block" aria-label="我的申请记录">
        <header class="section-heading">
          <div>
            <h2>我的申请记录</h2>
            <p>每一次提交的审核状态与商家意见。</p>
          </div>
        </header>

        <EmptyState
          v-if="!applications.length"
          icon="单"
          title="还没有提交过申请"
          description="选择一个商家并说明你的经验，提交后审核结果会显示在这里。"
        />

        <ul v-else class="card record-list">
          <li v-for="(item, index) in applications" :key="item.id_wsh ?? index" class="record-row">
            <div class="record-main">
              <h3>{{ item.nickname_wsh || item.username_wsh || '客服申请' }}</h3>
              <p v-if="item.applicant_note_wsh" class="record-note">{{ item.applicant_note_wsh }}</p>
              <p v-if="item.review_note_wsh" class="record-review">
                审核意见：{{ item.review_note_wsh }}
              </p>
            </div>
            <div class="record-side">
              <span :class="['badge', badgeClass(item.status_wsh)]">{{ statusLabel(item.status_wsh) }}</span>
              <time>{{ dateText(item.created_at_wsh) }}</time>
            </div>
          </li>
        </ul>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import { useAppStore } from '@/stores/app'
import { getMerchants } from '@/api/merchant'
import {
  applyMerchantCustomerService,
  getMyCustomerServiceApplications,
} from '@/api/merchantCustomerService'

const appStore = useAppStore()

const steps = [
  { label: '选择商家', detail: '客服权限按商家授予，你只会看到该商家的工单与投诉。' },
  { label: '说明经验', detail: '写清楚你的服务经验与可投入时间，这是商家判断的主要依据。' },
  { label: '等待审核', detail: '商家或平台管理员审核通过后，客服工作台会自动开放。' },
]

const merchants = ref([])
const applications = ref([])
const loading = ref(true)
const error = ref('')
const submitting = ref(false)
const submitError = ref('')

const form = reactive({
  merchant_id_wsh: '',
  applicant_note_wsh: '',
})
const errors = reactive({ merchant: '', note: '' })

const pending = computed(() => applications.value.some(item => item.status_wsh === 'pending'))

function statusLabel(status) {
  return {
    pending: '待审核',
    approved: '已通过',
    rejected: '已拒绝',
  }[status] || status || '未知'
}

function badgeClass(status) {
  return {
    pending: 'badge-warning',
    approved: 'badge-success',
    rejected: 'badge-danger',
  }[status] || 'badge-info'
}

function dateText(value) {
  if (!value) return ''
  try {
    return new Date(value).toLocaleString('zh-CN', { dateStyle: 'short', timeStyle: 'short' })
  } catch {
    return String(value)
  }
}

function validate() {
  errors.merchant = form.merchant_id_wsh ? '' : '请选择要服务的商家。'
  if (!form.applicant_note_wsh.trim()) {
    errors.note = '请填写申请说明。'
  } else if (form.applicant_note_wsh.trim().length < 10) {
    errors.note = '申请说明至少需要 10 个字，商家才能更好判断。'
  } else {
    errors.note = ''
  }
  return !errors.merchant && !errors.note
}

async function loadMerchants() {
  const response = await getMerchants()
  if (response.code !== 200) throw new Error(response.message || '商家加载失败')
  merchants.value = response.data || []
}

async function loadApplications() {
  const response = await getMyCustomerServiceApplications()
  if (response.code !== 200) throw new Error(response.message || '申请记录加载失败')
  applications.value = (response.data || []).map(item => ({
    ...item,
    merchant_name_wsh: item.merchant_name_wsh || `商家 #${item.merchant_id_wsh}`,
    applicant_note_wsh: item.applicant_note_wsh || '',
    review_note_wsh: item.review_note_wsh || '',
  }))
}

async function loadMerchantsAndApplications() {
  error.value = ''
  loading.value = true
  try {
    await Promise.all([loadMerchants(), loadApplications()])
  } catch (caught) {
    error.value = caught?.response?.data?.message
      || caught?.message
      || '内容加载失败，请稍后重试。'
  } finally {
    loading.value = false
  }
}

async function submitApplication() {
  if (submitting.value) return
  submitError.value = ''
  if (!validate()) return
  submitting.value = true
  try {
    const response = await applyMerchantCustomerService({
      merchant_id_wsh: Number(form.merchant_id_wsh),
      applicant_note_wsh: form.applicant_note_wsh.trim(),
    })
    if (response.code === 200) {
      appStore.addToast('申请已提交，请等待商家审核', 'success')
      form.merchant_id_wsh = ''
      form.applicant_note_wsh = ''
      errors.merchant = ''
      errors.note = ''
      await loadApplications()
    } else {
      submitError.value = response.message || '提交申请失败'
    }
  } catch (caught) {
    submitError.value = caught?.response?.data?.message || '提交申请失败'
  } finally {
    submitting.value = false
  }
}

onMounted(loadMerchantsAndApplications)
</script>

<style scoped>
.customer-service-apply-page {
  width: 100%;
}

.section-block {
  display: grid;
  gap: var(--space-4);
}

.section-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  line-height: var(--leading-tight);
}

.section-heading p {
  margin-top: var(--space-2);
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.process-list {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-4);
  list-style: none;
}

.step-card {
  display: grid;
  align-content: start;
  gap: var(--space-2);
}

.step-card h3 {
  color: var(--ref-ink);
  font-size: var(--text-base);
}

.step-card p {
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.application-form {
  display: grid;
  gap: var(--space-4);
}

.application-form .form-group {
  margin-bottom: 0;
}

.required-mark {
  color: var(--ref-danger);
}

.field-hint,
.field-error {
  margin-top: var(--space-2);
  font-size: var(--text-xs);
  line-height: var(--leading-normal);
}

.field-hint {
  color: var(--ref-muted);
}

.field-error {
  color: var(--ref-danger);
}

.application-form select.is-invalid,
.application-form textarea.is-invalid {
  border-color: var(--ref-danger);
}

.form-actions {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.inline-alert {
  padding: var(--space-3) var(--space-4);
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line));
  border-radius: var(--radius-control);
  line-height: var(--leading-relaxed);
}

.inline-alert--info {
  color: var(--ref-ink-soft);
  background: color-mix(in srgb, var(--ref-info) 8%, var(--ref-surface));
  border-color: color-mix(in srgb, var(--ref-info) 28%, var(--ref-line));
}

.record-list {
  padding-block: 0;
  list-style: none;
}

.record-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  padding-block: var(--space-4);
  border-bottom: 1px solid var(--ref-line);
}

.record-row:last-child {
  border-bottom: 0;
}

.record-main {
  min-width: 0;
  flex: 1;
}

.record-main h3 {
  color: var(--ref-ink);
  font-size: var(--text-sm);
}

.record-note {
  display: -webkit-box;
  margin-top: var(--space-2);
  overflow: hidden;
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.record-review {
  margin-top: var(--space-2);
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.record-side {
  display: grid;
  flex: 0 0 auto;
  justify-items: end;
  gap: var(--space-2);
}

.record-side time {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
}

@media (max-width: 800px) {
  .process-list {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .form-actions,
  .record-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .record-side {
    justify-items: start;
  }
}
</style>
