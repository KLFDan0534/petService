<template>
  <div id="app-root">
    <!-- workbench 页面（照护师工作台）自带 Linear 工作台外壳，不再套用户端顶栏 -->
    <UserLayout v-if="route.meta?.layout === 'user' && !route.meta?.workbench">
      <router-view v-slot="{ Component }">
        <keep-alive :include="keepAliveNames">
          <component :is="Component" />
        </keep-alive>
      </router-view>
    </UserLayout>
    <AdminLayout v-else-if="route.meta?.layout === 'admin'">
      <router-view />
    </AdminLayout>
    <MerchantLayout v-else-if="route.meta?.layout === 'merchant'">
      <router-view />
    </MerchantLayout>
    <router-view v-else />

    <div class="toast-container">
      <div
        v-for="toast in appStore.toasts"
        :key="toast.id"
        :class="['toast', `toast-${toast.type}`]"
      >
        {{ toast.message }}
      </div>
    </div>

    <AppDialog :visible="showModal" :width="500" :title="modalTitle" @close="closeModal">
      <div class="modal-content">{{ modalContent }}</div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" type="button" @click="closeModal">取消</button>
        <button v-if="modalConfirm" class="btn btn-primary btn-sm" type="button" @click="onModalConfirm">确认</button>
      </template>
    </AppDialog>

    <PopupNotice />
    <BackToTop />
    <!-- 语音操作助手：localStorage.voice_agent_enabled = '0' 可即时隐藏入口（不发版撤回） -->
    <VoiceAgent v-if="voiceEnabled" />
    <LoginPromptDialog :visible="appStore.showLoginPrompt" @close="appStore.closeLoginPrompt()" />

    <!-- 客服新消息右上角提醒 -->
    <transition name="cs-notice-fade">
      <button
        v-if="authStore.isCs && csChatStore.incomingNotice"
        class="cs-incoming-notice"
        type="button"
        @click="onCsNoticeClick"
      >
        <span class="cs-incoming-notice__title">新消息</span>
        <span class="cs-incoming-notice__name"><strong>{{ csChatStore.incomingNotice.name }}</strong></span>
        <span class="cs-incoming-notice__preview">{{ csChatStore.incomingNotice.preview }}</span>
      </button>
    </transition>
  </div>
</template>

<script setup>
import { computed, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useAppStore } from '@/stores/app'
import { useNotificationStore } from '@/stores/notification'
import { useAuthStore } from '@/stores/auth'
import { useCsChatStore } from '@/stores/csChat'
import { useRouter } from 'vue-router'
import UserLayout from '@/components/layout/UserLayout.vue'
import AdminLayout from '@/components/layout/AdminLayout.vue'
import MerchantLayout from '@/components/layout/MerchantLayout.vue'
import PopupNotice from '@/components/common/PopupNotice.vue'
import BackToTop from '@/components/common/BackToTop.vue'
import LoginPromptDialog from '@/components/common/LoginPromptDialog.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import VoiceAgent from '@/components/ai/VoiceAgent.vue'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const authStore = useAuthStore()
const notificationStore = useNotificationStore()
const csChatStore = useCsChatStore()

watch(
  () => authStore.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) {
      notificationStore.startPolling(30000)
      return
    }
    notificationStore.stopPolling()
    notificationStore.reset()
  },
  { immediate: true },
)

watch(
  () => authStore.isLoggedIn && authStore.isCs,
  (canReceive) => {
    if (canReceive) csChatStore.connect()
    else csChatStore.disconnect()
  },
  { immediate: true },
)

onUnmounted(() => {
  notificationStore.stopPolling()
  csChatStore.disconnect()
})

const keepAliveNames = computed(() => {
  // Reading the current path makes the list refresh after dynamic routes are injected.
  void route.fullPath
  return router.getRoutes()
    .filter((item) => item.meta?.keepAlive && item.name)
    .map((item) => item.name)
})

// 语音助手入口开关：默认显示，本地置 '0' 可立即隐藏（回退用）
const voiceEnabled = typeof localStorage === 'undefined' || localStorage.getItem('voice_agent_enabled') !== '0'

const showModal = ref(false)
const modalTitle = ref('')
const modalContent = ref('')
const modalConfirm = ref(null)

function openModal(title, content, onConfirm) {
  modalTitle.value = title
  modalContent.value = content
  modalConfirm.value = onConfirm || null
  showModal.value = true
}

function closeModal() {
  showModal.value = false
  modalTitle.value = ''
  modalContent.value = ''
  modalConfirm.value = null
}

function onModalConfirm() {
  if (modalConfirm.value) modalConfirm.value()
  closeModal()
}

window.$modal = { open: openModal, close: closeModal }
window.$toast = (msg, type) => appStore.addToast(msg, type)

// 点击客服新消息浮窗：跳转到聊天界面并定位到对应会话
function onCsNoticeClick() {
  const notice = csChatStore.incomingNotice
  if (!notice) return
  csChatStore.dismissNotice()
  if (notice.type === 'thread') {
    router.push({
      path: '/merchant/support/chat',
      query: notice.threadKey
        ? { bizType: notice.threadKey.split('-')[0], bizId: notice.threadKey.split('-')[1], name: notice.name }
        : undefined,
    })
  } else {
    router.push({ path: '/merchant/support/chat', query: { userId: notice.userId, orderId: notice.orderId, name: notice.name } })
  }
}
</script>

<style>
/* 客服新消息右上角浮窗（全局） */
.cs-incoming-notice {
  position: fixed;
  top: var(--space-4);
  right: var(--space-4);
  z-index: var(--z-toast);
  display: grid;
  gap: var(--space-1);
  min-width: 240px;
  max-width: min(360px, calc(100vw - 32px));
  padding: var(--space-3) var(--space-4);
  text-align: left;
  color: var(--ref-ink);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-lg);
  cursor: pointer;
  font-family: inherit;
}
.cs-incoming-notice:hover {
  background: var(--ref-cream);
}
.cs-incoming-notice__title {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--text-xs);
  font-weight: 600;
  color: var(--ref-brand-deep);
}
.cs-incoming-notice__name {
  font-size: var(--text-sm);
  color: var(--ref-ink);
}
.cs-incoming-notice__preview {
  font-size: var(--text-xs);
  color: var(--ref-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.cs-notice-fade-enter-active,
.cs-notice-fade-leave-active {
  transition: opacity var(--transition-normal), transform var(--transition-normal);
}
.cs-notice-fade-enter-from,
.cs-notice-fade-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
