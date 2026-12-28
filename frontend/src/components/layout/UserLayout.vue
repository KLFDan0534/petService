<template>
  <div class="user-layout" :class="{ 'is-dashboard': route.name === 'Dashboard' }">
    <header class="user-header">
      <div class="user-header-shell">
        <router-link to="/dashboard" class="user-logo" @click="closeMobileMenu">
          <span class="logo-mark" aria-hidden="true">栖</span>
          <span>栖屿宠护</span>
        </router-link>

        <nav
          id="user-navigation"
          class="user-nav"
          :class="{ 'is-open': mobileMenuOpen }"
          aria-label="用户导航"
          @click="closeMobileMenu"
        >
          <router-link to="/dashboard">首页</router-link>
          <router-link to="/services">预约服务</router-link>
          <router-link v-if="!isSupportOnly" to="/chat" class="nav-msg-link">
            消息
            <span v-if="chatUnread > 0" class="nav-unread-badge" :aria-label="`${chatUnread} 条未读消息`">{{ chatUnreadText }}</span>
          </router-link>
          <router-link v-if="!isSupportOnly" to="/ai">AI助手</router-link>
          <router-link v-if="authStore.isMerchant && !isSupportOnly" to="/merchant/keepers" class="nav-role-action">
            寄养员审核
          </router-link>
          <router-link v-if="authStore.isAdmin" to="/admin/dashboard" class="nav-role-action">管理后台</router-link>
          <router-link v-if="authStore.isCs && !authStore.isAdmin" to="/merchant/support/dashboard" class="nav-role-action">
            客服中心
          </router-link>
        </nav>

        <div class="user-header-right">
          <div class="header-controls">
            <ThemeToggle />
            <button
              class="header-menu-toggle"
              type="button"
              aria-controls="user-navigation"
              :aria-expanded="mobileMenuOpen"
              :aria-label="mobileMenuOpen ? '关闭导航菜单' : '打开导航菜单'"
              @click="mobileMenuOpen = !mobileMenuOpen"
            >
              <AppIcon aria-hidden="true"><Close v-if="mobileMenuOpen" /><Menu v-else /></AppIcon>
            </button>
          </div>

          <div class="user-header-end" :class="{ 'is-open': mobileMenuOpen }">
            <template v-if="authStore.isLoggedIn">
              <div
                class="ai-dropdown-wrapper"
                @mouseenter="openAiDropdown"
                @mouseleave="scheduleCloseAiDropdown"
                @focusin="openAiDropdown"
                @focusout="scheduleCloseAiDropdown"
              >
                <router-link to="/ai/chat" class="cs-ai-entry" aria-label="智能客服" title="智能客服">
                  <svg class="cs-ai-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <path d="M12 3v2" />
                    <circle cx="12" cy="2.5" r="1.2" />
                    <rect width="16" height="12" x="4" y="7" rx="2.5" />
                    <circle cx="9.5" cy="13" r="1" />
                    <circle cx="14.5" cy="13" r="1" />
                    <path d="M9 17h6" />
                  </svg>
                </router-link>
                <div v-if="aiDropdownOpen" class="ai-dropdown" @mouseenter="cancelCloseAiDropdown" @mouseleave="scheduleCloseAiDropdown">
                  <div class="ai-dropdown-header">
                    <span>历史对话</span>
                    <router-link to="/ai/chat" class="ai-dropdown-new" @click="aiDropdownOpen = false">新对话</router-link>
                  </div>
                  <div v-if="aiSessionsLoading" class="ai-dropdown-state">加载中…</div>
                  <div v-else-if="aiSessions.length" class="ai-dropdown-list">
                    <router-link
                      v-for="session in aiSessions.slice(0, 8)"
                      :key="session.session_id_wsh"
                      :to="{ path: '/ai/chat', query: { session: session.session_id_wsh } }"
                      class="ai-dropdown-item"
                      @click="aiDropdownOpen = false"
                    >
                      <span class="ai-dropdown-item-title">{{ session.first_message_wsh || '新对话' }}</span>
                      <span class="ai-dropdown-item-meta">{{ session.message_count_wsh }} 条消息</span>
                    </router-link>
                  </div>
                  <div v-else class="ai-dropdown-state">暂无历史对话</div>
                  <router-link to="/ai/chat" class="ai-dropdown-footer" @click="aiDropdownOpen = false">查看全部</router-link>
                </div>
              </div>

              <MessageIndicator @open="aiDropdownOpen = false" />
              <button class="user-avatar" type="button" aria-label="打开个人中心" @click="goProfile">
                <img v-if="avatarUrl" :src="avatarUrl" alt="个人头像" @error="avatarFailed">
                <span v-else aria-hidden="true">{{ userInitial }}</span>
              </button>
              <button class="header-logout" type="button" aria-label="退出登录" title="退出登录" @click="logout">
                <AppIcon aria-hidden="true"><SwitchButton /></AppIcon>
              </button>
            </template>

            <template v-else>
              <router-link to="/login" class="btn btn-sm btn-outline" @click="closeMobileMenu">登录</router-link>
              <router-link to="/register" class="btn btn-sm btn-primary" @click="closeMobileMenu">注册</router-link>
            </template>
          </div>
        </div>
      </div>
    </header>

    <main class="user-content">
      <slot />
    </main>

    <footer class="user-footer" aria-label="页脚">
      <div class="user-footer-shell">
        <div class="footer-brand">
          <div class="footer-logo">
            <span class="logo-mark" aria-hidden="true">栖</span>
            <span>栖屿宠护</span>
          </div>
          <p class="footer-tagline">为毛孩子提供安全、透明、可追踪的照护服务。</p>
        </div>

        <div class="footer-col">
          <h2 class="footer-heading">联系我们</h2>
          <ul class="footer-list">
            <li><AppIcon aria-hidden="true"><Message /></AppIcon> support@petboarding.com</li>
            <li><AppIcon aria-hidden="true"><Phone /></AppIcon> 400-000-0000</li>
            <li><AppIcon aria-hidden="true"><Clock /></AppIcon> 每日 9:00–21:00</li>
            <li><AppIcon aria-hidden="true"><Location /></AppIcon> 上海市浦东新区宠物大道 88 号</li>
          </ul>
        </div>

        <div class="footer-col">
          <h2 class="footer-heading">快捷入口</h2>
          <ul class="footer-list footer-links">
            <li><router-link to="/dashboard">首页</router-link></li>
            <li><router-link to="/services">预约服务</router-link></li>
            <li><router-link to="/merchants">附近商户</router-link></li>
            <li><router-link to="/orders">我的订单</router-link></li>
            <li><router-link to="/tickets">我的工单</router-link></li>
            <li><router-link to="/complaints">投诉</router-link></li>
          </ul>
        </div>
      </div>
      <div class="user-footer-bottom">© {{ currentYear }} 栖屿宠护 版权所有</div>
    </footer>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Clock, Close, Location, Menu, Message, Phone, SwitchButton } from '@element-plus/icons-vue'
import { useAvatar } from '@/composables/useAvatar'
import MessageIndicator from '@/components/common/MessageIndicator.vue'
import ThemeToggle from '@/components/common/ThemeToggle.vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { getAiChatSessions } from '@/api/ai'
import { getUnreadMessageCount } from '@/api/chat'

const authStore = useAuthStore()
const appStore = useAppStore()
const router = useRouter()
const route = computed(() => router.currentRoute?.value || {})
const mobileMenuOpen = ref(false)

const aiDropdownOpen = ref(false)
const aiSessions = ref([])
const aiSessionsLoading = ref(false)
let aiCloseTimer = null

let chatUnreadTimer = null
const chatUnread = computed(() => appStore.unread || 0)
const chatUnreadText = computed(() => (chatUnread.value > 99 ? '99+' : String(chatUnread.value)))

async function loadChatUnread() {
  if (document.hidden) return
  if (!authStore.isLoggedIn) {
    appStore.unread = 0
    return
  }
  try {
    const response = await getUnreadMessageCount()
    if (response.code === 200) appStore.unread = Number(response.data) || 0
  } catch {
    // A failed badge refresh must not block navigation.
  }
}

async function loadAiSessions() {
  if (aiSessions.value.length > 0 || aiSessionsLoading.value) return
  aiSessionsLoading.value = true
  try {
    const response = await getAiChatSessions()
    if (response.code === 200) aiSessions.value = response.data || []
  } catch {
    // History is optional; the chat entry remains usable.
  } finally {
    aiSessionsLoading.value = false
  }
}

function openAiDropdown() {
  if (aiCloseTimer) {
    clearTimeout(aiCloseTimer)
    aiCloseTimer = null
  }
  aiDropdownOpen.value = true
  loadAiSessions()
}

function scheduleCloseAiDropdown() {
  aiCloseTimer = window.setTimeout(() => {
    aiDropdownOpen.value = false
  }, 100)
}

function cancelCloseAiDropdown() {
  if (aiCloseTimer) {
    clearTimeout(aiCloseTimer)
    aiCloseTimer = null
  }
}

onMounted(() => {
  loadChatUnread()
  document.addEventListener('visibilitychange', loadChatUnread)
  chatUnreadTimer = window.setInterval(loadChatUnread, 60000)
})

onBeforeUnmount(() => {
  document.removeEventListener('visibilitychange', loadChatUnread)
  if (chatUnreadTimer) window.clearInterval(chatUnreadTimer)
  if (aiCloseTimer) window.clearTimeout(aiCloseTimer)
})

const currentYear = new Date().getFullYear()
const { avatarUrl, avatarFailed } = useAvatar(() => authStore.user?.avatar_wsh || '')
const userInitial = computed(() => (authStore.user?.nickname_wsh || authStore.user?.username_wsh || '?').slice(0, 1))
const isSupportOnly = computed(() => (
  authStore.isCs
  && !authStore.isAdmin
  && !authStore.isMerchant
  && !authStore.isOwner
  && !authStore.hasRole('KEEPER')
))

function closeMobileMenu() {
  mobileMenuOpen.value = false
}

function goProfile() {
  closeMobileMenu()
  router.push('/profile')
}

function logout() {
  window.$modal.open('提示', '确定要退出登录吗？', async () => {
    closeMobileMenu()
    await authStore.logout()
    router.push('/login')
  })
}

watch(
  () => route.value.fullPath,
  () => closeMobileMenu(),
)
</script>

<style scoped>
.user-layout {
  display: flex;
  min-height: 100vh;
  flex-direction: column;
  background: var(--ref-canvas);
}

.user-header {
  position: sticky;
  top: 0;
  z-index: var(--z-sticky);
  width: 100%;
  background: var(--ref-canvas);
  border-bottom: 1px solid var(--ref-line);
}

.user-header-shell {
  display: grid;
  width: min(100%, var(--layout-wide));
  min-height: var(--header-height);
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  align-items: center;
  gap: var(--space-6);
  margin-inline: auto;
  padding-inline: var(--content-gutter);
}

.user-logo {
  display: inline-flex;
  align-items: center;
  grid-column: 1;
  gap: var(--space-2);
  justify-self: start;
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-section);
  font-weight: 400;
  white-space: nowrap;
}

.user-logo:hover {
  color: var(--ref-ink);
}

.logo-mark {
  display: grid;
  width: 36px;
  height: 36px;
  place-items: center;
  color: var(--ref-ink);
  background: var(--ref-surface);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble-sm);
  font-family: var(--ref-font-display);
  font-size: var(--text-sm);
}

.user-nav {
  display: flex;
  min-width: 0;
  grid-column: 2;
  align-items: center;
  justify-content: center;
  gap: var(--space-1);
}

/* 界面9 NavLink：44 高、wobble-sm、选中 sun 色块 + 墨色描边 + 粗体 + 深字 */
.user-nav a {
  display: inline-flex;
  min-height: var(--control-height);
  align-items: center;
  gap: var(--space-1);
  padding: 0 var(--space-3);
  color: var(--ref-ink-soft);
  border: 2px solid transparent;
  border-radius: var(--radius-wobble-sm);
  font-size: var(--text-body);
  font-weight: 700;
  white-space: nowrap;
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast),
    border-color var(--transition-fast);
}

.user-nav a:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

.user-nav a.router-link-active:not(.nav-role-action) {
  color: var(--on-tint);
  background: var(--tint-sun);
  border-color: var(--ink-outline);
  font-weight: 700;
}

.user-nav a.nav-role-action {
  color: var(--ref-brand-deep);
  border-color: var(--ink-outline);
}

.user-nav a.nav-role-action:hover,
.user-nav a.nav-role-action.router-link-active {
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border-color: var(--ink-outline);
}

.nav-unread-badge {
  display: inline-grid;
  min-width: 18px;
  height: 18px;
  padding: 0 var(--space-1);
  place-items: center;
  color: #FFFFFF;
  background: var(--ref-danger);
  border-radius: var(--radius-full);
  font-size: 10px;
  line-height: 1;
}

.user-header-right,
.header-controls,
.user-header-end {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.user-header-right {
  grid-column: 3;
  justify-self: end;
}

.user-header-end {
  justify-content: flex-end;
}

.header-menu-toggle {
  display: none;
  width: var(--control-height);
  height: var(--control-height);
  place-items: center;
  color: var(--ref-ink);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
}

.header-menu-toggle:hover {
  color: var(--ref-brand-deep);
  border-color: var(--ref-brand);
}

.user-avatar {
  display: grid;
  width: var(--control-height);
  height: var(--control-height);
  flex: 0 0 var(--control-height);
  place-items: center;
  overflow: hidden;
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border: 1px solid var(--ref-brand);
  border-radius: var(--radius-control);
  font-size: var(--text-sm);
  font-weight: 700;
}

.user-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.header-logout,
.cs-ai-entry {
  display: grid;
  width: var(--control-height);
  height: var(--control-height);
  place-items: center;
  color: var(--ref-ink-soft);
  background: transparent;
  border: 0;
  border-radius: var(--radius-control);
}

.header-logout:hover,
.cs-ai-entry:hover {
  color: var(--ref-brand-deep);
  background: var(--ref-cream);
}

.cs-ai-icon {
  width: 20px;
  height: 20px;
}

.ai-dropdown-wrapper {
  position: relative;
}

.ai-dropdown {
  position: absolute;
  top: calc(100% + var(--space-2));
  right: 0;
  z-index: var(--z-dropdown);
  width: 300px;
  padding: var(--space-3);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-lg);
}

.ai-dropdown-header,
.ai-dropdown-footer,
.ai-dropdown-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
}

.ai-dropdown-header {
  padding: var(--space-1) var(--space-2) var(--space-3);
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.ai-dropdown-new,
.ai-dropdown-footer {
  color: var(--ref-brand-deep);
  font-size: var(--text-xs);
}

.ai-dropdown-list {
  display: grid;
  gap: var(--space-1);
  max-height: 280px;
  overflow-y: auto;
}

.ai-dropdown-item {
  align-items: flex-start;
  padding: var(--space-2);
  color: var(--ref-ink);
  border-radius: var(--radius-inline);
}

.ai-dropdown-item:hover {
  background: var(--ref-cream);
}

.ai-dropdown-item-title {
  min-width: 0;
  flex: 1;
  overflow: hidden;
  font-size: var(--text-xs);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ai-dropdown-item-meta,
.ai-dropdown-state {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  white-space: nowrap;
}

.ai-dropdown-state {
  padding: var(--space-4) var(--space-2);
  text-align: center;
}

.ai-dropdown-footer {
  justify-content: flex-end;
  margin-top: var(--space-2);
  padding: var(--space-2) var(--space-2) 0;
  border-top: 1px solid var(--ref-line);
}

.user-content {
  width: min(100%, var(--layout-max));
  flex: 1;
  margin-inline: auto;
  padding: var(--space-6) var(--content-gutter);
}

.user-footer {
  margin-top: var(--space-12);
  background: var(--ref-canvas);
  border-top: 1px solid var(--ref-line);
}

.user-footer-shell {
  display: grid;
  width: min(100%, var(--layout-max));
  grid-template-columns: 1.1fr 1fr 0.8fr;
  gap: var(--space-8);
  margin-inline: auto;
  padding: var(--space-10) var(--content-gutter) var(--space-6);
}

.footer-logo {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 700;
}

.footer-tagline {
  max-width: 36ch;
  margin-top: var(--space-3);
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.footer-heading {
  margin-bottom: var(--space-3);
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 700;
}

.footer-list {
  display: grid;
  gap: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  list-style: none;
}

.footer-list li {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
}

.footer-list .el-icon {
  flex: 0 0 auto;
  margin-top: 2px;
  color: var(--ref-brand-deep);
}

.footer-links a {
  color: var(--ref-muted);
}

.footer-links a:hover {
  color: var(--ref-brand-deep);
}

.user-footer-bottom {
  padding: var(--space-3) var(--content-gutter);
  color: var(--ref-muted);
  border-top: 1px solid var(--ref-line);
  font-size: var(--text-xs);
  text-align: center;
}

@media (max-width: 960px) {
  .user-header-shell {
    grid-template-columns: minmax(0, 1fr) auto;
  }

  .user-nav {
    display: none;
    grid-column: 1 / -1;
    align-items: stretch;
    flex-direction: column;
    padding-bottom: var(--space-3);
  }

  .user-nav.is-open {
    display: flex;
  }

  .user-nav a {
    justify-content: space-between;
  }

  .user-header-right {
    grid-column: 2;
  }

  .header-menu-toggle {
    display: grid;
  }

  .user-header-end {
    display: none;
    grid-column: 1 / -1;
    width: 100%;
    justify-content: flex-start;
    padding-bottom: var(--space-3);
  }

  .user-header-end.is-open {
    display: flex;
  }

  .user-footer-shell {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
