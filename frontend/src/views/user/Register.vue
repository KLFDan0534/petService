<template>
  <AuthLayout>
    <header class="auth-head">
      <p class="auth-eyebrow">创建账号</p>
      <h1 class="auth-title">开始为它安排照护</h1>
      <p class="auth-lede">注册后即可建立宠物档案、预约寄养，并实时查看照护日报。</p>
    </header>

    <!-- 服务端错误（非字段校验） -->
    <div v-if="formError" class="auth-alert auth-alert-error" role="alert">{{ formError }}</div>

    <!-- form -->
    <form class="auth-form" novalidate @submit.prevent="handleRegister">
    <!--用户名-->
      <div class="auth-grid">
        <div class="auth-field">
          <label class="auth-label" for="reg-username">用户名<span class="auth-req">*</span></label>
          <input
            id="reg-username"
            v-model.trim="form.username_wsh"
            class="auth-input"
            :class="{ 'auth-input-error': errors.username }"
            type="text"
            autocomplete="username"
            autofocus
            maxlength="20"
            placeholder="用于登录"
          >
          <p v-if="errors.username" class="auth-error">{{ errors.username }}</p>
        </div>


        <div class="auth-field">
          <label class="auth-label" for="reg-nickname">昵称<span class="auth-req">*</span></label>
          <input
            id="reg-nickname"
            v-model.trim="form.nickname_wsh"
            class="auth-input"
            :class="{ 'auth-input-error': errors.nickname }"
            type="text"
            maxlength="20"
            placeholder="照护师会这样称呼你"
          >
          <p v-if="errors.nickname" class="auth-error">{{ errors.nickname }}</p>
        </div>
      </div>

      <div class="auth-field">
        <label class="auth-label" for="reg-phone">手机号<span class="auth-req">*</span></label>
        <input
          id="reg-phone"
          :value="form.phone_wsh"
          @input="form.phone_wsh = $event.target.value.replace(/\D/g, '')"
          class="auth-input"
          :class="{ 'auth-input-error': errors.phone }"
          type="tel"
          inputmode="numeric"
          maxlength="11"
          autocomplete="tel"
          placeholder="用于接收订单与照护提醒"
        >
        <p v-if="errors.phone" class="auth-error">{{ errors.phone }}</p>
      </div>

      <div class="auth-field">
        <div class="auth-captcha-row">
          <div class="auth-captcha-input">
            <label class="auth-label" for="reg-captcha">短信验证码<span class="auth-req">*</span></label>
            <input
              id="reg-captcha"
              :value="form.captcha_wsh"
              @input="form.captcha_wsh = $event.target.value.replace(/\s/g, '')"
              class="auth-input"
              :class="{ 'auth-input-error': errors.captcha }"
              type="text"
              inputmode="numeric"
              maxlength="6"
              placeholder="6 位数字"
            >
          </div>
          <button
            type="button"
            class="auth-send"
            :disabled="captchaSending || captchaCountdown > 0"
            @click="sendCaptcha"
          >
            {{ captchaCountdown > 0 ? `${captchaCountdown} 秒后重发` : (captchaSending ? '发送中…' : '获取验证码') }}
          </button>
        </div>
        <p v-if="errors.captcha" class="auth-error">{{ errors.captcha }}</p>
        <p v-else-if="captchaHint" class="auth-hint">{{ captchaHint }}</p>
      </div>



      <div class="auth-grid">
        <div class="auth-field">
          <label class="auth-label" for="reg-password">设置密码<span class="auth-req">*</span></label>
          <input
            id="reg-password"
            v-model="form.password_wsh"
            class="auth-input"
            :class="{ 'auth-input-error': errors.password }"
            type="password"
            autocomplete="new-password"
            placeholder="至少 6 位"
          >
          <p v-if="errors.password" class="auth-error">{{ errors.password }}</p>
        </div>

        <div class="auth-field">
          <label class="auth-label" for="reg-confirm">确认密码<span class="auth-req">*</span></label>
          <input
            id="reg-confirm"
            v-model="confirm_wsh"
            class="auth-input"
            :class="{ 'auth-input-error': errors.confirm }"
            type="password"
            autocomplete="new-password"
            placeholder="再输入一次"
          >
          <p v-if="errors.confirm" class="auth-error">{{ errors.confirm }}</p>
        </div>

      </div>

      <button type="submit" class="cta cta-dark cta-lg" :disabled="loading">
        {{ loading ? '注册中…' : '注册并登录' }}
        <span class="cta-arrow" aria-hidden="true">→</span>
      </button>
    </form>

    <!-- footer -->
    <div class="auth-foot">
      <span>已经有账号？</span>
      <router-link to="/login" class="auth-link">直接登录</router-link>
    </div>
  </AuthLayout>
</template>

<script setup>
import AuthLayout from '@/components/layout/AuthLayout.vue'
import { computed, onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { addDynamicRoutes } from '@/router'
import { register, requestRegisterCaptcha } from '@/api/auth'

const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const captchaSending = ref(false)
const captchaCountdown = ref(0)
const captchaHint = ref('')
const formError = ref('')
const confirm_wsh = ref('')
const countdownTimer = ref(null)

const form = reactive({
  username_wsh: '',
  nickname_wsh: '',
  phone_wsh: '',
  captcha_wsh: '',
  password_wsh: '',
})

const errors = reactive({
  username: '', nickname: '', phone: '', captcha: '', password: '', confirm: '',
})

// 发送验证码前校验手机号
const canSendCaptcha = computed(() => /^1\d{10}$/.test(String(form.phone_wsh || '').trim()))

function startCountdown(seconds = 60) {
  captchaCountdown.value = seconds
  if (countdownTimer.value) clearInterval(countdownTimer.value)
  countdownTimer.value = setInterval(() => {
    captchaCountdown.value -= 1
    if (captchaCountdown.value <= 0) {
      clearInterval(countdownTimer.value)
      countdownTimer.value = null
    }
  }, 1000)
}

async function sendCaptcha() {
  formError.value = ''
  if (!canSendCaptcha.value) {
    errors.phone = '请填写 11 位手机号后再获取验证码'
    return
  }
  errors.phone = ''
  captchaSending.value = true
  try {
    const r = await requestRegisterCaptcha({ phone_wsh: form.phone_wsh })
    if (r.code === 200 && r.data?.captcha_wsh) {
      captchaHint.value = `模拟验证码：${r.data.captcha_wsh}，有效期 ${r.data.expires_in_seconds_wsh || 300} 秒`
      startCountdown(60)
    } else {
      formError.value = r.message || r.msg || '验证码发送失败'
    }
  } catch (e) {
    formError.value = e.response?.data?.message || '验证码服务暂时无法连接，请稍后重试'
  } finally {
    captchaSending.value = false
  }
}

function validate() {
  const next = { username: '', nickname: '', phone: '', captcha: '', password: '', confirm: '' }
  if (form.username_wsh.trim().length < 3) next.username = '用户名至少 3 位'
  if (!form.nickname_wsh.trim()) next.nickname = '请填写昵称'
  if (!/^1\d{10}$/.test(form.phone_wsh)) next.phone = '请填写 11 位手机号'
  if (form.captcha_wsh.trim().length < 4) next.captcha = '请填写收到的验证码'
  if (form.password_wsh.length < 6) next.password = '密码至少 6 位'
  if (confirm_wsh.value !== form.password_wsh) next.confirm = '两次输入的密码不一致'
  Object.assign(errors, next)
  return Boolean(next.username || next.nickname || next.phone || next.captcha || next.password || next.confirm)
}

async function handleRegister() {
  formError.value = ''
  if (validate()) return

  loading.value = true
  try {
    const r = await register({
      username_wsh: form.username_wsh.trim(),
      nickname_wsh: form.nickname_wsh.trim(),
      phone_wsh: form.phone_wsh,
      captcha_wsh: form.captcha_wsh.trim(),
      password_wsh: form.password_wsh,
    })
    if (r.code === 200) {
      authStore.setAuth(r.data)
      addDynamicRoutes(r.data.roles_wsh || [])
      router.push('/dashboard')
    } else {
      formError.value = r.message || r.msg || '注册失败，请检查填写内容'
    }
  } catch (e) {
    formError.value = e.response?.data?.message || '注册服务暂时无法连接，请稍后重试'
  } finally {
    loading.value = false
  }
}

onUnmounted(() => {
  if (countdownTimer.value) clearInterval(countdownTimer.value)
})
</script>

<style scoped src="@/assets/css/auth.css"></style>
<style scoped>
.auth-grid { display: grid; grid-template-columns: 1fr; gap: 20px; }
.auth-hint {
  margin: 0; font-size: 11px; line-height: 1.7; color: var(--ref-muted);
}

/* 验证码行 */
.auth-captcha-row { display: flex; align-items: flex-end; gap: 12px; }
.auth-captcha-input { flex: 1; min-width: 0; display: grid; gap: 8px; }
.auth-send {
  height: var(--control-height); padding: 0 16px; border-radius: var(--r-btn);
  border: 1px solid var(--ref-line); background: var(--ref-surface);
  color: var(--ref-ink-soft); font-size: 13px; font-weight: 500; cursor: pointer;
  white-space: nowrap; transition: border-color 0.15s, color 0.15s, background 0.15s;
}
.auth-send:hover:not(:disabled) { border-color: color-mix(in srgb, var(--ref-ink) 30%, transparent); color: var(--ref-ink); }
.auth-send:disabled { opacity: 0.5; cursor: not-allowed; }

@media (min-width: 900px) {
  .auth-grid { grid-template-columns: 1fr 1fr; }
}
</style>
