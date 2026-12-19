<template>
  <AuthLayout>
    <header class="auth-head">
      <p class="auth-eyebrow">重置密码</p>
      <h1 class="auth-title">{{ sent ? '重置链接已发送' : '找回密码' }}</h1>
      <p class="auth-lede">
        {{ sent ? '请查收邮件或短信中的重置链接，链接 30 分钟内有效。' : '填写注册时使用的邮箱或手机号，我们会发送一条重置链接。' }}
      </p>
    </header>

    <!-- 服务端错误（非字段校验） -->
    <div v-if="formError" class="auth-alert auth-alert-error" role="alert">{{ formError }}</div>

    <!-- sent state -->
    <div v-if="sent" class="auth-sent">
      <span class="auth-sent-icon" aria-hidden="true">✉</span>
      <p class="auth-sent-main">已向 <b class="auth-sent-acc">{{ account }}</b> 发送重置链接。</p>
      <p class="auth-sent-sub">没有收到？请检查垃圾邮件，或稍后再试一次。</p>
      <div class="auth-sent-actions">
        <router-link to="/login" class="cta cta-outline">返回登录</router-link>
        <button type="button" class="cta cta-ghost" @click="resetForm">换一个账号</button>
      </div>
    </div>

    <!-- form -->
    <form v-else class="auth-form" novalidate @submit.prevent="handleReset">
      <div class="auth-field">
        <label class="auth-label" for="fp-account">邮箱或手机号<span class="auth-req">*</span></label>
        <input
          id="fp-account"
          v-model="account"
          class="auth-input"
          :class="{ 'auth-input-error': error }"
          type="text"
          autofocus
          placeholder="注册时使用的邮箱或手机号"
        >
        <p v-if="error" class="auth-error">{{ error }}</p>
      </div>

      <button type="submit" class="cta cta-dark cta-lg" :disabled="loading">
        {{ loading ? '发送中…' : '发送重置链接' }}
        <span class="cta-arrow" aria-hidden="true">→</span>
      </button>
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

const account = ref('')
const error = ref('')
const formError = ref('')
const sent = ref(false)
const loading = ref(false)

function resetForm() {
  sent.value = false
  error.value = ''
  formError.value = ''
  account.value = ''
}

async function handleReset() {
  error.value = ''
  formError.value = ''
  if (!account.value.trim()) {
    error.value = '请输入注册时使用的邮箱或手机号'
    return
  }

  loading.value = true
  try {
    const r = await forgotPassword({ email_wsh: account.value.trim() })
    if (r.code === 200) {
      sent.value = true
    } else {
      formError.value = r.message || r.msg || '发送失败，请确认账号是否正确'
    }
  } catch (e) {
    formError.value = e.response?.data?.message || '重置服务暂时无法连接，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped src="@/assets/css/auth.css"></style>
<style scoped>
.cta-outline { background: var(--ref-surface); color: var(--ref-ink); border-color: var(--ref-line); }
.cta-outline:hover { border-color: color-mix(in srgb, var(--ref-ink) 35%, transparent); }
.cta-ghost { background: transparent; color: var(--ref-ink-soft); }
.cta-ghost:hover { color: var(--ref-brand); background: transparent; }
.auth-sent {
  margin-top: 30px; padding: 32px 26px;
  border: 1px solid var(--ref-line); border-radius: var(--r-card);
  background: var(--ref-surface); text-align: center;
}
.auth-sent-icon {
  display: flex; align-items: center; justify-content: center;
  width: 48px; height: var(--control-height-lg); margin: 0 auto; border-radius: 50%;
  background: var(--ref-sand); color: var(--ref-brand); font-size: 18px;
}
.auth-sent-main { margin: 20px 0 0; font-size: 13.5px; line-height: 1.7; color: var(--ref-ink-soft); }
.auth-sent-acc { color: var(--ref-ink); font-weight: 500; word-break: break-all; }
.auth-sent-sub { margin: 8px 0 0; font-size: 11px; line-height: 1.7; color: var(--ref-muted); }
.auth-sent-actions { margin-top: 24px; display: flex; flex-direction: column; gap: 10px; }
</style>
