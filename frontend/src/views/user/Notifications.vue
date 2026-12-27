<template>
  <div class="page-shell notifications-page">
    <PageHeader
      title="站内通知"
      description="照护日报、订单进度与平台公告都会推送到这里。"
    >
      <button
        v-if="unreadCount > 0"
        type="button"
        class="btn btn-primary"
        :disabled="markAllSubmitting"
        @click="markAllRead"
      >
        {{ markAllSubmitting ? '处理中…' : '全部标为已读' }}
      </button>
    </PageHeader>

    <div class="stat-grid notification-stats" aria-label="通知概览">
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : notifications.length }}</p>
        <p class="stat-label">全部通知</p>
      </div>
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : unreadCount }}</p>
        <p class="stat-label">未读通知</p>
      </div>
    </div>

    <section aria-labelledby="notification-list-title">
      <div class="section-heading">
        <h2 id="notification-list-title">消息列表</h2>
        <span class="muted">点击通知查看完整内容</span>
      </div>

      <div v-if="loading" class="loading" role="status">
        <LoadingSpinner />
        <span>正在加载通知</span>
      </div>

      <EmptyState
        v-else-if="notifications.length === 0"
        icon="信"
        title="暂无通知"
        description="下单后，照护日报与订单进度提醒会出现在这里。"
      >
        <router-link to="/services" class="btn btn-outline">浏览照护服务</router-link>
      </EmptyState>

      <ul v-else class="card notification-list">
        <li v-for="notification in notifications" :key="notification.id_wsh">
          <button
            type="button"
            class="notification-row"
            :class="{ 'is-unread': !notification.is_read_wsh }"
            @click="openDetail(notification)"
          >
            <span class="unread-dot" :class="{ 'is-visible': !notification.is_read_wsh }" aria-hidden="true" />
            <span class="notification-main">
              <span class="notification-title-row">
                <strong :class="{ 'is-read': notification.is_read_wsh }">
                  {{ notification.title_wsh || '通知' }}
                </strong>
                <span :class="['badge', typeBadge(notification.type_wsh)]">
                  {{ typeLabel(notification.type_wsh) }}
                </span>
                <span v-if="!notification.is_read_wsh" class="unread-label">未读</span>
              </span>
              <span v-if="notification.content_wsh" class="notification-summary">
                {{ notification.content_wsh }}
              </span>
            </span>
            <time class="notification-time" :datetime="notification.created_at_wsh || undefined">
              {{ formatTime(notification.created_at_wsh) }}
            </time>
          </button>
        </li>
      </ul>
    </section>

    <AppDialog
      :visible="Boolean(detailNotice)"
      :title="detailNotice?.title_wsh || '通知详情'"
      size="wide"
      @close="closeDetail"
    >
      <template v-if="detailNotice">
        <div class="detail-meta">
          <span :class="['badge', typeBadge(detailNotice.type_wsh)]">
            {{ typeLabel(detailNotice.type_wsh) }}
          </span>
          <time :datetime="detailNotice.created_at_wsh || undefined">
            {{ formatTime(detailNotice.created_at_wsh) }}
          </time>
        </div>
        <p class="detail-content">{{ detailNotice.content_wsh || '暂无内容' }}</p>
      </template>

      <template #footer>
        <button type="button" class="btn btn-primary" @click="closeDetail">我知道了</button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useNotificationStore } from '@/stores/notification'
import AppDialog from '@/components/common/AppDialog.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import PageHeader from '@/components/common/PageHeader.vue'

const notificationStore = useNotificationStore()
const loading = ref(true)
const markAllSubmitting = ref(false)
const detailNotice = ref(null)

const notifications = computed(() => notificationStore.notifications)
const unreadCount = computed(() => notificationStore.unreadCount)

onMounted(async () => {
  try {
    await notificationStore.fetchNotifications()
  } finally {
    loading.value = false
  }
})

onUnmounted(() => {
  notificationStore.stopPolling()
})

function openDetail(notification) {
  if (!notification.is_read_wsh) {
    notificationStore.markAsRead(notification.id_wsh)
  }
  detailNotice.value = notification
}

function closeDetail() {
  detailNotice.value = null
}

async function markAllRead() {
  if (markAllSubmitting.value) return
  markAllSubmitting.value = true
  try {
    await notificationStore.markAllAsRead()
  } finally {
    markAllSubmitting.value = false
  }
}

function typeLabel(type) {
  return {
    system: '系统',
    order: '订单',
    notice: '公告',
    complaint: '投诉',
    ticket: '工单',
    chat: '客服',
    order_fulfillment: '服务进度',
    order_feedback: '订单评价',
  }[type] || type || '通知'
}

function typeBadge(type) {
  if (type === 'order' || type === 'order_fulfillment' || type === 'order_feedback') return 'badge-info'
  if (type === 'complaint' || type === 'ticket') return 'badge-warning'
  if (type === 'chat') return 'badge-primary'
  return 'badge-secondary'
}

function formatTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString('zh-CN')
}
</script>

<style scoped>
.notifications-page {
  padding: var(--space-4) 0 var(--space-12);
}

.notification-stats {
  max-width: 520px;
  margin-bottom: var(--space-6);
}

.section-heading {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-3);
}

.section-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 700;
}

.muted {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.notification-list {
  padding: 0;
  overflow: hidden;
}

.notification-list li + li {
  border-top: 1px solid var(--ref-line);
}

.notification-row {
  display: flex;
  width: 100%;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-4);
  color: inherit;
  background: var(--ref-surface);
  border: 0;
  text-align: left;
  transition: background-color var(--transition-fast);
}

.notification-row:hover {
  background: var(--ref-cream);
}

.notification-row.is-unread {
  background: color-mix(in srgb, var(--ref-cream) 58%, var(--ref-surface));
}

.unread-dot {
  width: 8px;
  height: 8px;
  flex: 0 0 8px;
  margin-top: 6px;
  background: var(--ref-line);
  border-radius: var(--radius-full);
}

.unread-dot.is-visible {
  background: var(--ref-brand);
}

.notification-main {
  display: grid;
  flex: 1;
  gap: var(--space-2);
  min-width: 0;
}

.notification-title-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
}

.notification-title-row strong {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.notification-title-row strong.is-read {
  color: var(--ref-ink-soft);
  font-weight: 500;
}

.unread-label {
  color: var(--ref-brand-deep);
  font-size: var(--text-xs);
  font-weight: 600;
}

.notification-summary {
  display: -webkit-box;
  overflow: hidden;
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.notification-time {
  flex: 0 0 auto;
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.detail-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.detail-content {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  white-space: pre-line;
  overflow-wrap: anywhere;
}

@media (max-width: 640px) {
  .notification-time {
    display: none;
  }
}
</style>
