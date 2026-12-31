<template>
  <div class="page-shell account-edit-page">
    <PageHeader :title="config.title" :description="config.lede">
      <router-link to="/profile" class="btn btn-outline">返回个人中心</router-link>
    </PageHeader>

    <div v-if="loading" class="account-edit-card account-edit-state" aria-busy="true">
      <LoadingSpinner text="正在读取当前设置…" />
    </div>

    <div v-else-if="loadError" class="account-edit-card account-edit-state" role="alert">
      <strong>当前设置读取失败</strong>
      <p>{{ loadError }}</p>
      <button class="btn btn-outline" type="button" @click="initialize">重试</button>
    </div>

    <section v-else-if="done" class="account-edit-card account-edit-state" aria-live="polite">
      <span class="success-mark" aria-hidden="true">
        <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M20 6 9 17l-5-5" />
        </svg>
      </span>
      <h2>{{ type === 'realName' ? '实名信息已提交' : '修改已生效' }}</h2>
      <p>
        {{
          type === 'realName'
            ? '平台会在 1–2 个工作日内完成审核，结果将通过站内通知告知你。'
            : '你可以返回个人中心继续其他设置。'
        }}
      </p>
      <router-link to="/profile" class="btn btn-primary">返回个人中心</router-link>
    </section>

    <form v-else class="account-edit-card" novalidate @submit.prevent="submit">
      <div class="current-setting">
        <div>
          <span class="current-setting__label">当前设置</span>
          <strong>{{ current }}</strong>
        </div>
        <span class="current-setting__hint">{{ config.currentHint }}</span>
      </div>

      <div class="account-fields">
        <div v-if="type === 'phone'" class="account-field">
          <label for="account-phone">新手机号</label>
          <input
            id="account-phone"
            v-model.trim="form.phone_wsh"
            type="tel"
            inputmode="tel"
            maxlength="11"
            autocomplete="tel"
            placeholder="请输入 11 位手机号"
            :aria-invalid="Boolean(errors.phone)"
            :aria-describedby="errors.phone ? 'account-phone-error' : 'account-phone-hint'"
            @input="errors.phone = ''"
          >
          <p v-if="errors.phone" id="account-phone-error" class="field-error" role="alert">{{ errors.phone }}</p>
          <p v-else id="account-phone-hint" class="field-hint">修改后请使用新号码登录。</p>
        </div>

        <div v-else-if="type === 'email'" class="account-field">
          <label for="account-email">新邮箱</label>
          <input
            id="account-email"
            v-model.trim="form.email_wsh"
            type="email"
            inputmode="email"
            autocomplete="email"
            placeholder="name@example.com"
            :aria-invalid="Boolean(errors.email)"
            :aria-describedby="errors.email ? 'account-email-error' : undefined"
            @input="errors.email = ''"
          >
          <p v-if="errors.email" id="account-email-error" class="field-error" role="alert">{{ errors.email }}</p>
        </div>

        <template v-else-if="type === 'realName'">
          <div class="account-field">
            <label for="account-real-name">真实姓名</label>
            <input
              id="account-real-name"
              v-model.trim="form.real_name_wsh"
              autocomplete="name"
              placeholder="与证件完全一致"
              :aria-invalid="Boolean(errors.realName)"
              :aria-describedby="errors.realName ? 'account-real-name-error' : undefined"
              @input="errors.realName = ''"
            >
            <p v-if="errors.realName" id="account-real-name-error" class="field-error" role="alert">{{ errors.realName }}</p>
          </div>

          <div class="account-field">
            <label for="account-id-card">身份证号</label>
            <input
              id="account-id-card"
              v-model.trim="form.id_card_no_wsh"
              maxlength="18"
              autocomplete="off"
              placeholder="18 位身份证号码"
              :aria-invalid="Boolean(errors.idCard)"
              :aria-describedby="errors.idCard ? 'account-id-card-error' : 'account-id-card-hint'"
              @input="errors.idCard = ''"
            >
            <p v-if="errors.idCard" id="account-id-card-error" class="field-error" role="alert">{{ errors.idCard }}</p>
            <p v-else id="account-id-card-hint" class="field-hint">证件信息仅用于本次核验。</p>
          </div>
        </template>

        <template v-else>
          <div class="account-field">
            <label for="account-payment-password">支付密码</label>
            <input
              id="account-payment-password"
              v-model="form.payment_password_wsh"
              type="password"
              inputmode="numeric"
              maxlength="6"
              autocomplete="new-password"
              placeholder="6 位数字"
              :aria-invalid="Boolean(errors.password)"
              :aria-describedby="errors.password ? 'account-payment-password-error' : undefined"
              @input="setNumericPassword('payment_password_wsh'); errors.password = ''"
            >
            <p v-if="errors.password" id="account-payment-password-error" class="field-error" role="alert">{{ errors.password }}</p>
          </div>

          <div class="account-field">
            <label for="account-payment-password-confirm">确认支付密码</label>
            <input
              id="account-payment-password-confirm"
              v-model="form.confirm_payment_password_wsh"
              type="password"
              inputmode="numeric"
              maxlength="6"
              autocomplete="new-password"
              placeholder="再次输入"
              :aria-invalid="Boolean(errors.confirm)"
              :aria-describedby="errors.confirm ? 'account-payment-password-confirm-error' : 'account-payment-password-confirm-hint'"
              @input="setNumericPassword('confirm_payment_password_wsh'); errors.confirm = ''"
            >
            <p v-if="errors.confirm" id="account-payment-password-confirm-error" class="field-error" role="alert">{{ errors.confirm }}</p>
            <p v-else id="account-payment-password-confirm-hint" class="field-hint">确认项只在本地校验，不会发送到服务器。</p>
          </div>
        </template>
      </div>

      <div class="account-actions">
        <button type="submit" class="btn btn-primary" :disabled="submitting">
          {{ submitting ? '保存中…' : type === 'realName' ? '提交审核' : '保存修改' }}
        </button>
        <router-link to="/profile" class="btn btn-outline">取消</router-link>
      </div>
    </form>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import {
  getCurrentUser,
  updatePhone,
  updateEmail,
  updateRealName,
  updatePaymentPassword,
} from '@/api/auth'

const route = useRoute()
const authStore = useAuthStore()
const appStore = useAppStore()
const submitting = ref(false)
const loading = ref(true)
const loadError = ref('')
const done = ref(false)
const profile = ref(null)
let requestId = 0

const form = reactive({
  phone_wsh: '',
  email_wsh: '',
  real_name_wsh: '',
  id_card_no_wsh: '',
  payment_password_wsh: '',
  confirm_payment_password_wsh: '',
})
const errors = reactive({
  phone: '',
  email: '',
  realName: '',
  idCard: '',
  password: '',
  confirm: '',
})

const type = computed(() => route.meta.accountType || 'phone')
const configMap = {
  phone: {
    title: '更改手机号',
    lede: '手机号用于订单联系和账号安全通知，修改后请使用新号码登录。',
    currentHint: '只显示脱敏号码',
    submit: updatePhone,
  },
  email: {
    title: '更改邮箱',
    lede: '邮箱用于账号通知和找回密码。',
    currentHint: '只显示脱敏地址',
    submit: updateEmail,
  },
  realName: {
    title: '实名认证',
    lede: '实名信息单独提交，避免在个人资料页误改。',
    currentHint: '审核通过后生效',
    submit: updateRealName,
  },
  paymentPassword: {
    title: '设置支付密码',
    lede: '余额支付时需要输入 6 位支付密码。请不要在聊天中发送密码。',
    currentHint: '不会明文显示',
    submit: updatePaymentPassword,
  },
}
const config = computed(() => configMap[type.value] || configMap.phone)

function maskPhone(value) {
  const phone = String(value ?? '')
  if (phone.includes('*')) return phone
  return phone.length === 11 ? `${phone.slice(0, 3)}****${phone.slice(7)}` : phone || '未设置'
}

function maskEmail(value) {
  const email = String(value ?? '')
  if (email.includes('***')) return email
  const at = email.indexOf('@')
  if (at <= 0) return email || '未设置'
  return `${email.slice(0, Math.min(2, at))}***${email.slice(at)}`
}

const current = computed(() => {
  const data = profile.value || {}
  if (type.value === 'phone') return maskPhone(data.phone_wsh)
  if (type.value === 'email') return maskEmail(data.email_wsh)
  if (type.value === 'realName') return data.real_name_wsh || '未认证'
  return data.payment_password_set_wsh ? '已设置' : '未设置'
})

function clearState() {
  done.value = false
  loadError.value = ''
  Object.assign(form, {
    phone_wsh: '',
    email_wsh: '',
    real_name_wsh: '',
    id_card_no_wsh: '',
    payment_password_wsh: '',
    confirm_payment_password_wsh: '',
  })
  Object.keys(errors).forEach((key) => {
    errors[key] = ''
  })
}

async function initialize() {
  const currentRequestId = ++requestId
  clearState()
  loading.value = true
  profile.value = null

  try {
    const response = await getCurrentUser()
    if (currentRequestId !== requestId) return
    if (response.code !== 200 || !response.data) {
      throw new Error(response.message || '无法读取当前资料')
    }
    profile.value = response.data
    if (type.value === 'realName') {
      Object.assign(form, {
        real_name_wsh: response.data.real_name_wsh || '',
        id_card_no_wsh: response.data.id_card_no_wsh || '',
      })
    }
  } catch (caught) {
    if (currentRequestId !== requestId) return
    loadError.value = caught?.response?.data?.message || caught?.message || '请稍后重试'
  }

  if (currentRequestId === requestId) loading.value = false
}

watch(type, initialize, { immediate: true })

function setNumericPassword(field) {
  form[field] = form[field].replace(/\D/g, '')
}

function buildPayload() {
  if (type.value === 'phone') return { phone_wsh: form.phone_wsh }
  if (type.value === 'email') return { email_wsh: form.email_wsh }
  if (type.value === 'paymentPassword') return { payment_password_wsh: form.payment_password_wsh }
  return { real_name_wsh: form.real_name_wsh, id_card_no_wsh: form.id_card_no_wsh }
}

function validate() {
  Object.keys(errors).forEach((key) => {
    errors[key] = ''
  })
  if (type.value === 'phone' && !/^1\d{10}$/.test(form.phone_wsh)) {
    errors.phone = '请输入 11 位有效手机号'
    return false
  }
  if (type.value === 'email' && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email_wsh)) {
    errors.email = '请输入有效的邮箱地址'
    return false
  }
  if (type.value === 'realName') {
    if (!form.real_name_wsh) {
      errors.realName = '请输入真实姓名'
      return false
    }
    if (!/^\d{17}[\dXx]$/.test(form.id_card_no_wsh)) {
      errors.idCard = '请输入 18 位身份证号码'
      return false
    }
  }
  if (type.value === 'paymentPassword') {
    if (!/^\d{6}$/.test(form.payment_password_wsh)) {
      errors.password = '支付密码必须是 6 位数字'
      return false
    }
    if (form.payment_password_wsh !== form.confirm_payment_password_wsh) {
      errors.confirm = '两次输入的支付密码不一致'
      return false
    }
  }
  return true
}

async function submit() {
  if (submitting.value || !validate()) return
  submitting.value = true
  try {
    const response = await config.value.submit(buildPayload())
    if (response.code !== 200) {
      appStore.addToast(response.message || '保存失败', 'error')
      return
    }

    if (type.value === 'paymentPassword') {
      if (authStore.user) {
        authStore.user = { ...authStore.user, payment_password_set_wsh: true }
        localStorage.setItem('user', JSON.stringify(authStore.user))
      }
    } else if (authStore.user) {
      authStore.user = { ...authStore.user, ...(response.data || {}) }
      localStorage.setItem('user', JSON.stringify(authStore.user))
    }
    form.payment_password_wsh = ''
    form.confirm_payment_password_wsh = ''
    appStore.addToast('保存成功', 'success')
    done.value = true
  } catch (caught) {
    if (type.value === 'paymentPassword' && ['ECONNABORTED', 'ETIMEDOUT'].includes(caught?.code)) {
      appStore.addToast('保存超时，结果未确认。请关闭多余的本站标签页后刷新。', 'error')
      return
    }
    appStore.addToast(caught?.response?.data?.message || '保存失败', 'error')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.account-edit-page {
  max-width: 820px;
}

.account-edit-card {
  width: min(100%, 680px);
  padding: var(--space-6);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-sm);
}

.account-edit-state {
  display: grid;
  justify-items: center;
  gap: var(--space-3);
  padding: var(--space-10) var(--space-6);
  text-align: center;
}

.account-edit-state h2,
.account-edit-state strong {
  color: var(--ref-ink);
  font-size: var(--text-lg);
}

.account-edit-state p {
  max-width: 52ch;
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.success-mark {
  display: grid;
  width: 48px;
  height: 48px;
  place-items: center;
  color: var(--ref-success);
  background: color-mix(in srgb, var(--ref-success) 12%, var(--ref-surface));
  border-radius: var(--radius-full);
}

.current-setting {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  padding-bottom: var(--space-5);
  margin-bottom: var(--space-5);
  border-bottom: 1px solid var(--ref-line);
}

.current-setting > div {
  display: grid;
  gap: var(--space-1);
}

.current-setting__label,
.current-setting__hint {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.current-setting strong {
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 600;
}

.account-fields {
  display: grid;
  gap: var(--space-5);
}

.account-field {
  display: grid;
  gap: var(--space-2);
}

.account-field label {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.field-hint,
.field-error {
  font-size: var(--text-xs);
  line-height: var(--leading-normal);
}

.field-hint {
  color: var(--ref-muted);
}

.field-error {
  color: var(--ref-danger);
}

.account-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  margin-top: var(--space-6);
  padding-top: var(--space-5);
  border-top: 1px solid var(--ref-line);
}
</style>
