<template>
  <AuthLayout>
    <header class="auth-head">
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
        <router-link to="/login" class="btn btn-primary">返回登录</router-link>
        <button type="button" class="btn btn-outline" @click="resetForm">换一个账号</button>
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

      <button type="submit" class="btn btn-primary btn-lg" :disabled="loading">{{ loading ? '发送中…' : '发送重置链接' }}</button>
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
  if (loading.value) return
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
</style>
