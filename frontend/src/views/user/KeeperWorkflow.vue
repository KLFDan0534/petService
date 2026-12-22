<template>
  <div class="kw-page">
    <div class="kw-shell">
      <!-- ═══ Breadcrumb ═══ -->
      <nav class="kw-crumb" aria-label="面包屑">
        <router-link to="/dashboard" class="kw-crumb-link">首页</router-link>
        <span class="kw-crumb-sep" aria-hidden="true">›</span>
        <router-link to="/profile" class="kw-crumb-link">个人中心</router-link>
        <span class="kw-crumb-sep" aria-hidden="true">›</span>
        <span class="kw-crumb-here">照护师工作台</span>
      </nav>

      <!-- ═══ 紧凑标题：标题 + 身份行（门店 · 姓名 + 接单状态 + 打卡） ═══ -->
      <header class="kw-head">
        <h1 class="kw-title">照护师工作台</h1>
        <div class="kw-identity">
          <span class="kw-identity-text">{{ identityText }}</span>
          <span
            v-if="keeperInfo"
            :class="['badge', 'kw-status-pill', getStatusBadge(KeeperOnlineStatus, keeperInfo.status_wsh)]"
          >{{ getStatusLabel(KeeperOnlineStatus, keeperInfo.status_wsh) }}</span>
          <button
            v-if="keeperInfo?.id_wsh"
            type="button"
            class="kw-att-btn"
            :title="attendanceButtonText"
            @click="attendanceVisible = true"
          >{{ attendanceButtonText }}</button>
        </div>
      </header>

      <!-- 未入驻：只保留申请入口，不在这里做资质表单 -->
      <div v-if="!keeperInfo" class="kw-card kw-onboard">
        <p class="kw-card-label">还没有照护师档案</p>
        <p class="kw-onboard-text">提交资质与从业信息，通过门店审核后就能在这里接单。</p>
        <router-link to="/keeper-apply" class="cta cta-primary">去申请成为照护师</router-link>
      </div>

      <div v-else class="kw-layout">
        <nav class="kw-nav" aria-label="工作台导航">
          <button
            v-for="section in sections"
            :key="section.key"
            type="button"
            :class="['kw-nav-item', currentNav === section.key ? 'is-active' : '']"
            :aria-current="currentNav === section.key ? 'page' : undefined"
            @click="activeSection = section.key"
          >
            <span>{{ section.label }}</span>
            <span v-if="section.count" class="kw-nav-count">{{ section.count }}</span>
          </button>
        </nav>

        <div class="kw-main">
          <!-- 可抢订单 -->
          <section
            v-if="activeSection === 'pool'"
            class="kw-block kw-block--pool"
            aria-labelledby="kw-pool-title"
            :aria-busy="!!poolLoading"
          >
            <header class="kw-block-head">
              <div>
                <div class="kw-pool-title">
                  <h2 id="kw-pool-title" class="kw-block-title">可抢订单</h2>
                  <button type="button" class="btn btn-sm btn-outline kw-refresh" aria-label="刷新可抢订单"
                    :disabled="!!poolLoading" @click="loadPoolOrders()">
                    <Refresh aria-hidden="true" width="16" height="16" />{{ poolLoading === 'refresh' ? '刷新中…' : '刷新' }}
                  </button>
                </div>
                <p v-if="poolOrders.length" class="kw-block-desc">按下单时间从早到晚排列，30 分钟无人接单后系统会尝试自动派单。</p>
              </div>
            </header>

            <p v-if="poolError" class="kw-empty-inline" role="alert">{{ poolError }}</p>
            <KeeperOrdersTab
              v-if="!poolError || poolOrders.length"
              subTab="pool"
              :poolOrders="poolOrders"
              :loading="!!poolLoading && !poolOrders.length"
              :processingOrderNo="processingOrderNo"
              :now-ms="nowMs"
              @claim="claimOrder"
            />

            <div v-if="poolHasMore" class="kw-load-more">
              <button
                class="btn btn-sm btn-outline"
                type="button"
                :disabled="!!poolLoading"
                @click="loadPoolOrders(true)"
              >
                {{ poolLoading === 'more' ? '加载中…' : '加载更多可抢订单' }}
              </button>
            </div>
          </section>

          <header v-else class="kw-block-head">
            <div>
              <h2 id="kw-mine-title" class="kw-block-title">我的订单</h2>
              <p v-if="keeperInfo.completed_orders_wsh != null" class="kw-block-desc">
                累计完成 {{ keeperInfo.completed_orders_wsh }} 单 · 订单实付 ¥{{ Number(keeperInfo.completed_amount_wsh).toFixed(2) }}（不代表个人结算收入）
              </p>
            </div>
            <div class="kw-seg" role="group" aria-label="我的订单视图">
              <button type="button" class="kw-seg-btn" :aria-pressed="activeSection === 'orders'" @click="activeSection = 'orders'">订单列表</button>
              <button type="button" class="kw-seg-btn" :aria-pressed="activeSection === 'workspace'" @click="openWorkspace()">订单工作区</button>
            </div>
          </header>

          <section v-if="activeSection === 'orders'" class="kw-block kw-block--mine"
            aria-labelledby="kw-mine-title" :aria-busy="myStatusLoading">
            <div class="kw-status-tabs" role="tablist" aria-label="我的订单状态分类">
              <button
                v-for="tab in ORDER_STATUS_TABS"
                :key="tab.key || 'all'"
                type="button"
                role="tab"
                :data-status="tab.key"
                :aria-selected="activeOrderStatus === tab.key"
                :class="['kw-status-tab', activeOrderStatus === tab.key ? 'is-active' : '']"
                @click="selectOrderStatus(tab.key)"
              >{{ tab.label }}</button>
            </div>

            <!-- 分类请求期间只给一行固定高度提示：列表保持上一份结果，不会闪空态也不会跳高度 -->
            <p class="kw-status-hint" :class="{ 'is-busy': myStatusLoading }" role="status" aria-live="polite">
              <span v-if="myStatusLoading">正在筛选订单…</span>
            </p>

            <KeeperOrdersTab
              subTab="active"
              :activeOrders="myOrders"
              :receiving="receiving"
              :startUploading="startUploading"
              :processingOrderNo="processingOrderNo"
              :modalKey="orderModalKey"
              :now-ms="nowMs"
              @reject="rejectOrder"
              @receive="handleReceive"
              @start="handleStart"
              @checkout="handleCheckout"
            >
              <template #order-extra="{ order }">
                <template v-if="order.id_wsh && workspaceGroup(order)">
                  <button type="button" class="btn btn-sm btn-outline" @click="openWorkspace(order, 'chat')">
                    联系主人
                    <span v-if="unreadCount(order)" class="kw-unread-badge" :aria-label="`${unreadCount(order)} 条未读消息`">{{ unreadBadgeText(order) }}</span>
                  </button>
                  <button type="button" class="btn btn-sm btn-outline" @click="openWorkspace(order, 'daily')">照护动态</button>
                </template>
              </template>
            </KeeperOrdersTab>

            <div v-if="myHasMore" class="kw-load-more">
              <button
                class="btn btn-sm btn-outline"
                type="button"
                :disabled="myLoadingMore || myStatusLoading"
                @click="loadMoreMyOrders"
              >
                {{ myLoadingMore ? '加载中…' : '加载更多订单' }}
              </button>
            </div>
          </section>

          <!-- 订单工作区：订单摘要列表 + 同一订单内的对话/动态切换 -->
          <section
            v-else-if="activeSection === 'workspace'"
            class="kw-block kw-block--workspace"
            aria-label="订单工作区"
          >
            <div class="kw-workspace" :class="{ 'has-selection': selectedOrder }">
              <div class="kw-ws-list" :aria-busy="workspaceStatusLoading ? 'true' : 'false'">
                <div class="kw-status-tabs" role="tablist" aria-label="工作区订单状态分类">
                  <button
                    v-for="tab in WORKSPACE_STATUS_TABS"
                    :key="tab.key"
                    type="button"
                    role="tab"
                    :data-status="tab.key"
                    :aria-selected="activeWorkspaceStatus === tab.key"
                    :class="['kw-status-tab', activeWorkspaceStatus === tab.key ? 'is-active' : '']"
                    @click="loadWorkspaceOrders(tab.key)"
                  >{{ tab.label }}</button>
                </div>

                <!-- 等待新分类时保留上一份列表与右侧详情，只多一行固定高度提示 -->
                <p class="kw-status-hint" :class="{ 'is-busy': workspaceStatusLoading }" role="status" aria-live="polite">
                  <span v-if="workspaceStatusLoading">正在筛选订单…</span>
                </p>

                <p v-if="!workspaceStatusLoading && sortedWorkspaceOrders.length === 0" class="kw-empty-inline">当前分类暂无订单</p>
                <button
                  v-for="order in sortedWorkspaceOrders"
                  :key="order.id_wsh"
                  type="button"
                  :data-order-id="order.id_wsh"
                  :class="['kw-ws-card', selectedOrderId === String(order.id_wsh) ? 'is-active' : '']"
                  @click="selectedOrderId !== String(order.id_wsh) && selectOrder(order)"
                >
                  <span class="kw-ws-card-head">
                    <span class="kw-order-pick-no">{{ order.order_no_wsh }}</span>
                    <span class="kw-ws-card-tags">
                      <span
                        v-if="unreadCount(order) > 0"
                        class="kw-unread-badge"
                        :aria-label="`${unreadCount(order)} 条未读消息`"
                      >{{ unreadBadgeText(order) }}</span>
                      <span class="kw-order-pick-status">{{ orderStatusLabel(order) }}</span>
                    </span>
                  </span>
                  <span class="kw-order-pick-name">{{ orderTitle(order) }}</span>
                  <span class="kw-order-pick-sub">{{ orderPeriod(order) }}</span>
                  <span class="kw-ws-summary">
                    <span class="kw-ws-summary-row">最近消息：<b>{{ chatSummaryText(order) }}</b></span>
                    <span class="kw-ws-summary-row">动态进度：<b>{{ dailySummaryText(order) }}</b></span>
                  </span>
                </button>

                <div v-if="workspaceHasMore" class="kw-load-more">
                  <button
                    class="btn btn-sm btn-outline"
                    type="button"
                    :disabled="workspaceLoadingMore || workspaceStatusLoading"
                    @click="loadMoreWorkspaceOrders"
                  >
                    {{ workspaceLoadingMore ? '加载中…' : '加载更多订单' }}
                  </button>
                </div>
              </div>

              <div ref="detailPanel" class="kw-ws-detail" tabindex="-1">
                <template v-if="selectedOrder">
                  <header class="kw-ws-detail-head">
                    <div>
                      <h3 class="kw-ws-detail-title">{{ orderTitle(selectedOrder) }}</h3>
                      <p class="kw-ws-detail-no">{{ selectedOrder.order_no_wsh }}</p>
                      <p class="kw-ws-detail-sub">
                        {{ orderStatusLabel(selectedOrder) }} · {{ orderPeriod(selectedOrder) }}
                      </p>
                    </div>
                    <button type="button" class="kw-ws-back" @click="clearSelectedOrder">返回选单</button>
                  </header>

                  <div class="kw-seg" role="tablist" aria-label="订单详情切换">
                    <button
                      type="button"
                      role="tab"
                      data-detail-tab="chat"
                      :aria-selected="detailTab === 'chat'"
                      :class="['kw-seg-btn', detailTab === 'chat' ? 'is-active' : '']"
                      @click="detailTab = 'chat'"
                    >对话 <span v-if="unreadCount(selectedOrder)" class="kw-unread-badge">{{ unreadBadgeText(selectedOrder) }}</span></button>
                    <button
                      type="button"
                      role="tab"
                      data-detail-tab="daily"
                      :aria-selected="detailTab === 'daily'"
                      :class="['kw-seg-btn', detailTab === 'daily' ? 'is-active' : '']"
                      @click="detailTab = 'daily'"
                    >照护动态</button>
                    <button type="button" role="tab" data-detail-tab="anomaly"
                      :aria-selected="detailTab === 'anomaly'" :class="['kw-seg-btn', { 'is-active': detailTab === 'anomaly' }]"
                      @click="detailTab = 'anomaly'">异常上报</button>
                  </div>

                  <div v-if="detailTab === 'chat'" class="kw-chat">
                    <div ref="chatBox" class="kw-chat-box" role="log" aria-label="订单对话">
                      <div v-if="conversation.length === 0" class="kw-chat-empty"><ChatDotRound width="28" aria-hidden="true" />还没有消息，和主人打个招呼吧。</div>
                      <div
                        v-for="message in conversation"
                        :key="message.id_wsh"
                        :class="['kw-msg-row', message.from_user_id_wsh != null && String(message.from_user_id_wsh) === String(authStore.user?.id_wsh) ? 'is-me' : '']"
                      >
                        <div class="kw-msg">
                          <img v-if="message.file_url_wsh" class="kw-msg-photo" :src="normalizeMediaUrl(message.file_url_wsh)" alt="聊天图片">
                          <p v-if="message.content_wsh" class="kw-msg-text">{{ message.content_wsh }}</p>
                        </div>
                        <time v-if="message.created_at_wsh" class="kw-msg-time">{{ formatDateTime(message.created_at_wsh, { format: 'compact' }) }}</time>
                      </div>
                    </div>

                    <div class="kw-chat-input">
                      <textarea
                        v-model="chatText"
                        data-testid="chat-input"
                        class="kw-input"
                        rows="2"
                        aria-label="消息内容"
                        placeholder="和主人沟通…"
                        @keydown.enter="handleChatKeydown"
                      ></textarea>
                      <div class="kw-chat-sendbar">
                        <span class="kw-chat-hint">Enter 发送 · Shift+Enter 换行</span>
                        <button type="button" data-testid="chat-send" class="cta cta-primary" :disabled="chatSending || !chatText.trim()" @click="sendMessage">
                          <Position width="16" aria-hidden="true" />{{ chatSending ? '发送中…' : '发送' }}
                        </button>
                      </div>
                    </div>
                  </div>

                  <KeeperDailyTab
                    v-else
                    :key="selectedOrderId + detailTab"
                    :anomaly="detailTab === 'anomaly'"
                    order-locked
                    :can-write="['received', 'in_progress'].includes(selectedOrder.status_wsh)"
                    :orderId="selectedOrderId"
                    :myOrders="workspaceOrders"
                    :dailyStatus="dailyStatus"
                    :careRecords="careRecords"
                    :recordUploading="recordUploading"
                    :submitKey="recordSubmitKey"
                    @upload-timeline="submitRecord"
                    @refresh="refreshSelectedOrderData"
                  />
                </template>
                <p v-else class="kw-empty-inline">选择订单后，可在这里联系主人或查看照护动态。</p>
              </div>
            </div>
          </section>
        </div>
      </div>
    </div>

    <!-- 考勤只保留紧凑入口，点开才加载面板 -->
    <AppDialog
      :visible="attendanceVisible"
      size="md"
      title="今日考勤"
      description="上班与下班打卡会记录到所属门店。"
      @close="attendanceVisible = false"
    >
      <KeeperAttendancePanel v-if="keeperInfo?.id_wsh" @status-change="handleAttendanceStatusChange" />
    </AppDialog>
  </div>
</template>

<script setup>
import { normalizeMediaUrl } from '@/utils/media'
import { ChatDotRound, Position, Refresh } from '@element-plus/icons-vue'
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { getMyKeeperInfo } from '@/api/keeper'
import { getCurrentAttendance } from '@/api/attendance'
import {
  scrollPoolOrders,
  scrollKeeperOrders,
  claimOrder as claimOrderApi,
  rejectOrder as rejectOrderApi,
  markReceived,
  startService,
  completeOrder,
  getTimeline,
  getDailyStatus,
  uploadTimeline,
  getConversation,
  sendMessage as sendMessageApi,
  markConversationRead,
} from '@/api/order'
import { getUnreadMessages } from '@/api/chat'
import { OrderStatus, KeeperOnlineStatus, getStatusBadge, getStatusLabel } from '@/constants/statusMaps'
import AppDialog from '@/components/common/AppDialog.vue'
import KeeperAttendancePanel from '@/components/keeper/KeeperAttendancePanel.vue'
import KeeperOrdersTab from '@/components/keeper/KeeperOrdersTab.vue'
import KeeperDailyTab from '@/components/keeper/KeeperDailyTab.vue'
import { formatDateTime } from '@/utils/format'

const props = defineProps({ startOnAnomaly: Boolean })
const authStore = useAuthStore()
const appStore = useAppStore()

const detailPanel = ref(null)
// 待分配订单池：已支付但还没有负责人的订单，看护者可主动抢
const poolOrders = ref([])
// 待分配池的 SSE 连接：新单入池 / 被接走时实时刷新，不用手动刷新页面
let orderEventSource = null
let poolRefreshTimer = null
let sseReconnectTimer = null
let sseReconnectAttempts = 0
let sseClosedByAuth = false
// 最多重连 5 次（2s/4s/8s/16s/30s），超过就停下，避免 token 失效后无限 401
const SSE_MAX_RECONNECT_ATTEMPTS = 5
const myOrders = ref([])
// 订单工作区独立的一份列表：与「我的订单」各自分类、各自游标，互不覆盖
const workspaceOrders = ref([])
const keeperInfo = ref(null)
const selectedOrderId = ref('')
const detailTab = ref(props.startOnAnomaly ? 'anomaly' : 'chat')
const careRecords = ref([])
const dailyStatus = ref(null)
const conversation = ref([])
const chatText = ref('')
const chatSending = ref(false)
const chatBox = ref(null)
// 当前这条「还没下班」的考勤记录，决定页头按钮是上班还是下班打卡
const currentAttendance = ref(null)
// 对话摘要 / 每日上传进度都按订单 id 缓存：进入视图即可预览，点选时直接复用，不重复请求
const chatSummaryCache = ref({})
const chatSummaryLoading = ref({})
const dailyStatusCache = ref({})
// 每笔订单的未读消息：{ [orderId]: { count, at, text } }。
// 一次 /api/chat/unread 拿全量未读再按 order_id 聚合，比逐单拉会话省几十个请求；
// 新消息由 chat-events 事件流实时累加，红点与「顶到最前」都靠它。
const unreadByOrder = ref({})
// 视图首屏最多预取 8 笔订单的摘要，避免一次性打满接口
const SUMMARY_PREFETCH_LIMIT = 8
const recordUploading = ref(false)
const processingOrderNo = ref('')
const receiving = ref(false)
const startUploading = ref(false)
const orderModalKey = ref(0)
const recordSubmitKey = ref(0)
const nowMs = ref(Date.now())
let countdownTimer = null

// 单内容区：一次只渲染一个分区，默认「可抢订单」
const activeSection = ref('pool')
const attendanceVisible = ref(false)

// 「我的订单」与「订单工作区」各自维护状态分类：两处 tab 互不影响。
// 只暴露服务端能过滤的真实状态 key；后端 /orders/keeper/scroll 的 status 支持单值或逗号多值，
// 这里用单值，切换即按该分类重新取第一页。
const ORDER_STATUS_TABS = [
  { key: '', label: '全部' },
  { key: 'confirmed', label: '待接收' },
  { key: 'received', label: '已接收' },
  { key: 'in_progress', label: '服务中' },
  { key: 'completed', label: '已完成' },
  { key: 'refunded', label: '已退款' },
]
// 工作区分类：按「服务中 → 待接收 → 已接收 → 其他」推进，已完成与已退款合并成「其他」。
// 「其他」用逗号多值下推到服务端 status，前端不做本地筛选，否则只筛到已加载的一页。
const WORKSPACE_STATUS_TABS = [
  { key: 'in_progress', label: '服务中' },
  { key: 'confirmed', label: '待接收' },
  { key: 'received', label: '已接收' },
  { key: 'completed,refunded', label: '其他' },
]
const activeOrderStatus = ref('')
const activeWorkspaceStatus = ref('in_progress')

// 工作区选中的订单始终来自工作区当前分类的第一页/已加载页，分类切换后不在列表里就自动取消选中
const selectedOrder = computed(() => workspaceOrders.value.find(
  order => String(order.id_wsh) === selectedOrderId.value,
) || null)

// 状态推进顺序：服务中(0) → 待接收(1) → 已接收(2) → 其他(3)
const WORKSPACE_STATUS_RANK = { in_progress: 0, confirmed: 1, received: 2 }

function workspaceStatusRank(order) {
  const rank = WORKSPACE_STATUS_RANK[order?.status_wsh]
  return rank === undefined ? 3 : rank
}

function unreadOf(order) {
  return unreadByOrder.value[String(order?.id_wsh ?? '')] || null
}

function unreadCount(order) {
  return unreadOf(order)?.count || 0
}

function unreadBadgeText(order) {
  const count = unreadCount(order)
  return count > 99 ? '99+' : String(count)
}

/**
 * 工作区列表排序（第一性原理：先看谁在等我，再看单子走到哪一步）：
 * 1. 有未读消息的订单置顶，未读越新越靠前 —— 对方刚发来消息，这笔就该第一个被看到；
 * 2. 其余按状态推进顺序：服务中 → 待接收 → 已接收 → 其他；
 * 3. 同一优先级保持服务端游标顺序（created_at 倒序），Array.sort 稳定，不会打乱分页结果。
 */
const sortedWorkspaceOrders = computed(() => [...workspaceOrders.value].sort((left, right) => {
  const leftUnread = unreadCount(left)
  const rightUnread = unreadCount(right)
  if ((leftUnread > 0) !== (rightUnread > 0)) return leftUnread > 0 ? -1 : 1
  if (leftUnread > 0 && rightUnread > 0) {
    const leftAt = timeOf(unreadOf(left)?.at)
    const rightAt = timeOf(unreadOf(right)?.at)
    if (leftAt !== rightAt) return rightAt - leftAt
  }
  return workspaceStatusRank(left) - workspaceStatusRank(right)
}))

/** 时间戳兜底：非法或缺失一律按 0 处理，避免 NaN 参与比较 */
function timeOf(value) {
  const stamp = value ? new Date(value).getTime() : NaN
  return Number.isNaN(stamp) ? 0 : stamp
}

const identityText = computed(() => (keeperInfo.value
  ? `${keeperInfo.value.merchant_name_wsh || '门店'} · ${keeperInfo.value.name_wsh || '照护师'}`
  : '接单状态与打卡会影响派单，请保持真实。'))

// 按钮直接说明「现在的考勤状态 + 点下去会做什么」，避免只写「打卡」看不出区别
const attendanceButtonText = computed(() => (currentAttendance.value
  ? '已打卡上班 · 下班打卡'
  : '未打卡 · 上班打卡'))

const currentNav = computed(() => activeSection.value === 'workspace' ? 'orders' : activeSection.value)
const sections = computed(() => [
  { key: 'pool', label: '可抢订单', count: poolOrders.value.length && `${poolOrders.value.length}${poolHasMore.value ? '+' : ''}` },
  { key: 'orders', label: '我的订单' },
])

function workspaceGroup(order) {
  return WORKSPACE_STATUS_TABS.find(tab => tab.key.split(',').includes(order.status_wsh))?.key
}

// 从列表直达某单时，即使它在第二页以后，也保留在工作区的可选订单中。
function openWorkspace(order, tab) {
  if (activeSection.value === 'workspace') return
  activeSection.value = 'workspace'
  if (order) {
    detailTab.value = tab
    loadWorkspaceOrders(workspaceGroup(order), order)
    selectOrder(order)
  } else {
    loadWorkspaceUnread()
    if (!workspaceLoaded.value) loadWorkspaceOrders(activeWorkspaceStatus.value)
  }
}

const visibleChatId = computed(() => activeSection.value === 'workspace' && detailTab.value === 'chat'
  ? selectedOrderId.value : '')
watch(visibleChatId, async id => {
  if (!id) return
  if (await loadConversation(id) && visibleChatId.value === id) markOrderRead(id)
})

onMounted(async () => {
  if (props.startOnAnomaly) openWorkspace()
  countdownTimer = window.setInterval(() => {
    nowMs.value = Date.now()
  }, 1000)
  // 待抢单池必须首屏就加载：否则新看护者进来看不到任何可抢订单，也没有任何操作能触发刷新
  await Promise.all([loadKeeperInfo(), loadMyOrders(), loadPoolOrders(), loadCurrentAttendance()])
  connectOrderEvents()
  connectChatEvents()
  if (!props.startOnAnomaly) loadWorkspaceUnread()
})

onUnmounted(() => {
  if (countdownTimer) window.clearInterval(countdownTimer)
  if (poolRefreshTimer) clearTimeout(poolRefreshTimer)
  if (orderEventSource) {
    orderEventSource.close()
    orderEventSource = null
  }
  if (sseReconnectTimer) {
    clearTimeout(sseReconnectTimer)
    sseReconnectTimer = null
  }
  if (chatEventSource) {
    chatEventSource.close()
    chatEventSource = null
  }
  if (chatReconnectTimer) {
    clearTimeout(chatReconnectTimer)
    chatReconnectTimer = null
  }
})

async function loadKeeperInfo() {
  const res = await getMyKeeperInfo()
  if (res.code === 200 && res.data) {
    keeperInfo.value = res.data
  }
}

/** 首屏并行读取当前考勤：有未下班的记录才算「已打卡上班」 */
async function loadCurrentAttendance() {
  try {
    const res = await getCurrentAttendance()
    if (res?.code === 200) currentAttendance.value = res.data || null
  } catch (e) {
    // 考勤读取失败不阻塞工作台，按钮保持「未打卡」的默认状态
    currentAttendance.value = null
  }
}

/** 考勤面板加载完成 / 签到签退成功后回传最新状态，避免页头按钮文案陈旧 */
function handleAttendanceStatusChange(status) {
  currentAttendance.value = status || null
}

/**
 * 订阅订单事件流。
 * 后端在「订单支付且无负责人」时推 pool-new，在「被抢/被指派/无人可分配取消」时推 pool-removed。
 * 只做刷新与提示，不改业务数据；断线由 EventSource 自己重连。
 */
function connectOrderEvents() {
  if (orderEventSource || !authStore.token || sseClosedByAuth) return
  try {
    orderEventSource = new EventSource(
      `/api/order-events/stream?token=${encodeURIComponent(authStore.token)}`)
  } catch (e) {
    orderEventSource = null
    scheduleSseReconnect()
    return
  }
  orderEventSource.onopen = () => {
    sseReconnectAttempts = 0
  }
  orderEventSource.addEventListener('pool-new', () => {
    schedulePoolRefresh()
    appStore.addToast('有新的待抢订单', 'info')
  })
  orderEventSource.addEventListener('pool-removed', () => {
    schedulePoolRefresh()
  })
  orderEventSource.onerror = () => {
    // 浏览器原生 EventSource 失败后会每 ~3 秒无限重连；token 过期时就是无限 401。
    // 这里改成「有限次退避重连」，避免把服务端打成 401 洪流。
    if (orderEventSource) {
      orderEventSource.close()
      orderEventSource = null
    }
    scheduleSseReconnect()
  }
}

/** 有限次指数退避重连；超过上限就不再重试，等用户手动刷新页面 */
function scheduleSseReconnect() {
  if (sseReconnectTimer || sseClosedByAuth) return
  if (sseReconnectAttempts >= SSE_MAX_RECONNECT_ATTEMPTS) {
    sseClosedByAuth = true
    return
  }
  const delay = Math.min(30000, 2000 * 2 ** sseReconnectAttempts)
  sseReconnectAttempts += 1
  sseReconnectTimer = setTimeout(() => {
    sseReconnectTimer = null
    connectOrderEvents()
  }, delay)
}

/** 合并短时间内的多次事件，避免连续弹单时打出十几个请求 */
function schedulePoolRefresh() {
  if (poolRefreshTimer) clearTimeout(poolRefreshTimer)
  poolRefreshTimer = setTimeout(() => {
    poolRefreshTimer = null
    loadPoolOrders()
  }, 300)
}

// ── 订单聊天事件流：对方发来消息时累加未读并把该订单顶到最前 ──
// 与订单事件流各自一条连接、各自退避；token 失效时由 sseClosedByAuth 统一叫停，不再无限 401。
let chatEventSource = null
let chatReconnectTimer = null
let chatReconnectAttempts = 0

/** 订阅聊天事件；只在需要实时红点时才建连，页面卸载时关闭 */
function connectChatEvents() {
  if (chatEventSource || !authStore.token || sseClosedByAuth) return
  try {
    chatEventSource = new EventSource(
      `/api/chat-events/stream?token=${encodeURIComponent(authStore.token)}`)
  } catch (e) {
    chatEventSource = null
    scheduleChatReconnect()
    return
  }
  chatEventSource.onopen = () => {
    chatReconnectAttempts = 0
  }
  chatEventSource.addEventListener('chat-message', handleChatMessageEvent)
  chatEventSource.onerror = () => {
    if (chatEventSource) {
      chatEventSource.close()
      chatEventSource = null
    }
    scheduleChatReconnect()
  }
}

/** 有限次指数退避重连，与订单事件流同一套上限 */
function scheduleChatReconnect() {
  if (chatReconnectTimer || sseClosedByAuth) return
  if (chatReconnectAttempts >= SSE_MAX_RECONNECT_ATTEMPTS) {
    sseClosedByAuth = true
    return
  }
  const delay = Math.min(30000, 2000 * 2 ** chatReconnectAttempts)
  chatReconnectAttempts += 1
  chatReconnectTimer = setTimeout(() => {
    chatReconnectTimer = null
    connectChatEvents()
  }, delay)
}

/**
 * 收到一条订单聊天消息：
 * - 只处理发给自己的（自己发出的消息不产生未读）；
 * - 正在看这笔订单的对话时直接并入会话并标已读，不亮红点；
 * - 否则累加未读，sortedWorkspaceOrders 会把它排到最前面。
 */
function handleChatMessageEvent(event) {
  let message = null
  try {
    message = JSON.parse(event.data)
  } catch (e) {
    return
  }
  if (!message?.order_id_wsh) return
  const key = String(message.order_id_wsh)
  const myUserId = String(authStore.user?.id_wsh ?? '')
  if (myUserId && String(message.to_user_id_wsh) !== myUserId) return
  // 摘要跟着一起更新，卡片上的「最近消息」不会落后于红点
  chatSummaryCache.value = {
    ...chatSummaryCache.value,
    [key]: { text: messageText(message), at: message.created_at_wsh || '' },
  }
  if (visibleChatId.value === key) {
    if (!conversation.value.some(item => String(item.id_wsh) === String(message.id_wsh))) {
      const box = chatBox.value
      conversation.value.push(message)
      // 正在翻看历史消息时，保留当前阅读位置。
      if (box && box.scrollHeight - box.scrollTop - box.clientHeight < 48) scrollToLatest()
    }
    markOrderRead(key)
    return
  }
  const previous = unreadByOrder.value[key]
  unreadByOrder.value = {
    ...unreadByOrder.value,
    [key]: {
      count: (previous?.count || 0) + 1,
      at: message.created_at_wsh || '',
      text: messageText(message),
    },
  }
}

/**
 * 拉一次全量未读消息，按订单聚合出未读数与最新未读时间。
 * 服务端已按 created_at 倒序返回，所以每笔订单第一次出现的那条就是最新未读。
 */
async function loadWorkspaceUnread() {
  try {
    const res = await getUnreadMessages()
    if (res?.code !== 200) return
    const myUserId = String(authStore.user?.id_wsh ?? '')
    const next = {}
    const list = Array.isArray(res.data) ? res.data : []
    list.forEach((message) => {
      if (message?.order_id_wsh == null) return
      if (myUserId && String(message.to_user_id_wsh) !== myUserId) return
      const key = String(message.order_id_wsh)
      const previous = next[key]
      const at = message.created_at_wsh || ''
      next[key] = {
        count: (previous?.count || 0) + 1,
        at: !previous || timeOf(at) >= timeOf(previous.at) ? at : previous.at,
        text: previous ? previous.text : messageText(message),
      }
    })
    if (visibleChatId.value) delete next[visibleChatId.value]
    unreadByOrder.value = next
  } catch (e) {
    // 未读数读取失败不阻塞列表：红点最多晚一次刷新，不影响订单与对话本身
  }
}

/** 打开对话后标记已读：本地红点立即消失，同时通知服务端，下次进来不再亮 */
async function markOrderRead(orderId) {
  const key = String(orderId)
  if (Object.prototype.hasOwnProperty.call(unreadByOrder.value, key)) {
    const next = { ...unreadByOrder.value }
    delete next[key]
    unreadByOrder.value = next
  }
  try {
    await markConversationRead(key)
  } catch (e) {
    // 标已读失败不影响正在进行的对话读取，下一次进入工作区会重新对齐
  }
}

/** 消息正文：没有文字就按图片消息展示，与摘要口径一致 */
function messageText(message) {
  const content = String(message?.content_wsh ?? '').trim()
  if (content) return content
  if (message?.type_wsh === 'image' || message?.file_url_wsh) return '图片消息'
  return '暂无对话'
}

// 分页状态：抢单池、我的订单、订单工作区各自维护游标
const poolCursor = ref('')
const poolHasMore = ref(false)
const poolLoading = ref('')
const poolError = ref('')
let poolSeq = 0
const myCursor = ref('')
const myHasMore = ref(false)
const myLoadingMore = ref(false)
const workspaceCursor = ref('')
const workspaceHasMore = ref(false)
const workspaceLoadingMore = ref(false)
const workspaceLoaded = ref(false)
// 分类切换只做「可见但不占位」的加载反馈：列表与游标等新数据回来再一起替换
const myStatusLoading = ref(false)
const workspaceStatusLoading = ref(false)
// 分类请求序号：只有最新一次请求能写列表，慢响应不会把新分类覆盖回去
let myStatusSeq = 0
let workspaceStatusSeq = 0
// 抢单池一次 50 条；我的订单 / 工作区固定 20 条一页（后端只支持 20/50/100），配合状态分类逐页加载
const POOL_PAGE_SIZE = 50
const ORDER_PAGE_SIZE = 20

/** 接口的 list_wsh 不保证一定是数组，统一在这里兜底，避免整页渲染崩掉 */
function asOrderList(payload) {
  return Array.isArray(payload?.list_wsh) ? payload.list_wsh : []
}

function orderKey(order) {
  return String(order?.id_wsh ?? order?.order_no_wsh ?? '')
}

/** 追加分页时按订单 id 去重，防止翻页期间数据漂移导致同一笔订单重复出现 */
function mergeOrders(existing, incoming) {
  const merged = [...existing]
  const seen = new Set(existing.map(orderKey).filter(Boolean))
  incoming.forEach((order) => {
    const key = orderKey(order)
    if (key && seen.has(key)) return
    if (key) seen.add(key)
    merged.push(order)
  })
  return merged
}

/** 列表变化后按当前分区补齐摘要：工作区里对话与动态都要展示 */
function hydrateWorkspaceSummaries(orders) {
  if (!orders?.length) return
  loadChatSummaries(orders)
  loadDailySummaries(orders)
}

// 手动刷新和 SSE 都从第一页开始。新请求优先，旧分页响应不能追加到新列表。
async function loadPoolOrders(append = false) {
  if (append && (poolLoading.value || !poolHasMore.value)) return
  const seq = ++poolSeq
  poolLoading.value = append ? 'more' : 'refresh'
  poolError.value = ''
  try {
    const params = { size: POOL_PAGE_SIZE }
    if (append) params.cursor = poolCursor.value
    const res = await scrollPoolOrders(params)
    if (seq !== poolSeq) return
    if (res?.code !== 200 || !Array.isArray(res.data?.list_wsh)) throw new Error()
    const page = res.data
    poolOrders.value = append ? mergeOrders(poolOrders.value, page.list_wsh) : page.list_wsh
    poolCursor.value = page.next_cursor_wsh || ''
    poolHasMore.value = Boolean(page.has_more_wsh)
  } catch {
    if (seq === poolSeq) poolError.value = append ? '加载更多失败，请重试。' : '可抢订单刷新失败，请重试。'
  } finally {
    if (seq === poolSeq) poolLoading.value = ''
  }
}

/**
 * 取一页订单（首屏 / 切分类 / 刷新共用）。
 * 失败返回 null，由调用方决定是「保留上一份结果」还是「清空」，避免分类请求失败时闪空态。
 */
async function fetchOrderPage(status) {
  const params = { size: ORDER_PAGE_SIZE }
  if (status) params.status = status
  try {
    const res = await scrollKeeperOrders(params)
    if (res?.code === 200) {
      const payload = res.data || {}
      return {
        list: asOrderList(payload),
        cursor: payload.next_cursor_wsh || '',
        hasMore: Boolean(payload.has_more_wsh),
      }
    }
  } catch (e) {
    // 网络异常按失败处理，由调用方决定保留还是清空
  }
  return null
}

/**
 * 「我的订单」切换状态分类：请求期间保留上一份列表与高度，只显示加载提示。
 * activeOrderStatus 始终与列表保持一致，只有成功时才和列表、游标同批提交；
 * 失败时列表与分类都不动，因此不需要回滚（避免 A→B→C 失败时退回到列表里没有的 B）。
 */
async function selectOrderStatus(status) {
  if (activeOrderStatus.value === status) return
  myStatusLoading.value = true
  const seq = ++myStatusSeq
  const page = await fetchOrderPage(status)
  // 期间又切了分类或触发了刷新：丢弃这次响应，避免旧分类覆盖新分类
  if (seq !== myStatusSeq) return
  myStatusLoading.value = false
  if (!page) {
    // 失败：分类与列表都保持切换前的样子，明确提示即可
    appStore.addToast('订单筛选失败，已保留上一次结果', 'error')
    return
  }
  // 分类与数据同批提交：看到「已完成」被选中时，列表已经是那一页
  activeOrderStatus.value = status
  myOrders.value = page.list
  myCursor.value = page.cursor
  myHasMore.value = page.hasMore
}

async function loadMyOrders() {
  const seq = ++myStatusSeq
  const page = await fetchOrderPage(activeOrderStatus.value)
  if (seq !== myStatusSeq) return
  myStatusLoading.value = false
  if (page) {
    // 首屏/刷新时列表、游标、是否还有下一页必须一起重置，否则会拿旧游标继续翻
    myOrders.value = page.list
    myCursor.value = page.cursor
    myHasMore.value = page.hasMore
    return
  }
  // 刷新失败时清空列表，避免把上一次的订单和游标混着用
  myOrders.value = []
  myCursor.value = ''
  myHasMore.value = false
}

async function loadMoreMyOrders() {
  // 分类切换在途时禁止翻页：否则会拿旧游标配新分类去请求
  if (myLoadingMore.value || myStatusLoading.value || !myHasMore.value) return
  const seq = myStatusSeq
  myLoadingMore.value = true
  try {
    // 加载更多必须带上当前分类，否则会把别的状态订单混进当前列表
    const params = { size: ORDER_PAGE_SIZE, cursor: myCursor.value }
    if (activeOrderStatus.value) params.status = activeOrderStatus.value
    const res = await scrollKeeperOrders(params)
    // 期间切过分类：这一页属于旧分类，直接丢弃
    if (seq !== myStatusSeq) return
    if (res?.code === 200) {
      const payload = res.data || {}
      myOrders.value = mergeOrders(myOrders.value, asOrderList(payload))
      myCursor.value = payload.next_cursor_wsh || ''
      myHasMore.value = Boolean(payload.has_more_wsh)
    }
  } catch (e) {
    // 加载更多失败不打断当前操作，用户可再次点击
  } finally {
    myLoadingMore.value = false
  }
}

async function loadWorkspaceOrders(status, target) {
  if (!target && workspaceLoaded.value && activeWorkspaceStatus.value === status) return
  const seq = ++workspaceStatusSeq
  workspaceStatusLoading.value = true
  if (target) {
    // 直接使用已在订单列表拿到的订单，目录加载失败也能继续沟通。
    activeWorkspaceStatus.value = status
    workspaceOrders.value = [target]
    workspaceHasMore.value = false
    workspaceLoaded.value = false
  }
  const page = await fetchOrderPage(status)
  if (seq !== workspaceStatusSeq) return
  workspaceStatusLoading.value = false
  if (!page) {
    appStore.addToast(target ? '其他订单加载失败，可点击分类重试' : '订单筛选失败，已保留上一次结果', 'error')
    return
  }
  activeWorkspaceStatus.value = status
  workspaceOrders.value = target ? mergeOrders(page.list, [target]) : page.list
  workspaceCursor.value = page.cursor
  workspaceHasMore.value = page.hasMore
  workspaceLoaded.value = true
  if (!selectedOrder.value) clearSelectedOrder()
  hydrateWorkspaceSummaries(workspaceOrders.value.filter(order => orderKey(order) !== selectedOrderId.value))
}

async function loadMoreWorkspaceOrders() {
  // 分类切换在途时禁止翻页：否则会拿旧游标配新分类去请求
  if (workspaceLoadingMore.value || workspaceStatusLoading.value || !workspaceHasMore.value) return
  const seq = workspaceStatusSeq
  workspaceLoadingMore.value = true
  try {
    // 游标与分类都用工作区自己的，不借用「我的订单」的状态
    const params = { size: ORDER_PAGE_SIZE, cursor: workspaceCursor.value }
    if (activeWorkspaceStatus.value) params.status = activeWorkspaceStatus.value
    const res = await scrollKeeperOrders(params)
    // 期间切过分类：这一页属于旧分类，直接丢弃
    if (seq !== workspaceStatusSeq) return
    if (res?.code === 200) {
      const payload = res.data || {}
      const incoming = asOrderList(payload)
      const previousSize = workspaceOrders.value.length
      workspaceOrders.value = mergeOrders(workspaceOrders.value, incoming)
      workspaceCursor.value = payload.next_cursor_wsh || ''
      workspaceHasMore.value = Boolean(payload.has_more_wsh)
      hydrateWorkspaceSummaries(workspaceOrders.value.slice(previousSize))
    }
  } catch (e) {
    // 加载更多失败不打断当前操作，用户可再次点击
  } finally {
    workspaceLoadingMore.value = false
  }
}

async function refreshOrders() {
  // 抢单、收宠和接走后，工作区的旧分类可能已失效，下次打开再加载。
  workspaceStatusSeq++
  workspaceLoaded.value = false
  clearSelectedOrder()
  await Promise.all([loadMyOrders(), loadPoolOrders()])
}

/**
 * 抢单：把待分配订单接到自己名下。
 * 并发下可能被别的看护者抢先，失败时刷新列表让用户看到最新池子。
 */
async function claimOrder(order) {
  if (!order?.order_no_wsh || processingOrderNo.value) return
  processingOrderNo.value = order.order_no_wsh
  try {
    const res = await claimOrderApi({ order_no_wsh: order.order_no_wsh })
    if (res.code === 200) {
      // 抢到后订单会出现在「我的订单」里，刷新即可看到，不再需要切页签
      appStore.addToast('抢单成功', 'success')
    }
    // 失败时不再额外 toast：request 拦截器已经统一提示，重复弹会出现两条一样的错误
    await refreshOrders()
  } catch (e) {
    // 400 的响应体里带着具体原因（排班已满 / 资质未过 / 已被接走），
    // 直接用 e.message 只会显示「Request failed with status code 400」，用户看不出为什么失败
    appStore.addToast(e?.response?.data?.message || e?.message || '抢单失败，请稍后重试', 'error')
    await refreshOrders()
  } finally {
    processingOrderNo.value = ''
  }
}

async function rejectOrder(order) {
  if (!order?.order_no_wsh || processingOrderNo.value) return
  processingOrderNo.value = order.order_no_wsh
  try {
    const res = await rejectOrderApi({ order_no_wsh: order.order_no_wsh })
    if (res.code === 200) {
      appStore.addToast('已拒单', 'success')
      await refreshOrders()
    } else {
      appStore.addToast(res.message || '拒单失败', 'error')
      await refreshOrders()
    }
  } catch (e) {
    appStore.addToast(e?.message || '拒单失败', 'error')
    await refreshOrders()
  } finally {
    processingOrderNo.value = ''
  }
}

async function handleReceive(payload) {
  receiving.value = true
  try {
    const res = await markReceived(payload)
    if (res.code === 200) {
      appStore.addToast('已确认收宠', 'success')
      orderModalKey.value++
      await refreshOrders()
    }
  } catch (error) {
    appStore.addToast(error.message || '确认收宠失败', 'error')
  } finally {
    receiving.value = false
  }
}

async function handleStart(orderNo, file) {
  startUploading.value = true
  try {
    const formData = new FormData()
    formData.append('order_no_wsh', orderNo)
    formData.append('file', file)
    const res = await startService(formData)
    if (res.code === 200) {
      appStore.addToast('已开始护理', 'success')
      orderModalKey.value++
      await refreshOrders()
    }
  } catch (e) {
    appStore.addToast('操作失败', 'error')
  } finally {
    startUploading.value = false
  }
}

/** 主人出示独立接走码，核验成功后完成订单。 */
async function handleCheckout(payload) {
  if (!payload?.order_no_wsh || processingOrderNo.value) return
  processingOrderNo.value = payload.order_no_wsh
  try {
    const res = await completeOrder(payload)
    if (res.code === 200) {
      appStore.addToast('已确认接走，订单已完成', 'success')
      void loadKeeperInfo().catch(() => appStore.addToast('订单统计刷新失败', 'warning'))
      orderModalKey.value++
      await refreshOrders()
    } else {
      appStore.addToast(res.message || '确认接走失败', 'error')
    }
  } catch (e) {
    appStore.addToast(e?.response?.data?.message || e?.message || '确认接走失败', 'error')
  } finally {
    processingOrderNo.value = ''
  }
}

function selectOrder(order) {
  const key = String(order.id_wsh)
  selectedOrderId.value = key
  conversation.value = []
  chatText.value = ''
  careRecords.value = []
  // 预取过的进度直接复用，选中时不再重复请求
  dailyStatus.value = Object.prototype.hasOwnProperty.call(dailyStatusCache.value, key)
    ? dailyStatusCache.value[key]
    : null
  loadSelectedOrderData().catch(() => appStore.addToast('照护动态加载失败，请重试', 'error'))
  nextTick(() => {
    detailPanel.value?.focus({ preventScroll: true })
    detailPanel.value?.scrollIntoView?.({ block: 'nearest' })
  })
}

/** 更换订单：回到「先选一笔订单」的状态，右侧详情清空 */
function clearSelectedOrder() {
  selectedOrderId.value = ''
  conversation.value = []
  careRecords.value = []
  chatText.value = ''
}

/**
 * 加载选中订单的时间线与每日进度。
 * force=true 时（刷新 / 上传成功）强制重取进度并写回缓存，保证卡片摘要与详情同步。
 */
async function loadSelectedOrderData({ force = false } = {}) {
  const orderId = selectedOrderId.value
  if (!orderId) return
  const cached = Object.prototype.hasOwnProperty.call(dailyStatusCache.value, orderId)
  const [recordsRes, statusRes] = await Promise.all([
    getTimeline(orderId),
    force || !cached ? getDailyStatus(orderId) : Promise.resolve(null),
  ])
  if (selectedOrderId.value !== orderId) return
  if (recordsRes?.code === 200) {
    careRecords.value = Array.isArray(recordsRes.data) ? recordsRes.data : []
  }
  if (statusRes?.code === 200) {
    dailyStatusCache.value = { ...dailyStatusCache.value, [orderId]: statusRes.data || null }
  }
  if (Object.prototype.hasOwnProperty.call(dailyStatusCache.value, orderId)) {
    dailyStatus.value = dailyStatusCache.value[orderId]
  }
}

/** KeeperDailyTab 的「刷新」按钮：强制刷新当前订单的进度 */
function refreshSelectedOrderData() {
  return loadSelectedOrderData({ force: true })
}

async function submitRecord(data) {
  recordUploading.value = true
  try {
    const formData = new FormData()
    formData.append('type_wsh', data.type)
    formData.append('content_wsh', data.content)
    data.files.forEach(file => formData.append('files', file))
    const res = await uploadTimeline(data.orderId, formData)
    if (res.code === 200) {
      appStore.addToast('动态已上传', 'success')
      if (String(data.orderId) !== selectedOrderId.value) return
      recordSubmitKey.value++
      await loadSelectedOrderData({ force: true })
    }
  } finally {
    recordUploading.value = false
  }
}

async function loadConversation(id) {
  const res = await getConversation(id).catch(() => null)
  if (visibleChatId.value !== id) return false
  if (res?.code !== 200) {
    appStore.addToast('对话加载失败，请重新打开', 'error')
    return false
  }
  conversation.value = Array.isArray(res.data) ? res.data : []
  scrollToLatest()
  chatSummaryCache.value[id] = summarizeMessages(conversation.value)
  return true
}

async function scrollToLatest() {
  await nextTick()
  const box = chatBox.value
  if (box) box.scrollTop = box.scrollHeight
}

async function sendMessage() {
  const id = visibleChatId.value
  const content = chatText.value.trim()
  if (!id || !content || chatSending.value) return
  chatSending.value = true
  try {
    const res = await sendMessageApi(id, { content_wsh: content })
    if (res.code === 200 && visibleChatId.value === id) {
      if (chatText.value.trim() === content) chatText.value = ''
      await loadConversation(id)
    }
  } catch (error) {
    if (!error.response?.data?.message) appStore.addToast('消息发送失败，请重试', 'error')
  } finally {
    chatSending.value = false
  }
}

function handleChatKeydown(event) {
  // 中文输入法确认候选词时也会触发回车。
  if (event.isComposing || event.keyCode === 229 || event.shiftKey) return
  event.preventDefault()
  if (!event.repeat) sendMessage()
}

/** 后端最新一页按 id 升序返回，所以最后一条就是最近消息 */
function summarizeMessages(messages) {
  const list = Array.isArray(messages) ? messages : []
  const last = list[list.length - 1]
  if (!last) return { text: '暂无对话', at: '' }
  const content = String(last.content_wsh ?? '').trim()
  if (content) return { text: content, at: last.created_at_wsh || '' }
  if (last.type_wsh === 'image' || last.file_url_wsh) {
    return { text: '图片消息', at: last.created_at_wsh || '' }
  }
  return { text: '暂无对话', at: last.created_at_wsh || '' }
}

/** 为当前已加载的订单并行预取会话摘要（最多 8 笔，已缓存/在途的跳过） */
async function loadChatSummaries(orders) {
  const targets = (orders || [])
    .filter(order => order?.id_wsh != null)
    .slice(0, SUMMARY_PREFETCH_LIMIT)
    .filter((order) => {
      const key = String(order.id_wsh)
      return !Object.prototype.hasOwnProperty.call(chatSummaryCache.value, key)
        && !chatSummaryLoading.value[key]
    })
  await Promise.all(targets.map(async (order) => {
    const key = String(order.id_wsh)
    chatSummaryLoading.value = { ...chatSummaryLoading.value, [key]: true }
    try {
      const res = await getConversation(key)
      const list = res?.code === 200 && Array.isArray(res.data) ? res.data : []
      chatSummaryCache.value = { ...chatSummaryCache.value, [key]: summarizeMessages(list) }
    } catch (e) {
      chatSummaryCache.value = { ...chatSummaryCache.value, [key]: { text: '暂无对话', at: '' } }
    } finally {
      const next = { ...chatSummaryLoading.value }
      delete next[key]
      chatSummaryLoading.value = next
    }
  }))
}

/** 为当前已加载的订单并行预取每日上传进度（最多 8 笔） */
async function loadDailySummaries(orders) {
  const targets = (orders || [])
    .filter(order => order?.id_wsh != null)
    .slice(0, SUMMARY_PREFETCH_LIMIT)
    .filter(order => !Object.prototype.hasOwnProperty.call(dailyStatusCache.value, String(order.id_wsh)))
  await Promise.all(targets.map(async (order) => {
    const key = String(order.id_wsh)
    try {
      const res = await getDailyStatus(key)
      if (res?.code === 200) {
        dailyStatusCache.value = { ...dailyStatusCache.value, [key]: res.data || null }
        if (selectedOrderId.value === key) dailyStatus.value = res.data || null
      }
    } catch (e) {
      // 单笔进度失败不影响其他订单的摘要
    }
  }))
}

function orderStatusLabel(order) {
  return getStatusLabel(OrderStatus, order.status_wsh)
}

function orderTitle(order) {
  const pet = order?.pet_name_wsh
  const service = order?.service_name_wsh
  if (pet && service) return `${pet} · ${service}`
  return pet || service || '订单'
}

function orderPeriod(order) {
  const start = order?.start_date_wsh
  const end = order?.end_date_wsh
  if (start && end) return `${start} 至 ${end}`
  return start || end || '服务时间待定'
}

function chatSummaryText(order) {
  const key = String(order?.id_wsh ?? '')
  const summary = chatSummaryCache.value[key]
  if (summary) return summary.text
  // 未读数里带着最新一条未读消息的正文：预取窗口之外的订单也能显示，不用再拉一次会话
  const unread = unreadByOrder.value[key]
  if (unread?.text) return unread.text
  return chatSummaryLoading.value[key] ? '读取对话…' : '摘要未加载'
}

function dailySummaryText(order) {
  const key = String(order?.id_wsh ?? '')
  if (!Object.prototype.hasOwnProperty.call(dailyStatusCache.value, key)) return '摘要未加载'
  const status = dailyStatusCache.value[key]
  const required = Array.isArray(status?.required_days_wsh) ? status.required_days_wsh.length : 0
  if (!required) return '暂无上传计划'
  const uploaded = Array.isArray(status?.uploaded_days_wsh) ? status.uploaded_days_wsh.length : 0
  let text = `已上传 ${uploaded}/${required} 天`
  const missing = Array.isArray(status?.missing_days_wsh) ? status.missing_days_wsh : []
  if (missing.length) {
    const shown = missing.slice(0, 2).join('、')
    text += ` · 缺 ${shown}${missing.length > 2 ? ` 等${missing.length}天` : ''}`
  }
  return text
}

</script>

<style scoped>
/* 订单列表底部的「加载更多」：游标分页下不显示页码，只保留继续加载 */
.kw-load-more {
  display: flex;
  justify-content: center;
  padding: 12px 0 4px;
}

/* ═══════════════════════════════════════════════════════
   Editorial warm — uses shared --ref-* tokens from
   assets/css/design-tokens.css. Dark mode is handled globally.
   :deep() 统一覆盖 shared keeper 面板内部外观，不改组件逻辑。
   ═══════════════════════════════════════════════════════ */
.kw-page {
  --r-tag: 6px;
  --r-btn: 10px;
  --r-card: 14px;
  --r-panel: 20px;
  --r-frame: 26px;
  width: 100%;
  padding: 6px 0 72px;
  min-height: 60vh;
  background: var(--ref-canvas);
  color: var(--ref-ink);
}

.kw-shell { max-width: 1180px; margin: 0 auto; padding: 0 24px; }

/* Breadcrumb */
.kw-crumb {
  display: flex; align-items: center; gap: 8px; flex-wrap: wrap;
  padding: 6px 0; font-size: 12.5px; color: var(--ref-muted);
}
.kw-crumb-link { color: var(--ref-muted); text-decoration: none; }
.kw-crumb-link:hover { color: var(--ref-ink); }
.kw-crumb-sep { color: var(--ref-line); }
.kw-crumb-here { color: var(--ref-ink-soft); }

/* 紧凑页头：标题 + 身份行 */
.kw-head { padding: 14px 0 0; }
.kw-title {
  margin: 0; font-family: var(--ref-font-display);
  font-size: clamp(24px, 3vw, 30px); font-weight: 500; line-height: 1.2;
  letter-spacing: -0.01em; color: var(--ref-ink);
}
.kw-identity {
  display: flex; flex-wrap: wrap; align-items: center; gap: 8px;
  margin-top: 8px;
}
.kw-identity-text { font-size: 13px; color: var(--ref-ink-soft); }
.kw-status-pill { flex: none; border-radius: 999px; }
.kw-att-btn {
  display: inline-flex; align-items: center; height: 28px; padding: 0 12px;
  border: 1px solid var(--ref-line); border-radius: 999px;
  background: var(--ref-surface); color: var(--ref-ink-soft);
  font-size: 12px; cursor: pointer;
  transition: border-color 0.15s, color 0.15s, background 0.15s;
}
.kw-att-btn:hover { border-color: var(--ref-brand); color: var(--ref-brand-deep); }

/* 未入驻 */
.kw-card {
  border: 1px solid var(--ref-line); border-radius: var(--r-card); background: var(--ref-surface);
  box-shadow: 0 2px 4px -2px rgba(13, 33, 26, 0.06);
}
.kw-onboard { margin-top: 20px; padding: 22px 24px; display: grid; gap: 10px; justify-items: start; }
.kw-card-label { margin: 0; font-size: 10px; letter-spacing: 0.22em; text-transform: uppercase; color: var(--ref-muted); }
.kw-onboard-text { margin: 0; font-size: 13px; line-height: 1.7; color: var(--ref-ink-soft); }

/* 一级导航只分抢单与履约，横排给订单详情留出宽度。 */
.kw-nav { display: flex; gap: 24px; margin: 18px 0 22px; border-bottom: 1px solid var(--ref-line); }
.kw-nav-item {
  display: flex; align-items: center; gap: 8px; padding: 12px 2px; margin-bottom: -1px;
  border: 0; border-bottom: 2px solid transparent; background: transparent;
  color: var(--ref-ink-soft); font-size: 15px; cursor: pointer;
}
.kw-nav-item:hover, .kw-nav-item.is-active { color: var(--ref-brand-deep); }
.kw-nav-item.is-active { border-color: var(--ref-brand); font-weight: 600; }
.kw-nav-count {
  display: inline-flex; align-items: center; justify-content: center;
  min-width: 20px; height: 20px; padding: 0 6px; border-radius: 999px;
  background: var(--ref-brand); color: #fff; font-size: 11px;
  font-variant-numeric: tabular-nums;
}

/* 订单分区 */
.kw-block { min-width: 0; }
.kw-block-head { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px 24px; margin-bottom: 16px; }
.kw-block-title {
  margin: 0; display: flex; align-items: center; gap: 10px;
  font-family: var(--ref-font-display); font-size: 22px; font-weight: 400;
  line-height: 1.2; letter-spacing: -0.02em; color: var(--ref-ink);
}
.kw-pool-title { display: flex; gap: 14px; align-items: center; }
.kw-block-head .kw-seg { margin: 0; }
.kw-block-desc { margin: 8px 0 0; max-width: 560px; font-size: 12.5px; line-height: 1.7; color: var(--ref-muted); }
.kw-block--pool {
  padding: 24px;
  border: 1px solid var(--ref-line); border-radius: var(--r-panel);
  background: color-mix(in srgb, var(--ref-cream) 65%, var(--ref-canvas));
}
.kw-empty-inline { margin: 0 0 12px; font-size: 13px; color: var(--ref-muted); }

/* 订单状态分类（我的订单 / 订单工作区共用） */
.kw-status-tabs { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 14px; }
.kw-status-tab {
  padding: 6px 12px; border: 1px solid var(--ref-line); border-radius: 999px;
  background: var(--ref-surface); color: var(--ref-ink-soft);
  font-size: 12.5px; cursor: pointer;
  transition: border-color 0.15s, background 0.15s, color 0.15s;
}
.kw-status-tab:hover { border-color: var(--ref-brand); color: var(--ref-brand-deep); }
.kw-status-tab.is-active {
  background: var(--ref-brand); border-color: var(--ref-brand); color: #fff;
}
/* 分类请求中的提示行：始终占位，文字出现时不会把下面的列表往下挤 */
.kw-status-hint {
  margin: -6px 0 8px; min-height: 18px;
  font-size: 12px; line-height: 18px; color: var(--ref-muted);
}
.kw-status-hint.is-busy { color: var(--ref-brand-deep); }

/* 订单工作区：左侧摘要列表 + 右侧详情 */
.kw-workspace {
  display: grid; grid-template-columns: 340px minmax(0, 1fr);
  gap: 20px; align-items: start;
}
.kw-ws-list { position: sticky; top: 90px; display: grid; grid-template-columns: minmax(0, 1fr); gap: 8px; max-height: 72vh; overflow-y: auto; padding: 1px 6px 4px 1px; }
.kw-ws-list .kw-status-tabs { margin: 0; gap: 4px; }
.kw-ws-list .kw-status-tab { padding-inline: 10px; }
.kw-ws-list .kw-status-hint:empty { display: none; }
.kw-ws-detail { scroll-margin-top: 90px; overflow-wrap: anywhere; }
.kw-ws-detail:focus { outline: none; }
.kw-ws-detail:focus-visible { outline: 2px solid var(--ref-brand); outline-offset: 2px; }
.kw-ws-detail > .kw-empty-inline { text-align: center; margin: 96px 0; }
.kw-ws-back { display: none; }
.kw-ws-card {
  display: grid; grid-template-columns: minmax(0, 1fr); gap: 7px; width: 100%; padding: 17px; overflow-wrap: anywhere;
  border: 1px solid var(--ref-line); border-radius: var(--r-card);
  background: var(--ref-surface); color: var(--ref-ink-soft);
  text-align: left; cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}
.kw-ws-card:hover { border-color: color-mix(in srgb, var(--ref-ink) 28%, transparent); }
.kw-ws-card.is-active {
  border-color: var(--ref-brand);
  background: color-mix(in srgb, var(--ref-brand) 8%, var(--ref-surface));
  color: var(--ref-ink);
}
.kw-ws-card-head {
  display: flex; align-items: center; justify-content: space-between; gap: 8px; width: 100%;
}
.kw-ws-card-tags { display: inline-flex; align-items: center; gap: 6px; flex: none; }
/* 未读红点：红底白字圆形，数字就是未读消息条数；>99 显示 99+ */
.kw-unread-badge {
  display: inline-flex; align-items: center; justify-content: center;
  min-width: 18px; height: 18px; padding: 0 5px; border-radius: 999px;
  background: var(--color-danger, #dc2626); color: #fff;
  font-size: 11px; font-weight: 600; line-height: 1;
  font-variant-numeric: tabular-nums;
}
.kw-ws-summary { display: grid; grid-template-columns: minmax(0, 1fr); gap: 6px; margin-top: 6px; line-height: 1.5; font-size: 12px; color: var(--ref-muted); }
.kw-ws-summary-row { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.kw-ws-summary-row b { font-weight: 500; color: var(--ref-ink-soft); }

.kw-ws-detail {
  min-width: 0; min-height: 280px; padding: clamp(20px, 2.4vw, 32px);
  border: 1px solid var(--ref-line); border-radius: var(--r-panel);
  background: var(--ref-surface);
}
.kw-ws-detail-head {
  display: flex; align-items: flex-start; justify-content: space-between; gap: 12px;
  padding-bottom: 12px; border-bottom: 1px solid var(--ref-line);
}
.kw-ws-detail-no { margin: 7px 0; font-size: 11.5px; color: var(--ref-muted); font-variant-numeric: tabular-nums; }
.kw-ws-detail-title {
  margin: 0; font-family: var(--ref-font-display); font-size: 20px; font-weight: 500; color: var(--ref-ink);
}
.kw-ws-detail-sub { margin: 4px 0 0; font-size: 12px; color: var(--ref-muted); }
.kw-ws-back {
  flex: none; height: 30px; padding: 0 12px;
  border: 1px solid var(--ref-line); border-radius: 999px;
  background: var(--ref-surface); color: var(--ref-ink-soft);
  font-size: 12px; cursor: pointer;
}
.kw-ws-back:hover { border-color: var(--ref-brand); color: var(--ref-brand-deep); }

/* 详情区「对话 / 照护动态」分段切换 */
.kw-seg {
  display: inline-flex; gap: 2px; margin: 20px 0;
  padding: 3px; border-radius: 999px; background: var(--ref-sand);
}
.kw-seg-btn {
  padding: 6px 16px; border: 0; border-radius: 999px;
  background: transparent; color: var(--ref-ink-soft);
  font-size: 12.5px; cursor: pointer;
  transition: background 0.15s, color 0.15s;
}
.kw-seg-btn[aria-pressed="true"], .kw-seg-btn.is-active {
  background: var(--ref-surface); color: var(--ref-brand-deep); font-weight: 600;
  box-shadow: 0 1px 2px rgba(13, 33, 26, 0.08);
}

/* 订单卡上的状态与时间（工作区摘要卡复用） */
.kw-order-pick-no { overflow: hidden; white-space: nowrap; text-overflow: ellipsis; font-size: 11.5px; color: var(--ref-muted); font-variant-numeric: tabular-nums; }
.kw-order-pick-name { font-size: 15px; font-weight: 600; }
.kw-order-pick-status {
  flex: none; padding: 1px 7px; border-radius: 999px;
  background: color-mix(in srgb, var(--ref-brand) 10%, transparent);
  color: var(--ref-brand-deep); font-size: 10.5px; line-height: 1.6;
}
.kw-order-pick-sub { font-size: 11.5px; color: var(--ref-muted); font-variant-numeric: tabular-nums; }

/* 对话 */
.kw-chat {
  display: grid; grid-template-columns: minmax(0, 1fr); gap: 18px; padding: 20px;
  border-radius: 16px; background: color-mix(in srgb, var(--ref-sand) 40%, var(--ref-surface));
}
.kw-chat-box { display: flex; flex-direction: column; gap: 16px; min-height: 154px; max-height: clamp(270px, 36vh, 420px); overflow-y: auto; padding: 2px 8px; }
.kw-chat-empty { display: grid; justify-items: center; gap: 12px; margin: auto; font-size: 14px; color: var(--ref-ink-soft); }
.kw-msg-row { display: flex; align-items: flex-end; gap: 10px; }
.kw-msg-row.is-me { flex-direction: row-reverse; }
.kw-msg {
  max-width: 72%; padding: 11px 16px; border: 1px solid var(--ref-line); border-radius: 4px 16px 16px;
  background: var(--ref-surface); color: var(--ref-ink); font-size: 15px;
}
.kw-msg-row.is-me .kw-msg {
  border-radius: 16px 4px 16px 16px; border-color: color-mix(in srgb, var(--ref-brand) 20%, var(--ref-surface));
  background: color-mix(in srgb, var(--ref-brand) 12%, var(--ref-surface));
}
.kw-msg-text { margin: 0; line-height: 1.7; white-space: pre-wrap; overflow-wrap: anywhere; }
.kw-msg-time, .kw-chat-hint { font-size: 12px; color: var(--ref-ink-soft); }
.kw-msg-time { padding-bottom: 3px; white-space: nowrap; font-variant-numeric: tabular-nums; }
.kw-msg-photo { display: block; width: min(220px, 100%); aspect-ratio: 3/2; object-fit: contain; border-radius: 9px; }
.kw-msg-photo + p { margin-top: 8px; }
.kw-chat-input { padding: 14px 16px 12px; border: 1px solid var(--ref-line); border-radius: 14px; background: var(--ref-surface); }
.kw-chat-input:focus-within { border-color: var(--ref-brand); box-shadow: 0 0 0 3px color-mix(in srgb, var(--ref-brand) 9%, transparent); }
.kw-input { display: block; width: 100%; resize: none; border: 0; padding: 0; outline: none; background: transparent; color: var(--ref-ink); font: inherit; font-size: 15px; line-height: 1.65; }
.kw-chat-sendbar { display: flex; align-items: center; justify-content: space-between; margin-top: 8px; }
.kw-chat-sendbar .cta { height: 36px; border-radius: 10px; font-size: 14px; }

/* CTA */
.cta {
  display: inline-flex; align-items: center; justify-content: center; gap: 8px;
  height: 42px; padding: 0 18px; border-radius: var(--r-btn);
  font-size: 13px; font-weight: 500; cursor: pointer; border: 1px solid transparent;
  transition: background 0.15s, border-color 0.15s, color 0.15s, transform 0.15s;
}
.cta:hover { transform: translateY(-1px); }
.cta:disabled { opacity: 0.5; cursor: not-allowed; transform: none; }
.cta-primary { background: var(--ref-brand); color: #fff; }
.cta-primary:hover:not(:disabled) { background: var(--ref-brand-deep); }

/* Badges (page-level + shared panels) */
.badge,
:deep(.badge) {
  display: inline-flex; align-items: center; gap: 6px;
  border-radius: var(--r-tag); border: 1px solid transparent;
  padding: 4px 10px; font-size: 11px; font-weight: 500; line-height: 1; white-space: nowrap;
}
.badge-success, :deep(.badge-success) { background: color-mix(in srgb, var(--ref-moss, #3f5347) 12%, transparent); color: var(--ref-moss, #3f5347); border-color: color-mix(in srgb, var(--ref-moss, #3f5347) 25%, transparent); }
.badge-warning, :deep(.badge-warning) { background: color-mix(in srgb, #b45309 10%, transparent); color: #b45309; border-color: color-mix(in srgb, #b45309 26%, transparent); }
.badge-danger, :deep(.badge-danger), .badge-error, :deep(.badge-error) { background: color-mix(in srgb, #b3402a 8%, transparent); color: color-mix(in srgb, #b3402a 92%, transparent); border-color: color-mix(in srgb, #b3402a 28%, transparent); }
.badge-info, :deep(.badge-info) { background: color-mix(in srgb, var(--ref-brand) 10%, transparent); color: var(--ref-brand-deep); border-color: color-mix(in srgb, var(--ref-brand) 22%, transparent); }
.badge-primary, :deep(.badge-primary) { background: color-mix(in srgb, var(--ref-brand) 12%, transparent); color: var(--ref-brand-deep); border-color: color-mix(in srgb, var(--ref-brand) 28%, transparent); }
.badge-secondary, :deep(.badge-secondary) { background: color-mix(in srgb, var(--ref-ink) 6%, transparent); color: var(--ref-ink-soft); border-color: color-mix(in srgb, var(--ref-ink) 18%, transparent); }
.badge-disabled, :deep(.badge-disabled) { background: var(--ref-sand); color: var(--ref-muted); border-color: var(--ref-line); }

/* ═══════════════════════════════════════════════════════
   :deep() overrides for shared keeper panels
   ═══════════════════════════════════════════════════════ */

/* generic card inside panels */
:deep(.card) {
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--r-card);
  box-shadow: 0 2px 4px -2px rgba(13, 33, 26, 0.06);
}
:deep(.card:hover) { box-shadow: 0 2px 4px -2px rgba(13, 33, 26, 0.06); transform: none; }
:deep(.section-card) { padding: 22px; display: grid; gap: 14px; }
:deep(.section-card h3) { margin: 0; font-family: var(--ref-font-display); font-size: 17px; font-weight: 500; color: var(--ref-ink); }

/* buttons inside panels */
:deep(.btn) {
  display: inline-flex; align-items: center; justify-content: center; gap: 6px;
  min-height: 36px; padding: 8px 16px;
  border-radius: var(--r-btn); border: 1px solid transparent;
  font-size: 13px; font-weight: 500; cursor: pointer; white-space: nowrap;
  transition: background 0.15s, border-color 0.15s, color 0.15s, transform 0.15s;
}
:deep(.btn-sm) { min-height: 34px; padding: 6px 14px; font-size: 12.5px; }
:deep(.btn-primary) { background: var(--ref-brand); color: #fff; box-shadow: none; }
:deep(.btn-primary:hover) { background: var(--ref-brand-deep); opacity: 1; transform: none; }
:deep(.btn-outline) { background: var(--ref-surface); color: var(--ref-ink); border-color: var(--ref-line); }
:deep(.btn-outline:hover) { background: var(--ref-sand); border-color: color-mix(in srgb, var(--ref-ink) 30%, transparent); color: var(--ref-ink); }
:deep(.btn-secondary) { background: var(--ref-surface); color: var(--ref-brand-deep); border: 1px solid color-mix(in srgb, var(--ref-brand) 35%, transparent); }
:deep(.btn-secondary:hover) { background: color-mix(in srgb, var(--ref-brand) 10%, transparent); color: var(--ref-brand-deep); }
:deep(.btn-success) { background: var(--ref-moss, #3f5347); color: #fff; }
:deep(.btn-success:hover) { opacity: 0.88; transform: none; }
:deep(.btn-danger) { background: color-mix(in srgb, #b3402a 12%, transparent); color: #b3402a; border: 1px solid color-mix(in srgb, #b3402a 30%, transparent); }
:deep(.btn-danger:hover) { background: color-mix(in srgb, #b3402a 20%, transparent); opacity: 1; transform: none; }
:deep(.btn:disabled) { opacity: 0.5; cursor: not-allowed; }

/* form controls inside panels */
:deep(.form-control), :deep(.code-input) {
  width: 100%; height: 42px; padding: 0 14px;
  border: 1px solid var(--ref-line); border-radius: var(--r-btn);
  background: var(--ref-surface); color: var(--ref-ink); font-size: 14px;
  transition: border-color 0.15s, box-shadow 0.15s;
}
:deep(.form-control:focus), :deep(.code-input:focus) {
  outline: none; border-color: color-mix(in srgb, var(--ref-ink) 35%, transparent);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--ref-brand) 12%, transparent);
}
:deep(.form-control) { height: auto; min-height: 42px; }
:deep(textarea.form-control) { padding: 10px 14px; resize: vertical; line-height: 1.6; }
:deep(.code-input) { max-width: 180px; font-size: 22px; letter-spacing: 4px; text-align: center; font-variant-numeric: tabular-nums; }

/* attendance panel（只在对话框里出现） */
:deep(.attendance-panel) {
  display: grid; gap: 12px; padding: 4px 0 0; margin: 0;
  border: 0; background: transparent; box-shadow: none;
}
:deep(.attendance-main) { display: flex; align-items: center; justify-content: space-between; gap: 14px; }
:deep(.attendance-main h3) { margin: 0; font-family: var(--ref-font-display); font-size: 17px; font-weight: 500; color: var(--ref-ink); }
:deep(.attendance-meta), :deep(.attendance-address) { margin: 6px 0 0; font-size: 12px; line-height: 1.6; color: var(--ref-muted); }
:deep(.attendance-records) { display: grid; gap: 6px; padding-top: 12px; border-top: 1px solid var(--ref-line); }
:deep(.attendance-record) { display: grid; grid-template-columns: 1fr 1fr 72px; gap: 8px; font-size: 12px; color: var(--ref-muted); font-variant-numeric: tabular-nums; }

/* orders tab */
:deep(.order-list) { display: grid; grid-template-columns: minmax(0, 1fr); gap: 14px; }
:deep(.order-card) { padding: 18px 20px; overflow-wrap: anywhere; }
:deep(.order-card__header) { display: flex; justify-content: space-between; gap: 16px; align-items: flex-start; }
:deep(.order-card__header h3) { margin: 0 0 5px; font-size: 17px; font-family: var(--ref-font-display); font-weight: 500; color: var(--ref-ink); }
:deep(.order-no) { color: var(--ref-muted); font-size: 11.5px; }
:deep(.order-grid) { display: grid; grid-template-columns: 1.25fr 1.5fr 1fr 1fr; gap: 12px 16px; margin: 16px 0; font-size: 13px; color: var(--ref-ink); }
:deep(.order-grid span) { display: block; margin-bottom: 3px; color: var(--ref-muted); font-size: 11px; letter-spacing: 0.04em; }
:deep(.order-waiting-note) { color: var(--ref-muted); font-size: 12.5px; align-self: center; }
:deep(.order-card .order-actions) { display: flex; flex-wrap: wrap; gap: 8px; padding-top: 12px; border-top: 1px solid var(--ref-line); }
:deep(.order-card .order-actions:empty) { display: none; }
:deep(.order-card .order-actions .btn-primary), :deep(.order-card .order-actions .btn-success) { margin-left: auto; order: 1; }
:deep(.payment-countdown) {
  display: flex; align-items: center; gap: 8px; flex-wrap: wrap;
  margin-top: 12px; padding: 10px 12px;
  border: 1px solid color-mix(in srgb, #b45309 30%, transparent); border-radius: var(--r-btn);
  background: color-mix(in srgb, #b45309 6%, var(--ref-surface));
  font-size: 12.5px; color: var(--ref-ink-soft);
}
:deep(.payment-countdown span), :deep(.payment-countdown small) { color: var(--ref-muted); }
:deep(.payment-countdown strong) { color: #b45309; font-family: ui-monospace, SFMono-Regular, Consolas, monospace; font-variant-numeric: tabular-nums; }

:deep(.modal-hint) { margin: 0 0 14px; color: var(--ref-muted); font-size: 12.5px; }
/* empty / loading states inside panels */
:deep(.loading) { text-align: center; padding: 44px 20px; color: var(--ref-muted); font-size: 13px; }
:deep(.empty-state) { text-align: center; padding: 56px 24px; color: var(--ref-muted); }
:deep(.empty-state h3) { margin: 0 0 8px; font-family: var(--ref-font-display); font-size: 18px; font-weight: 500; color: var(--ref-ink); }
:deep(.empty-state p) { margin: 0 auto; font-size: 13px; color: var(--ref-muted); }

@media (max-width: 900px) {
  .kw-workspace { grid-template-columns: minmax(0, 1fr); }
  .kw-workspace.has-selection .kw-ws-list, .kw-workspace:not(.has-selection) .kw-ws-detail { display: none; }
  .kw-ws-list { position: static; padding: 0; }
  .kw-ws-back { display: inline-block; }
  :deep(.order-grid) { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 640px) {
  :deep(.attendance-main) { align-items: flex-start; flex-direction: column; }
  :deep(.attendance-record) { grid-template-columns: 1fr; }
  :deep(.order-card) { padding: 14px; }
  :deep(.order-grid) { grid-template-columns: minmax(0, 1fr); gap: 8px; }
  :deep(.order-grid > div) { display: grid; grid-template-columns: 66px 1fr; align-items: baseline; }
  :deep(.order-grid span) { margin: 0; }
  :deep(.order-actions .btn-sm) { padding-inline: 9px; }
}
@media (max-width: 520px) {
  .kw-shell { padding: 0 16px; }
  .kw-ws-list .kw-status-tabs { display: grid; grid-template-columns: repeat(4, 1fr); }
  .kw-ws-list .kw-status-tab { padding-inline: 2px; }
  .kw-block--mine .kw-status-tabs { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
  .kw-block-head .kw-seg { display: grid; grid-template-columns: 1fr 1fr; width: 100%; }
  .kw-seg-btn, .kw-status-tab { min-height: 36px; }
  .kw-block--pool { padding: 0; background: transparent; border: 0; }
  .kw-ws-detail { padding: 16px; }
}
@media (prefers-reduced-motion: reduce) {
  .kw-msg, .kw-card { animation: none !important; transition: none; }
}
</style>
