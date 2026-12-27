<template>
  <AuthLayout>
    <header class="auth-head">
      <h1 class="auth-title">欢迎回来</h1>
      <p class="auth-lede">登录后可以查看订单进度、照护日报，以及管理宠物档案。</p>
    </header>

    <!-- 服务端错误（非字段校验） -->
    <div v-if="formError" class="auth-alert auth-alert-error" role="alert">{{ formError }}</div>

    <!-- 表单 -->
    <form class="auth-form" novalidate @submit.prevent="handleLogin">
      <div class="auth-field">
        <label class="auth-label" for="login-username">用户名<span class="auth-req">*</span></label>
        <input
          id="login-username"
          v-model="username_wsh"
          class="auth-input"
          :class="{ 'auth-input-error': errors.username }"
          type="text"
          autocomplete="username"
          autofocus
          placeholder="手机号或用户名"
          :aria-invalid="!!errors.username"
        >
        <p v-if="errors.username" class="auth-error">{{ errors.username }}</p>
      </div>

      <div class="auth-field">
        <label class="auth-label" for="login-password">密码<span class="auth-req">*</span></label>
        <input
          id="login-password"
          v-model="password_wsh"
          class="auth-input"
          :class="{ 'auth-input-error': errors.password }"
          type="password"
          autocomplete="current-password"
          placeholder="请输入登录密码"
          aria-invalid="false"
        >
        <p v-if="errors.password" class="auth-error">{{ errors.password }}</p>
      </div>

      <div class="auth-forgot">
        <router-link to="/forget-password" class="auth-link-sm">忘记密码？</router-link>
      </div>

      <!-- 人机验证（Cloudflare Turnstile）：由 useTurnstile 渲染，成功后把 token 一起提交给后端 -->
      <div class="auth-turnstile">
        <div ref="turnstileRef" class="auth-turnstile-slot"></div>
        <p v-if="turnstileUnavailable" class="auth-turnstile-hint">
          人机验证加载失败，请检查网络或代理后刷新页面重试
        </p>
      </div>

      <button type="submit" class="btn btn-primary btn-lg" :disabled="loading">{{ loading ? '登录中…' : '登录' }}</button>
    </form>

    <p class="auth-note">登录即表示你同意《服务协议》与《隐私政策》。账号仅用于订单与照护记录，不会用于营销推送。</p>

    <!-- 页脚 -->
    <div class="auth-foot">
      <span>还没有账号？</span>
      <router-link to="/register" class="auth-link">注册新账号</router-link>
    </div>

    <!-- 游客访问 -->
    <div class="auth-guest">
      <router-link to="/dashboard" class="text-link">
        <span class="tl-text">以游客身份访问</span>
        <span class="tl-arrow">→</span>
      </router-link>
    </div>
  </AuthLayout>
</template>

<script setup>
import AuthLayout from '@/components/layout/AuthLayout.vue'
import { reactive, ref } from 'vue'
import { useTurnstile } from '@/composables/useTurnstile'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { addDynamicRoutes } from '@/router'
import { safeRedirect } from '@/utils/safeRedirect'
import { login } from '@/api/auth'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const username_wsh = ref('')
const password_wsh = ref('')
const errors = reactive({ username: '', password: '' })
const formError = ref('')
const loading = ref(false)

// 人机验证：widget 渲染成功后会拿到一次性 token，随登录请求一起提交
// 若 Cloudflare 脚本加载失败（断网/代理未开），unavailable 为 true，页面给出提示
const turnstileRef = ref(null)
const {
  token: turnstileToken,
  unavailable: turnstileUnavailable,
  reset: resetTurnstile,
} = useTurnstile(turnstileRef)

async function handleLogin() {
  if (loading.value) return
  // 逐字段校验
  const next = { username: '', password: '' }
  if (!username_wsh.value.trim()) next.username = '请输入用户名'
  if (password_wsh.value.length < 6) next.password = '密码至少 6 位'
  errors.username = next.username
  errors.password = next.password
  formError.value = ''
  if (next.username || next.password) return

  loading.value = true
  try {
    const r = await login({
      username_wsh: username_wsh.value.trim(),
      password_wsh: password_wsh.value,
      turnstileToken: turnstileToken.value || undefined,
    })
    if (r.code === 200) {
      authStore.setAuth(r.data)
      addDynamicRoutes(r.data.roles_wsh || [])
      const redirect = safeRedirect(route.query.redirect) || '/dashboard'
      router.push(redirect)
    } else {
      errors.password = r.msg || r.message || '用户名或密码不正确'
      resetTurnstile()
    }
  } catch (e) {
    formError.value = e.response?.data?.message || '登录服务暂时无法连接，请稍后重试'
    resetTurnstile()
  } finally {
    loading.value = false
  }
}
</script>

<style scoped src="@/assets/css/auth.css"></style>
<style scoped>
.auth-forgot { display: flex; justify-content: flex-end; }
.auth-link-sm { color: var(--ref-muted); font-size: var(--text-sm); }
.auth-link-sm:hover { color: var(--ref-brand); }

.auth-note { margin-top: var(--space-5); color: var(--ref-muted); font-size: var(--text-xs); line-height: var(--leading-relaxed); }

.auth-guest { margin-top: var(--space-5); }
.text-link {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}
.text-link:hover { color: var(--ref-brand); }
.tl-text { padding-bottom: 2px; border-bottom: 1px solid var(--ref-line); }
.text-link:hover .tl-text { border-color: var(--ref-brand); }

.auth-turnstile { display: grid; gap: var(--space-2); }
.auth-turnstile-slot:empty { display: none; }
.auth-turnstile-hint {
  color: var(--ref-brand-deep);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}
</style>
