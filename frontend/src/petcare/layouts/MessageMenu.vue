<template>
  <div class="relative" @mouseenter="openMenu" @mouseleave="scheduleClose">
    <button
      type="button"
      aria-label="消息通知"
      title="消息通知"
      :aria-expanded="open"
      aria-haspopup="true"
      class="relative grid size-control shrink-0 place-items-center rounded-full border-2 border-transparent text-ink transition-colors duration-150 ease-out hover:bg-sunken"
      @click="goAll"
    >
      <MailIcon :size="20" :stroke-width="2.5" aria-hidden="true" />
      <span
        v-if="unreadCount > 0"
        class="absolute -right-0.5 -top-0.5 grid min-w-4 place-items-center rounded-full bg-danger px-1 text-[10px] font-bold leading-4 text-on-action"
        :aria-label="`${unreadCount} 条未读`"
      >{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
    </button>

    <div
      v-if="open"
      class="wobble absolute right-0 top-full z-menu mt-2 w-80 overflow-hidden border-2 border-outline bg-surface shadow-float"
      @mouseenter="cancelClose"
      @mouseleave="scheduleClose"
    >
      <div class="flex items-center justify-between border-b-2 border-line px-4 py-3">
        <span class="font-bold">最新消息</span>
        <button
          v-if="unreadCount > 0"
          type="button"
          class="text-note font-bold text-action hover:underline"
          @click="notificationStore.markAllAsRead()"
        >全部已读</button>
      </div>
      <div v-if="loading" class="px-4 py-4 text-center text-note text-ink-3">加载中…</div>
      <div v-else-if="notifications.length" class="max-h-80 overflow-y-auto">
        <AppLink
          v-for="n in notifications.slice(0, 8)"
          :key="n.id_wsh"
          :href="itemTarget(n)"
          class="flex flex-col gap-1 border-b-2 border-line px-4 py-2 last:border-b-0 hover:bg-sunken"
          @click="handleItemClick(n)"
        >
          <span class="flex items-center gap-2">
            <span class="min-w-0 flex-1 truncate text-note" :class="{ 'font-bold': n.group_unread_wsh > 0 }">
              {{ n.title_wsh || '通知' }}
            </span>
            <span
              v-if="n.group_unread_wsh > 0"
              class="shrink-0 rounded-full bg-danger px-1.5 text-[10px] font-bold text-on-action"
              :aria-label="`${n.group_unread_wsh} 条未读`"
            >{{ n.group_unread_wsh > 99 ? '99+' : n.group_unread_wsh }}</span>
          </span>
          <span v-if="n.content_wsh" class="truncate text-[12px] text-ink-3">{{ n.content_wsh }}</span>
          <span class="text-[11px] text-ink-3">{{ formatTime(n.created_at_wsh) }}</span>
        </AppLink>
      </div>
      <div v-else class="px-4 py-4 text-center text-note text-ink-3">暂无新消息</div>
      <AppLink
        href="/notifications"
        class="block border-t-2 border-line bg-sunken px-4 py-2.5 text-center text-note font-bold text-action"
        @click="open = false"
      >查看全部 →</AppLink>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { MailIcon } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { useNotificationStore } from '@/stores/notification'
import { resolveNotificationTarget } from '@/utils/notificationLink'
import AppLink from '../ui/AppLink.vue'

const router = useRouter()
const authStore = useAuthStore()
const notificationStore = useNotificationStore()
const unreadCount = computed(() => notificationStore.unreadCount)
const notifications = computed(() => notificationStore.notifications)

const open = ref(false)
const loading = ref(false)
let closeTimer = null

async function loadNotifications() {
  if (notificationStore.notificationsLoaded) return
  loading.value = true
  await notificationStore.fetchNotifications()
  loading.value = false
}

function openMenu() {
  if (closeTimer) { clearTimeout(closeTimer); closeTimer = null }
  open.value = true
  loadNotifications()
}

function scheduleClose() {
  closeTimer = setTimeout(() => { open.value = false }, 120)
}

function cancelClose() {
  if (closeTimer) { clearTimeout(closeTimer); closeTimer = null }
}

function itemTarget(n) {
  return resolveNotificationTarget(n, authStore.user?.roles_wsh) || '/notifications'
}

function handleItemClick(n) {
  open.value = false
  notificationStore.markGroupAsRead(n)
}

function goAll() {
  open.value = false
  router.push('/notifications')
}

function formatTime(value) {
  if (!value) return ''
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return ''
  const diff = Date.now() - d.getTime()
  const MIN = 60 * 1000
  const HOUR = 60 * MIN
  const DAY = 24 * HOUR
  if (diff < MIN) return '刚刚'
  if (diff < HOUR) return `${Math.floor(diff / MIN)} 分钟前`
  if (diff < DAY) return `${Math.floor(diff / HOUR)} 小时前`
  if (diff < 7 * DAY) return `${Math.floor(diff / DAY)} 天前`
  const pad = (v) => String(v).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

onBeforeUnmount(() => {
  if (closeTimer) { clearTimeout(closeTimer); closeTimer = null }
})
</script>
