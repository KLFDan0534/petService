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

      <p v-if="keeperLoading" class="kw-onboard" role="status">正在加载照护师档案…</p>
      <div v-else-if="keeperFailed" class="kw-onboard" role="alert">
        档案加载失败，请检查网络后重试。
        <button class="btn btn-outline" @click="loadKeeperInfo">重新加载</button>
      </div>
      <div v-else-if="!keeperInfo" class="kw-card kw-onboard">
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
            :class="['kw-nav-item', activeSection === section.key ? 'is-active' : '']"
            :aria-current="activeSection === section.key ? 'page' : undefined"
            @click="section.key === 'workspace' ? openWorkspace() : activeSection = section.key"
          >
            <span>{{ section.label }}</span>
            <span v-if="section.count" class="kw-nav-count">{{ section.count }}</span>
          </button>
          <router-link class="kw-nav-item" to="/keeper/profile">我的档案</router-link>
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
              <div class="kw-pool-title">
                  <h2 id="kw-pool-title" class="kw-block-title">可抢订单</h2>
                  <button type="button" class="btn btn-sm btn-outline kw-refresh" aria-label="刷新可抢订单"
                    :disabled="!!poolLoading" @click="loadPoolOrders()">
                    <Refresh aria-hidden="true" width="16" height="16" />{{ poolLoading === 'refresh' ? '刷新中…' : '刷新' }}
                  </button>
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

          <section v-if="activeSection === 'orders'" class="kw-block kw-block--mine"
            aria-label="我的订单" :aria-busy="myStatusLoading">
            <p v-if="keeperInfo.completed_orders_wsh != null" class="kw-stats">
              累计完成 {{ keeperInfo.completed_orders_wsh }} 单 · 订单实付 ¥{{ Number(keeperInfo.completed_amount_wsh || 0).toFixed(2) }}（非个人结算收入）
            </p>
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
                  <KeeperPetPhoto :order="order" />
                  <span class="kw-ws-info">
                    <strong>{{ orderTitle(order) }}</strong>
                    <span>{{ unreadOf(order)?.text || orderPeriod(order) }}</span>
                    <span>{{ order.order_no_wsh }} · {{ orderStatusLabel(order) }}</span>
                  </span>
                  <span v-if="unreadCount(order)" class="kw-unread-badge" :aria-label="`${unreadCount(order)} 条未读消息`">{{ unreadBadgeText(order) }}</span>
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

                      <p class="kw-ws-detail-sub">
                        {{ orderStatusLabel(selectedOrder) }} · {{ orderPeriod(selectedOrder) }} · {{ selectedOrder.order_no_wsh }}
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
                      <div v-if="photos.length" class="kw-photo-list">
                        <button v-for="(photo, i) in photos" :key="photo.url" type="button" :disabled="chatSending"
                          :aria-label="`移除第 ${i + 1} 张照片`" @click="removePhoto(i)"><img :src="photo.url" alt=""> ×</button>
                      </div>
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
                        <input ref="fileInput" type="file" hidden multiple accept="image/*" @change="addPhotos">
                        <button type="button" class="btn btn-sm btn-outline" :disabled="chatSending" @click="fileInput.click()"><Camera width="16" />照片</button>
                        <span class="kw-chat-hint">Enter 发送 · Shift+Enter 换行</span>
                        <button type="button" data-testid="chat-send" class="cta cta-primary" :disabled="chatSending || (!chatText.trim() && !photos.length)" @click="sendMessage">
                          <Position width="16" aria-hidden="true" />{{ chatSending ? '发送中…' : '发送' }}
                        </button>
                      </div>
                    </div>
                  </div>

                  <KeepAlive :key="selectedOrderId" :max="2">
                    <KeeperDailyTab v-if="detailTab !== 'chat'" :key="detailTab"
                      :anomaly="detailTab === 'anomaly'"
                      :can-write="['received', 'in_progress'].includes(selectedOrder.status_wsh)"
                      :order-id="selectedOrderId" :care-records="careRecords"
                      :record-uploading="recordUploading" :submit-key="recordSubmitKey[detailTab]"
                      @upload-timeline="submitRecord" @refresh="loadRecords(true)" />
                  </KeepAlive>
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
import { Camera, ChatDotRound, Position, Refresh } from '@element-plus/icons-vue'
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
  sendMessageWithFile,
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
import KeeperPetPhoto from '@/components/keeper/KeeperPetPhoto.vue'
import { useDraftPhotos } from '@/composables/useDraftPhotos'
import { orderCache } from '@/composables/orderCache'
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
const keeperLoading = ref(true)
const keeperFailed = ref(false)
const chats = orderCache(getConversation)
const timelines = orderCache(getTimeline)
const { fileInput, photos, addPhotos, removePhoto, clearPhotos } = useDraftPhotos()
const conversation = ref([])
const chatText = ref('')
const chatSending = ref(false)
const chatBox = ref(null)
// 当前这条「还没下班」的考勤记录，决定页头按钮是上班还是下班打卡
const currentAttendance = ref(null)
// 每笔订单的未读消息：{ [orderId]: { count, at, text } }。
// 一次 /api/chat/unread 拿全量未读再按 order_id 聚合，比逐单拉会话省几十个请求；
// 新消息由 chat-events 事件流实时累加，红点与「顶到最前」都靠它。
const unreadByOrder = ref({})
const recordUploading = ref(false)
const processingOrderNo = ref('')
const receiving = ref(false)
const startUploading = ref(false)
const orderModalKey = ref(0)
const recordSubmitKey = ref({ daily: 0, anomaly: 0 })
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
  : ''))

// 按钮直接说明「现在的考勤状态 + 点下去会做什么」，避免只写「打卡」看不出区别
const attendanceButtonText = computed(() => (currentAttendance.value
  ? '已打卡上班 · 下班打卡'
  : '未打卡 · 上班打卡'))

const sections = computed(() => [
  { key: 'pool', label: '可抢订单', count: poolOrders.value.length && `${poolOrders.value.length}${poolHasMore.value ? '+' : ''}` },
  { key: 'orders', label: '我的订单' },
  { key: 'workspace', label: '照护中' },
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
    if (!workspaceLoaded.value) loadWorkspaceOrders(activeWorkspaceStatus.value)
  }
}

const visibleChatId = computed(() => activeSection.value === 'workspace' && detailTab.value === 'chat'
  ? selectedOrderId.value : '')
const visibleRecordsId = computed(() => activeSection.value === 'workspace' && detailTab.value !== 'chat'
  ? selectedOrderId.value : '')
watch(visibleChatId, id => { if (id) loadConversation(id) })
watch(visibleRecordsId, id => { if (id) loadRecords() })

onMounted(() => {
  if (props.startOnAnomaly) openWorkspace()
  countdownTimer = window.setInterval(() => {
    nowMs.value = Date.now()
  }, 1000)
  // 待抢单池必须首屏就加载：否则新看护者进来看不到任何可抢订单，也没有任何操作能触发刷新
  loadKeeperInfo()
  loadMyOrders()
  loadPoolOrders()
  loadCurrentAttendance()
  connectOrderEvents()
  connectChatEvents()
  loadWorkspaceUnread()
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
  keeperLoading.value = !keeperInfo.value
  keeperFailed.value = false
  try {
    const res = await getMyKeeperInfo()
    if (res.code !== 200) throw new Error(res.message)
    keeperInfo.value = res.data
  } catch {
    if (keeperInfo.value) appStore.addToast('订单统计刷新失败', 'warning')
    else keeperFailed.value = true
  } finally {
    keeperLoading.value = false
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
    if (chatReconnectAttempts) {
      chats.clear()
      loadWorkspaceUnread()
      if (visibleChatId.value) loadConversation(visibleChatId.value)
    }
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
  message.id_wsh ??= message.message_id_wsh
  unreadVersion++
  if (visibleChatId.value === key && loadedChatId === key) {
    const box = chatBox.value
    const nearBottom = box && box.scrollHeight - box.scrollTop - box.clientHeight < 48
    appendMessage(message)
    if (nearBottom) scrollToLatest()
    markOrderRead(key)
    return
  }
  if (visibleChatId.value !== key) chats.delete(key)
  else appendMessage(message)
  appStore.unread = (appStore.unread || 0) + 1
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
let unreadVersion = 0
async function loadWorkspaceUnread() {
  const version = unreadVersion
  try {
    const res = await getUnreadMessages()
    if (res?.code !== 200) return
    if (version !== unreadVersion) return loadWorkspaceUnread()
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
    unreadByOrder.value = next
    const id = visibleChatId.value
    if (id && next[id] && loadedChatId === id) markOrderRead(id)
  } catch (e) {
    // 未读数读取失败不阻塞列表：红点最多晚一次刷新，不影响订单与对话本身
  }
}

/** 打开对话后标记已读：本地红点立即消失，同时通知服务端，下次进来不再亮 */
async function markOrderRead(orderId) {
  const key = String(orderId)
  const count = unreadByOrder.value[key]?.count || 0
  if (count) {
    appStore.unread = Math.max(0, (appStore.unread || 0) - count)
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
      workspaceOrders.value = mergeOrders(workspaceOrders.value, incoming)
      workspaceCursor.value = payload.next_cursor_wsh || ''
      workspaceHasMore.value = Boolean(payload.has_more_wsh)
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
      loadKeeperInfo()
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
  const id = orderKey(order)
  if (id !== selectedOrderId.value) clearSelectedOrder()
  selectedOrderId.value = id
  nextTick(() => detailPanel.value?.focus({ preventScroll: true }))
}

function clearSelectedOrder() {
  selectedOrderId.value = ''
  loadedChatId = ''
  conversation.value = []
  careRecords.value = []
  chatText.value = ''
  clearPhotos()
}

async function loadRecords(force = false) {
  const id = visibleRecordsId.value
  if (!id) return
  const rows = await timelines.read(id, force)
  if (visibleRecordsId.value !== id || rows === undefined) return
  if (rows) careRecords.value = rows
  else appStore.addToast('照护动态加载失败，请重试', 'error')
}

async function submitRecord(data) {
  const tab = detailTab.value
  recordUploading.value = true
  try {
    const formData = new FormData()
    formData.append('type_wsh', data.type)
    formData.append('content_wsh', data.content)
    data.files.forEach(file => formData.append('files', file))
    const res = await uploadTimeline(data.orderId, formData)
    if (res.code === 200) {
      appStore.addToast('动态已上传', 'success')
      timelines.delete(String(data.orderId))
      if (String(data.orderId) !== selectedOrderId.value) return
      recordSubmitKey.value[tab]++
      await loadRecords()
    }
  } finally {
    recordUploading.value = false
  }
}

function appendMessage(message) {
  if (!conversation.value.some(item => String(item.id_wsh) === String(message.id_wsh))) conversation.value.push(message)
}

let loadedChatId = ''
async function loadConversation(id) {
  loadedChatId = ''
  const previous = conversation.value.length
  const rows = await chats.read(id)
  if (visibleChatId.value !== id || rows === undefined) return
  if (!rows) return appStore.addToast('对话加载失败，请重新打开', 'error')
  // 查询期间可能已收到推送，按消息 ID 合并，防止旧响应覆盖新消息。
  const incoming = conversation.value.slice(previous)
  conversation.value = rows
  incoming.forEach(appendMessage)
  loadedChatId = id
  scrollToLatest()
  if (unreadByOrder.value[id]) markOrderRead(id)
}

async function scrollToLatest() {
  await nextTick()
  const box = chatBox.value
  if (box) box.scrollTop = box.scrollHeight
}

async function sendMessage() {
  const id = visibleChatId.value
  const draft = photos.value
  const content = chatText.value.trim()
  if (!id || (!content && !photos.value.length) || chatSending.value) return
  chatSending.value = true
  try {
    // 每张照片单独发送，只有成功的才从草稿移除。
    const parts = [...photos.value]
    if (!parts.length) parts.push(null)
    for (const photo of parts) {
      const text = photo === parts.at(-1) ? content : ''
      let res
      if (photo) {
        const body = new FormData()
        body.append('file', photo.file)
        if (text) body.append('content_wsh', text)
        res = await sendMessageWithFile(id, body)
      } else {
        res = await sendMessageApi(id, { content_wsh: text })
      }
      if (res.code !== 200 || !res.data) throw new Error(res.message)
      if (selectedOrderId.value !== id || photos.value !== draft) return chats.delete(id)
      appendMessage(res.data)
      if (photo && photos.value[0] === photo) removePhoto(0)
      if (text && chatText.value.trim() === content) chatText.value = ''
      scrollToLatest()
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

</script>

<style scoped>
.kw-page {
  --r-tag: var(--radius-sm);
  --r-btn: var(--radius-sm);
  background: var(--ref-canvas);
  color: var(--ref-ink);
  padding-block: var(--space-md) var(--space-2xl);
}
.kw-shell { max-width: 1180px; margin: auto; padding-inline: var(--space-lg); }
.kw-crumb, .kw-identity, .kw-nav, .kw-nav-item, .kw-pool-title, .kw-seg, .kw-status-tabs, .kw-chat-sendbar, .kw-photo-list {
  display: flex; align-items: center; gap: var(--space-sm);
}
.kw-crumb, .kw-stats, .kw-block-desc, .kw-status-hint, .kw-ws-detail-sub, .kw-ws-info, .kw-msg-time, .kw-chat-hint {
  font-size: 12px; color: var(--ref-muted); font-variant-numeric: tabular-nums;
}
.kw-crumb-link, .kw-crumb-here { color: inherit; text-decoration: none; }
.kw-head, .kw-block-head { display: flex; align-items: center; justify-content: space-between; margin-block: var(--space-md); }
.kw-title { font-size: 24px; line-height: 1.4; margin: 0; font-weight: 600; }
.kw-identity { font-size: 14px; }
.kw-att-btn, .kw-ws-back { padding-inline: var(--space-12); height: var(--control-height-sm); background: var(--ref-surface); border: 1px solid var(--ref-line); border-radius: var(--radius-sm); color: inherit; cursor: pointer; }
.kw-onboard { display: grid; justify-items: start; gap: var(--space-md); padding: var(--space-lg); background: var(--ref-surface); }
.kw-card-label, .kw-onboard-text, .kw-block-desc { margin: 0; }
.kw-card-label, .kw-block-title, .kw-ws-detail-title { margin: 0; font-size: 18px; font-weight: 600; }
.kw-nav, .kw-seg { gap: var(--space-lg); border-bottom: 1px solid var(--ref-line); margin-bottom: var(--space-md); }
.kw-nav-item, .kw-seg-btn, .kw-status-tab {
  height: 40px; padding: 0; margin-bottom: -1px; border: 0; border-bottom: 2px solid transparent;
  color: var(--ref-ink-soft); background: none; text-decoration: none; font-size: 14px; cursor: pointer;
}
.kw-nav-item:hover, .kw-seg-btn:hover, .kw-status-tab:hover, .kw-crumb-link:hover { color: var(--ref-brand-deep); }
.kw-nav-item.is-active, .kw-seg-btn.is-active { color: var(--ref-brand-deep); border-color: currentColor; font-weight: 600; }
.kw-nav-count { font-variant-numeric: tabular-nums; }
.kw-stats { float: right; margin: var(--space-sm) 0; }
.kw-status-tabs { gap: var(--space-xs); margin-bottom: var(--space-md); }
.kw-status-tab { padding-inline: var(--space-12); height: var(--control-height-sm); border: none; border-radius: var(--radius-sm); }
.kw-status-tab.is-active, .kw-ws-card.is-active { background: color-mix(in srgb, var(--ref-brand) 9%, var(--ref-surface)); color: var(--ref-brand-deep); }
.kw-status-hint:empty { display: none; }
.kw-load-more, .kw-empty-inline { text-align: center; margin: var(--space-md); color: var(--ref-muted); }
.kw-workspace { display: grid; grid-template-columns: 336px minmax(0, 1fr); background: var(--ref-surface); border: 1px solid var(--ref-line); border-radius: var(--radius-md); }
.kw-ws-list { max-height: max(480px, calc(100vh - 288px)); overflow-y: auto; border-right: 1px solid var(--ref-line); }
.kw-ws-list .kw-status-tabs { padding: var(--space-12) var(--space-sm); margin: 0; position: sticky; top: 0; z-index: 1; background: var(--ref-surface); }
.kw-ws-list .kw-status-tab { padding-inline: var(--space-sm); }
.kw-ws-card { width: 100%; display: grid; grid-template-columns: auto minmax(0, 1fr) auto; align-items: center; gap: var(--space-12); text-align: left; padding: var(--space-md); border: none; border-top: 1px solid var(--ref-line); background: none; cursor: pointer; }
.kw-ws-card:hover { background: var(--ref-canvas); }
.kw-ws-card.is-active { box-shadow: inset 3px 0 var(--ref-brand); }
.kw-ws-info { display: grid; gap: var(--space-xs); line-height: 1.4; }
.kw-ws-info > * { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.kw-ws-info strong { font-weight: 600; font-size: 14px; color: var(--ref-ink); }
.kw-ws-detail { padding: var(--space-lg); overflow-wrap: anywhere; min-width: 0; }
.kw-ws-detail:focus { outline: none; }
.kw-ws-detail > .kw-empty-inline { margin-block: 160px; font-size: 14px; }
.kw-ws-detail-sub { margin: var(--space-xs) 0 var(--space-sm); }
.kw-ws-back { display: none; }
.kw-unread-badge { display: inline-grid; place-items: center; min-width: 18px; height: 18px; border-radius: 12px; padding-inline: var(--space-xs); background: var(--color-danger, #dc2626); color: white; font-size: 12px; }
.kw-chat { display: grid; gap: var(--space-md); }
.kw-chat-box { display: flex; flex-direction: column; gap: var(--space-md); height: clamp(168px, calc(100vh - 596px), 440px); overflow-y: auto; }
.kw-chat-empty { display: grid; justify-items: center; gap: var(--space-12); margin: auto; font-size: 14px; color: var(--ref-ink-soft); }
.kw-msg-row { display: flex; align-items: flex-end; gap: var(--space-sm); }
.kw-msg-row.is-me { flex-direction: row-reverse; }
.kw-msg { max-width: 72%; padding: var(--space-12) var(--space-md); border-radius: var(--radius-md); background: var(--ref-canvas); font-size: 14px; }
.kw-msg-row.is-me .kw-msg { background: color-mix(in srgb, var(--ref-brand) 12%, var(--ref-surface)); }
.kw-msg-text { margin: 0; line-height: 1.6; white-space: pre-wrap; overflow-wrap: anywhere; }
.kw-msg-photo { display: block; width: min(220px, 100%); max-height: 200px; object-fit: contain; border-radius: var(--radius-sm); }
.kw-chat-input { padding: var(--space-12); border: 1px solid var(--ref-line); border-radius: var(--radius-md); }
.kw-chat-input:focus-within { border-color: var(--ref-brand); }
.kw-input { display: block; width: 100%; resize: none; border: 0; padding: 0; outline: none; background: transparent; color: inherit; font: inherit; font-size: 14px; line-height: 1.6; }
.kw-chat-sendbar { margin-top: var(--space-sm); }
.kw-chat-sendbar .cta { margin-left: auto; height: var(--control-height-sm); }
.kw-photo-list { flex-wrap: wrap; margin-bottom: var(--space-sm); }
.kw-photo-list button { padding: var(--space-xs); border: none; border-radius: var(--radius-sm); background: var(--ref-canvas); color: inherit; cursor: pointer; }
.kw-photo-list img { width: 48px; height: 48px; object-fit: cover; vertical-align: middle; }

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
  display: inline-flex; align-items: center; gap: var(--space-sm);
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

/* buttons inside panels */
:deep(.btn) {
  display: inline-flex; align-items: center; justify-content: center; gap: var(--space-sm);
  min-height: 36px; padding: 8px 16px;
  border-radius: var(--r-btn); border: 1px solid transparent;
  font-size: 13px; font-weight: 500; cursor: pointer; white-space: nowrap;
  transition: background 0.15s, border-color 0.15s, color 0.15s, transform 0.15s;
}
:deep(.btn-sm) { min-height: var(--control-height-sm); padding: var(--space-xs) var(--space-12); font-size: 14px; }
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
:deep(.attendance-records) { display: grid; gap: var(--space-sm); padding-top: 12px; border-top: 1px solid var(--ref-line); }
:deep(.attendance-record) { display: grid; grid-template-columns: 1fr 1fr 72px; gap: 8px; font-size: 12px; color: var(--ref-muted); font-variant-numeric: tabular-nums; }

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
  .kw-seg-btn, .kw-status-tab { min-height: 36px; }
  .kw-block--pool { padding: 0; background: transparent; border: 0; }
  .kw-ws-detail { padding: 16px; }
}
@media (prefers-reduced-motion: reduce) {
  .kw-msg, .kw-card { animation: none !important; transition: none; }
}
</style>
