<template>
  <div class="page-shell notifications-page">
    <PageHeader
      title="站内通知"
      description="照护日报、订单进度与平台公告都会推送到这里。"
    >
      <button type="button" class="btn btn-outline" @click="goBack">返回</button>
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

    <section aria-labelledby="notification-list-title">
      <div class="section-heading">
        <h2 id="notification-list-title">消息列表</h2>
        <span class="muted">点击通知查看详情，订单、退款、投诉等会直接打开对应页面</span>
      </div>

      <div
        v-if="!loading && notifications.length"
        class="notification-categories"
        role="tablist"
        aria-label="通知分类"
      >
        <button
          v-for="tab in categoryTabs"
          :key="tab.key"
          type="button"
          role="tab"
          :aria-selected="activeCategory === tab.key"
          class="btn btn-sm category-tab"
          :class="activeCategory === tab.key ? 'btn-primary' : 'btn-secondary'"
          @click="selectCategory(tab.key)"
        >
          {{ tab.label }}
          <span v-if="tab.unread > 0" class="category-unread" :aria-label="`${tab.unread} 条未读`">
            {{ tab.unread > 99 ? '99+' : tab.unread }}
          </span>
        </button>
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

      <EmptyState
        v-else-if="filteredNotifications.length === 0"
        icon="信"
        title="该分类下暂无通知"
        description="换一个分类看看其他消息。"
      >
        <button type="button" class="btn btn-outline" @click="selectCategory('all')">查看全部通知</button>
      </EmptyState>

      <ul v-else class="card notification-list">
        <li v-for="notification in pagedNotifications" :key="notification.id_wsh">
          <button
            type="button"
            class="notification-row"
            :class="{ 'is-unread': notification.group_unread_wsh > 0 }"
            @click="openDetail(notification)"
          >
            <span class="unread-dot" :class="{ 'is-visible': notification.group_unread_wsh > 0 }" aria-hidden="true" />
            <span class="notification-main">
              <span class="notification-title-row">
                <strong :class="{ 'is-read': notification.group_unread_wsh === 0 }">
                  {{ notification.title_wsh || '通知' }}
                </strong>
                <span :class="['badge', typeBadge(notification.type_wsh)]">
                  {{ typeLabel(notification.type_wsh) }}
                </span>
                <span v-if="notification.group_unread_wsh > 0" class="unread-count" :aria-label="`${notification.group_unread_wsh} 条未读`">
                  {{ notification.group_unread_wsh > 99 ? '99+' : notification.group_unread_wsh }}
                </span>
                <span v-else-if="notification.group_count_wsh > 1" class="group-count">
                  共 {{ notification.group_count_wsh }} 条
                </span>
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
      <PaginationBar
        :page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="pageSizes"
        label="通知列表分页"
        @update:page="setPage"
        @update:page-size="setPageSize"
      />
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
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useNotificationStore } from '@/stores/notification'
import { NOTIFICATION_CATEGORIES, notificationCategoryKey } from '@/utils/notificationCategory'
import { resolveNotificationTarget } from '@/utils/notificationLink'
import AppDialog from '@/components/common/AppDialog.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

const router = useRouter()
const authStore = useAuthStore()
const notificationStore = useNotificationStore()
const loading = ref(true)
const markAllSubmitting = ref(false)
const detailNotice = ref(null)
const activeCategory = ref('all')

const notifications = computed(() => notificationStore.notifications)
const filteredNotifications = computed(() => activeCategory.value === 'all'
  ? notifications.value
  : notifications.value.filter((item) => notificationCategoryKey(item.type_wsh) === activeCategory.value))
const categoryTabs = computed(() => {
  const unreadByCategory = new Map()
  for (const item of notifications.value) {
    const key = notificationCategoryKey(item.type_wsh)
    unreadByCategory.set(key, (unreadByCategory.get(key) || 0) + Number(item.group_unread_wsh || 0))
  }
  return NOTIFICATION_CATEGORIES
    .filter((category) => category.key === 'all' || unreadByCategory.has(category.key))
    .map((category) => ({
      ...category,
      unread: category.key === 'all'
        ? notifications.value.reduce((sum, item) => sum + Number(item.group_unread_wsh || 0), 0)
        : (unreadByCategory.get(category.key) || 0),
    }))
})
const { currentPage, pageSize, pageSizes, total, paged: pagedNotifications, setPage, setPageSize } = usePagination(filteredNotifications)
const unreadCount = computed(() => notificationStore.unreadCount)
// 聚合后一行代表一组通知，总数按每组的条数累加

watch(categoryTabs, (tabs) => {
  if (activeCategory.value !== 'all' && !tabs.some((tab) => tab.key === activeCategory.value)) {
    activeCategory.value = 'all'
    setPage(1)
  }
})

function selectCategory(key) {
  activeCategory.value = key
  setPage(1)
}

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
  // 点开就把这一组（同来源会话的全部未读）标已读
  notificationStore.markGroupAsRead(notification)
  // 有明确业务页面的通知直接跳转；没有对应页面的仍弹窗展示详情
  const target = resolveNotificationTarget(notification, authStore.user?.roles_wsh)
  if (target) {
    router.push(target)
    return
  }
  detailNotice.value = notification
}

function closeDetail() {
  detailNotice.value = null
}

function goBack() {
  if (window.history.length > 1) router.back()
  else router.push('/dashboard')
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
    chat: '聊天',
    order_fulfillment: '服务进度',
    care_record: '照护动态',
    order_feedback: '订单评价',
    ai_report: 'AI 报告',
    refund: '退款',
    refund_result: '退款结果',
    refund_admin: '退款审核',
    review: '审核结果',
    settlement: '结算',
    wallet: '钱包',
    service_comment: '评价',
    report: '举报',
    report_admin: '举报审核',
    order_paid: '新订单',
    coupon: '优惠券',
    membership: '会员',
  }[type] || type || '通知'
}

function typeBadge(type) {
  if (type === 'order' || type === 'order_fulfillment' || type === 'order_feedback'
    || type === 'order_paid' || type === 'care_record' || type === 'refund_result') return 'badge-info'
  if (type === 'complaint' || type === 'ticket' || type === 'refund' || type === 'refund_admin'
    || type === 'report' || type === 'report_admin') return 'badge-warning'
  if (type === 'review' || type === 'settlement' || type === 'wallet' || type === 'service_comment'
    || type === 'coupon' || type === 'membership') return 'badge-info'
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

.notification-categories {
  display: flex;
  gap: var(--space-2);
  margin-bottom: var(--space-4);
  padding-bottom: var(--space-1);
  overflow-x: auto;
  scrollbar-width: none;
}

.notification-categories::-webkit-scrollbar {
  display: none;
}

.category-tab {
  display: inline-flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 6px;
}

.category-unread {
  display: inline-grid;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  place-items: center;
  border-radius: var(--radius-full);
  background: var(--ref-danger, #e5484d);
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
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

.unread-count {
  display: inline-grid;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  place-items: center;
  border-radius: var(--radius-full);
  background: var(--ref-danger, #e5484d);
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.group-count {
  color: var(--ref-muted);
  font-size: var(--text-xs);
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
