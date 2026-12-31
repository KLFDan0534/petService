<template>
  <AuthLayout>
    <header class="auth-head">
      <h1 class="auth-title">{{ sent ? '密码已重置' : '找回密码' }}</h1>
      <p class="auth-lede">
        {{ sent ? '请使用下方临时密码登录，登录后请尽快到「账号设置」修改密码。' : (mode === 'email' ? '请输入邮箱，我们会为你生成一个临时密码。' : '请输入注册时使用的手机号，我们会为你生成一个临时密码。') }}
      </p>
    </header>

    <!-- 服务端错误（非字段校验） -->
    <div v-if="formError" class="auth-alert auth-alert-error" role="alert">{{ formError }}</div>

    <!-- sent state -->
    <div v-if="sent" class="auth-sent">
      <span class="auth-sent-icon" aria-hidden="true">✉</span>
      <p class="auth-sent-main">已为账号 <b class="auth-sent-acc">{{ account }}</b> 生成临时密码：</p>
      <p class="auth-temp-pwd">
        <code>{{ tempPassword }}</code>
        <button type="button" class="btn btn-outline btn-sm" @click="copyTemp">{{ copied ? '已复制' : '复制' }}</button>
      </p>
      <p class="auth-sent-sub">该密码仅本次显示，请妥善保存；忘记可重新重置。</p>
      <div class="auth-sent-actions">
        <router-link to="/login" class="btn btn-primary">去登录</router-link>
        <button type="button" class="btn btn-outline" @click="resetForm">换一个账号</button>
      </div>
    </div>

    <!-- form -->
    <form v-else class="auth-form" novalidate @submit.prevent="handleReset">
      <div class="auth-field">
        <label class="auth-label" for="fp-account">{{ mode === 'email' ? '邮箱' : '手机号' }}<span class="auth-req">*</span></label>
        <input
          id="fp-account"
          v-model="account"
          class="auth-input"
          :class="{ 'auth-input-error': error }"
          :type="mode === 'email' ? 'email' : 'tel'"
          :inputmode="mode === 'email' ? 'email' : 'numeric'"
          :autocomplete="mode === 'email' ? 'email' : 'tel'"
          autofocus
          :placeholder="mode === 'email' ? '请输入邮箱' : '请输入手机号'"
        >
        <p v-if="error" class="auth-error">{{ error }}</p>
        <p v-if="mode === 'email'" class="auth-hint">
          注册时使用手机号，邮箱为选填项；若账号未绑定邮箱，可
          <button type="button" class="auth-switch" @click="switchMode('phone')">用手机号找回</button>
        </p>
        <p v-else class="auth-hint">
          请填写注册时使用的手机号；也可以
          <button type="button" class="auth-switch" @click="switchMode('email')">改用邮箱找回</button>
        </p>
      </div>

      <button type="submit" class="btn btn-primary btn-lg" :disabled="loading">{{ loading ? '重置中…' : '重置密码' }}</button>
    </form>

    <!-- footer -->
    <div class="auth-foot">
      <span>想起密码了？</span>
      <router-link to="/login" class="auth-link">返回登录</router-link>
    </div>
  </AuthLayout>
</template>

<script setup>
import AuthLayout from '@/components/layout/AuthLayout.vue'
import { ref } from 'vue'
import { forgotPassword } from '@/api/auth'

const mode = ref('email')
const account = ref('')
const error = ref('')
const formError = ref('')
const sent = ref(false)
const tempPassword = ref('')
const copied = ref(false)
const loading = ref(false)

function switchMode(next) {
  mode.value = next
  account.value = ''
  error.value = ''
  formError.value = ''
  copied.value = false
}

async function copyTemp() {
  try {
    await navigator.clipboard.writeText(tempPassword.value)
    copied.value = true
    setTimeout(() => { copied.value = false }, 1500)
  } catch {
    copied.value = false
  }
}

function resetForm() {
  sent.value = false
  error.value = ''
  formError.value = ''
  account.value = ''
  tempPassword.value = ''
  copied.value = false
  mode.value = 'email'
}

async function handleReset() {
  if (loading.value) return
  error.value = ''
  formError.value = ''
  const value = account.value.trim()
  const label = mode.value === 'email' ? '邮箱' : '手机号'
  if (!value) {
    error.value = `请输入${label}`
    return
  }
  if (mode.value === 'email') {
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) {
      error.value = '邮箱格式不正确，例如 name@example.com'
      return
    }
  } else if (!/^1[3-9]\d{9}$/.test(value)) {
    error.value = '手机号格式不正确，请输入 11 位手机号'
    return
  }

  loading.value = true
  try {
    const r = await forgotPassword({ email_wsh: value })
    if (r.code === 200) {
      tempPassword.value = r.data || ''
      sent.value = true
    } else {
      const msg = r.message || r.msg || ''
      formError.value = msg.includes('用户不存在')
        ? `未找到该${label}对应的账号，请检查后重试`
        : (msg || `重置失败，请确认${label}是否正确`)
    }
  } catch (e) {
    const msg = e.response?.data?.message || ''
    formError.value = msg.includes('用户不存在')
      ? `未找到该${label}对应的账号，请检查后重试`
      : (msg || '重置服务暂时无法连接，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped src="@/assets/css/auth.css"></style>
<style scoped>
.auth-sent {
  margin-top: var(--space-6);
  padding: var(--space-8) var(--space-6);
  text-align: center;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}
.auth-sent-icon {
  display: grid;
  width: var(--space-12);
  height: var(--space-12);
  margin-inline: auto;
  place-items: center;
  color: var(--ref-brand);
  background: var(--ref-sand);
  border-radius: var(--radius-full);
  font-size: var(--text-lg);
}
.auth-sent-main { margin-top: var(--space-5); color: var(--ref-ink-soft); line-height: var(--leading-relaxed); }
.auth-sent-acc { color: var(--ref-ink); font-weight: 700; overflow-wrap: anywhere; }
.auth-sent-sub { margin-top: var(--space-2); color: var(--ref-muted); font-size: var(--text-xs); line-height: var(--leading-relaxed); }
.auth-sent-actions { display: flex; flex-direction: column; gap: var(--space-2); margin-top: var(--space-6); }
.auth-temp-pwd {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  margin-top: var(--space-4);
  flex-wrap: wrap;
}
.auth-temp-pwd code {
  padding: 6px 12px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: var(--text-lg);
  letter-spacing: 0.08em;
  color: var(--ref-ink);
  background: var(--ref-surface);
  border: 1px dashed var(--ref-line);
  border-radius: var(--radius-sm, 8px);
  user-select: all;
}
.auth-hint {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}
.auth-switch {
  padding: 0;
  border: none;
  background: none;
  color: var(--ref-brand);
  font: inherit;
  cursor: pointer;
  text-decoration: underline;
}
</style>
