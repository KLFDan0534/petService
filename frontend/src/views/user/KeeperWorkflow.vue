<template>
  <div class="app-layout workbench-layout workbench-layout--linear kw-page">
    <!-- 左侧栏：与管理员端 WorkbenchLayout 同一套外壳与令牌 -->
    <aside class="sidebar kw-sidebar">
      <div class="sidebar-logo">
        <span>栖屿宠护</span>
        <small>照护师</small>
      </div>
      <div class="sidebar-user">
        <span class="sidebar-avatar" aria-hidden="true" :title="keeperName">{{ keeperInitial }}</span>
        <div class="kw-side-user">
          <div class="name">{{ keeperName }}</div>
          <div class="role">{{ keeperStoreName }}</div>
        </div>
      </div>

      <nav class="sidebar-nav kw-nav" aria-label="工作台导航">
        <p class="kw-nav-title">工作台</p>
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
        <p class="kw-nav-title kw-nav-title--account">账户</p>
        <router-link class="kw-nav-item" to="/keeper/profile">我的档案</router-link>
      </nav>

      <div class="workbench-footer kw-footer">
        <router-link to="/dashboard">返回首页</router-link>
        <router-link to="/profile">个人中心</router-link>
        <button type="button" @click="logout">退出登录</button>
      </div>
    </aside>

    <div class="main-content">
      <header class="top-bar kw-topbar">
        <button
          class="kw-menu-btn"
          type="button"
          aria-label="打开导航"
          :aria-expanded="drawerOpen"
          @click="drawerOpen = true"
        >
          <AppIcon aria-hidden="true"><Expand /></AppIcon>
        </button>
        <nav class="keeper-crumb breadcrumb" aria-label="面包屑">
          <router-link to="/dashboard">首页</router-link>
          <span aria-hidden="true">/</span>
          <router-link to="/profile">个人中心</router-link>
          <span aria-hidden="true">/</span>
          <span>照护师工作台</span>
        </nav>
        <div class="top-bar-right kw-identity">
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
          <MessageIndicator />
          <button
            type="button"
            class="kw-theme-toggle"
            :aria-label="isDarkTheme ? '切换到日间主题' : '切换到夜间主题'"
            :title="isDarkTheme ? '切换到日间主题' : '切换到夜间主题'"
            @click="appStore.toggleTheme()"
          >
            <AppIcon aria-hidden="true"><Sunny v-if="isDarkTheme" /><Moon v-else /></AppIcon>
          </button>
        </div>
      </header>

      <main class="content-area kw-content">
        <div class="kw-shell">
          <header class="keeper-head kw-page-head">
            <h1 class="keeper-title">照护师工作台</h1>
            <p class="kw-page-desc">查看派给你的订单，进入照护中的订单与主人沟通并记录照护动态。</p>
          </header>

          <p v-if="keeperLoading" class="kw-onboard" role="status">正在加载照护师档案…</p>
          <div v-else-if="keeperFailed" class="kw-onboard" role="alert">
            档案加载失败，请检查网络后重试。
            <button class="btn btn-outline" @click="loadKeeperInfo">重新加载</button>
          </div>
          <div v-else-if="!keeperInfo" class="kw-card kw-onboard">
            <p class="kw-card-label">还没有照护师档案</p>
            <p class="kw-onboard-text">提交资质与从业信息，通过门店审核后就能在这里接单。</p>
            <router-link to="/keeper-apply" class="btn btn-primary">去申请成为照护师</router-link>
          </div>

          <div v-else class="kw-layout">
            <section v-if="activeSection === 'orders'" class="kw-block kw-block--mine"
              aria-label="我的订单" :aria-busy="myStatusLoading">
              <div class="kw-toolbar">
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
                <p v-if="keeperInfo.completed_orders_wsh != null" class="kw-stats">累计完成 {{ keeperInfo.completed_orders_wsh }} 单 · 订单实付 ¥{{ Number(keeperInfo.completed_amount_wsh || 0).toFixed(2) }}（非个人结算收入）</p>
              </div>

              <!-- 分类请求期间只给一行固定高度提示：列表保持上一份结果，不会闪空态也不会跳高度 -->
              <p class="kw-status-hint" :class="{ 'is-busy': myStatusLoading }" role="status" aria-live="polite">
                <span v-if="myStatusLoading">正在筛选订单…</span>
              </p>

              <KeeperOrdersTab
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
                          <button type="button" data-testid="chat-send" class="btn btn-primary" :disabled="chatSending || (!chatText.trim() && !photos.length)" @click="sendMessage">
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
      </main>
    </div>

    <!-- 手机端导航抽屉：与管理员端一致的侧滑导航 -->
    <div v-if="drawerOpen" class="kw-drawer-overlay" @mousedown.self="drawerOpen = false">
      <aside class="kw-drawer" role="dialog" aria-modal="true" aria-label="工作台导航">
        <div class="drawer-head">
          <span class="drawer-brand">栖屿宠护</span>
          <button class="kw-drawer-close" type="button" aria-label="关闭导航" @click="drawerOpen = false">
            <AppIcon aria-hidden="true"><Close /></AppIcon>
          </button>
        </div>
        <nav class="sidebar-nav kw-nav" @click="drawerOpen = false">
          <p class="kw-nav-title">工作台</p>
          <button
            v-for="section in sections"
            :key="section.key"
            type="button"
            :class="['kw-nav-item', activeSection === section.key ? 'is-active' : '']"
            @click="section.key === 'workspace' ? openWorkspace() : activeSection = section.key"
          >
            <span>{{ section.label }}</span>
            <span v-if="section.count" class="kw-nav-count">{{ section.count }}</span>
          </button>
          <p class="kw-nav-title kw-nav-title--account">账户</p>
          <router-link class="kw-nav-item" to="/keeper/profile">我的档案</router-link>
        </nav>
        <div class="workbench-footer kw-footer">
          <router-link to="/dashboard">返回首页</router-link>
          <router-link to="/profile">个人中心</router-link>
          <button type="button" @click="drawerOpen = false; logout()">退出登录</button>
        </div>
      </aside>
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
import { Camera, ChatDotRound, Close, Expand, Moon, Position, Sunny } from '@element-plus/icons-vue'
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { getMyKeeperInfo } from '@/api/keeper'
import { getCurrentAttendance } from '@/api/attendance'
import {
  scrollKeeperOrders,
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
import AppIcon from '@/components/common/AppIcon.vue'
import MessageIndicator from '@/components/common/MessageIndicator.vue'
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
let sseClosedByAuth = false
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

// 单内容区：一次只渲染一个分区，默认「我的订单」
const activeSection = ref('orders')
const attendanceVisible = ref(false)

// 工作台外壳（仿管理员端 WorkbenchLayout）：主题唯一来源 appStore.theme，与其它端共用同一偏好
const isDarkTheme = computed(() => appStore.isDarkTheme)
const drawerOpen = ref(false)

function onKeydown(event) {
  if (event.key === 'Escape' && drawerOpen.value) drawerOpen.value = false
}

async function logout() {
  await authStore.logout()
  if (typeof window !== 'undefined') window.location.href = '/login'
}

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

// 侧栏身份块：没有档案时退回登录账号，避免出现空白
const keeperName = computed(() => keeperInfo.value?.name_wsh || authStore.user?.nickname_wsh || '照护师')
const keeperStoreName = computed(() => keeperInfo.value?.merchant_name_wsh || '照护师工作台')
const keeperInitial = computed(() => keeperName.value.slice(0, 1).toUpperCase())

// 按钮直接说明「现在的考勤状态 + 点下去会做什么」，避免只写「打卡」看不出区别
const attendanceButtonText = computed(() => (currentAttendance.value
  ? '已打卡上班 · 下班打卡'
  : '未打卡 · 上班打卡'))

const sections = computed(() => [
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
  document.addEventListener('keydown', onKeydown)
  if (props.startOnAnomaly) openWorkspace()
  countdownTimer = window.setInterval(() => {
    nowMs.value = Date.now()
  }, 1000)
  loadKeeperInfo()
  loadMyOrders()
  loadCurrentAttendance()
  connectChatEvents()
  loadWorkspaceUnread()
})

onUnmounted(() => {
  document.removeEventListener('keydown', onKeydown)
  if (countdownTimer) window.clearInterval(countdownTimer)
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

// ── 订单聊天事件流：对方发来消息时累加未读并把该订单顶到最前 ──
// token 失效时由 sseClosedByAuth 统一叫停，不再无限 401。
let chatEventSource = null
let chatReconnectTimer = null
let chatReconnectAttempts = 0
// 最多重连 5 次（2s/4s/8s/16s/30s），超过就停下，避免 token 失效后无限 401
const SSE_MAX_RECONNECT_ATTEMPTS = 5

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

function unreadForMe(message) {
  return message.read_wsh === 0 && message.to_user_id_wsh != null &&
    String(message.to_user_id_wsh) === String(authStore.user?.id_wsh)
}

/** 同步缓存里的已读状态，切回对话时无需重复提交。 */
async function markOrderRead(orderId) {
  const key = String(orderId)
  const messages = conversation.value.filter(unreadForMe)
  const count = unreadByOrder.value[key]?.count || 0
  if (count) {
    appStore.unread = Math.max(0, (appStore.unread || 0) - count)
    const next = { ...unreadByOrder.value }
    delete next[key]
    unreadByOrder.value = next
  }
  try {
    const result = await markConversationRead(key)
    if (result?.code === 200) messages.forEach(message => { message.read_wsh = 1 })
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

// 分页状态：我的订单、订单工作区各自维护游标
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
// 我的订单 / 工作区固定 20 条一页（后端只支持 20/50/100），配合状态分类逐页加载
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
  // 收宠和接走后，工作区的旧分类可能已失效，下次打开再加载。
  workspaceStatusSeq++
  workspaceLoaded.value = false
  clearSelectedOrder()
  await loadMyOrders()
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
      loadKeeperInfo()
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
  } catch (e) {
    // 后端带 message 的错误已由请求拦截器统一提示；这里只兜底网络错误等无响应场景
    if (!e?.response?.data?.message) appStore.addToast(e?.message || '动态上传失败，请重试', 'error')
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
  // 未读汇总可能加载失败，打开的会话仍能确认哪些消息发给了本人。
  if (unreadByOrder.value[id] || rows.some(unreadForMe)) markOrderRead(id)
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
/* ═══════════════════════════════════════════════════════
   照护师工作台 · Linear 风格
   复用 linear-workbench.css 的令牌（--ref-* / --radius-wobble / --font-cute）
   与外壳类名（.sidebar / .top-bar / .content-area / .btn / .badge），
   因此整体观感与管理员端、商家端工作台保持一致。
   ═══════════════════════════════════════════════════════ */

.kw-page {
  min-height: 100vh;
  color: var(--ref-ink);
  font-family: var(--ref-font-sans);
  font-size: 13px;
}

/* ── 左侧栏 ── */
.kw-sidebar .sidebar-logo {
  padding: 0 14px;
}

.kw-side-user {
  min-width: 0;
}

.kw-sidebar .sidebar-user .name {
  font-size: 13px;
  font-weight: 600;
}

.kw-sidebar .sidebar-user .role {
  margin-top: 1px;
  color: var(--ref-muted);
  font-size: 11.5px;
}

.kw-sidebar .sidebar-avatar {
  display: grid;
  width: 32px;
  height: 32px;
  flex: 0 0 32px;
  place-items: center;
  color: #fff;
  background: var(--ref-brand);
  border: 1px solid var(--ink-outline);
  border-radius: 50%;
  font-size: 13px;
  font-weight: 600;
}

.kw-nav {
  display: block;
  padding: 10px 8px;
}

.kw-nav-title {
  margin: 10px 0 4px;
  padding: 0 10px;
  color: var(--ref-muted);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.05em;
  text-transform: uppercase;
}

.kw-nav-title--account {
  margin-top: 20px;
}

.kw-nav .kw-nav-item {
  display: flex;
  width: 100%;
  min-height: 32px;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 6px 10px;
  color: var(--ref-ink-soft);
  background: transparent;
  border: 1px solid transparent;
  border-radius: 6px;
  font: inherit;
  font-size: 13px;
  font-weight: 500;
  text-align: left;
  text-decoration: none;
  cursor: pointer;
  transition: color 120ms ease, background-color 120ms ease, border-color 120ms ease;
}

.kw-nav .kw-nav-item:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

.kw-nav .kw-nav-item.is-active {
  color: var(--ref-brand);
  background: color-mix(in srgb, var(--ref-brand) 14%, transparent);
  border-color: color-mix(in srgb, var(--ref-brand) 26%, transparent);
  font-weight: 600;
}

.kw-nav-count {
  color: var(--ref-muted);
  font-size: 11px;
  font-variant-numeric: tabular-nums;
}

.kw-page .kw-footer {
  display: grid;
  gap: 2px;
}

.kw-page .kw-footer a,
.kw-page .kw-footer button {
  display: flex;
  width: 100%;
  min-height: 30px;
  align-items: center;
  padding: 5px 10px;
  color: var(--ref-ink-soft);
  background: transparent;
  border: 1px solid transparent;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  text-align: left;
  text-decoration: none;
  cursor: pointer;
  transition: color 120ms ease, background-color 120ms ease;
}

.kw-page .kw-footer a:hover,
.kw-page .kw-footer button:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

/* ── 顶栏 ── */
.kw-topbar {
  gap: 12px;
  padding: 0 20px;
}

.kw-topbar .keeper-crumb {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 6px;
  color: var(--ref-ink-soft);
  font-size: 13px;
  font-weight: 600;
  letter-spacing: -0.01em;
  white-space: nowrap;
}

.kw-topbar .keeper-crumb a {
  color: inherit;
  text-decoration: none;
}

.kw-topbar .keeper-crumb a:hover {
  color: var(--ref-ink);
}

.kw-topbar .keeper-crumb > span[aria-hidden] {
  color: var(--ref-muted);
  font-weight: 400;
}

.kw-topbar .keeper-crumb > span:last-child {
  color: var(--ref-ink);
}

.kw-identity {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 8px;
}

.kw-identity-text {
  min-width: 0;
  overflow: hidden;
  color: var(--ref-muted);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.kw-status-pill {
  flex: 0 0 auto;
}

.kw-att-btn {
  flex: 0 0 auto;
  height: 30px;
  padding: 0 10px;
  color: var(--ref-ink-soft);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  white-space: nowrap;
  cursor: pointer;
  transition: color 120ms ease, background-color 120ms ease, border-color 120ms ease;
}

.kw-att-btn:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
  border-color: color-mix(in srgb, var(--ref-ink) 20%, transparent);
}

.kw-theme-toggle,
.kw-menu-btn {
  display: none;
  width: 30px;
  height: 30px;
  flex: 0 0 auto;
  place-items: center;
  color: var(--ref-ink-soft);
  background: transparent;
  border: 1px solid transparent;
  border-radius: 6px;
  cursor: pointer;
  transition: color 120ms ease, background-color 120ms ease;
}

.kw-theme-toggle {
  display: grid;
}

.kw-theme-toggle:hover,
.kw-menu-btn:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

/* ── 内容区 ── */
.kw-content {
  padding: 20px 24px 28px;
}

.kw-shell {
  width: 100%;
  min-width: 0;
}

.kw-page-head {
  display: block;
  margin: 0 0 16px;
}

.kw-page-head .keeper-title {
  margin: 0;
  color: var(--ref-ink);
  font-size: 20px;
  font-weight: 650;
  letter-spacing: -0.03em;
  line-height: 1.25;
}

.kw-page-desc {
  margin: 4px 0 0;
  color: var(--ref-muted);
  font-size: 13px;
}

.kw-onboard {
  display: grid;
  justify-items: start;
  gap: 12px;
  padding: 20px;
  color: var(--ref-ink-soft);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: 8px;
  font-size: 13px;
}

.kw-card-label {
  margin: 0;
  color: var(--ref-ink);
  font-size: 14px;
  font-weight: 600;
}

.kw-onboard-text {
  margin: 0;
  color: var(--ref-muted);
  font-size: 13px;
}

/* ── 工具条 / 状态分类（与管理员端筛选按钮同款：选中实心紫罗兰） ── */
.kw-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px 12px;
  margin-bottom: 10px;
}

.kw-status-tabs {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.kw-status-tab {
  height: 30px;
  padding: 0 10px;
  color: var(--ref-ink-soft);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: 6px;
  font-size: 12.5px;
  font-weight: 500;
  white-space: nowrap;
  cursor: pointer;
  transition: color 120ms ease, background-color 120ms ease, border-color 120ms ease;
}

.kw-status-tab:hover {
  color: var(--ref-ink);
  border-color: color-mix(in srgb, var(--ref-ink) 22%, transparent);
}

.kw-status-tab.is-active {
  color: #fff;
  background: var(--ref-brand);
  border-color: var(--ref-brand);
  font-weight: 550;
}

.kw-stats {
  margin: 0;
  color: var(--ref-muted);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.kw-status-hint {
  min-height: 18px;
  margin: 0 0 8px;
  color: var(--ref-muted);
  font-size: 12px;
}

.kw-status-hint:empty {
  visibility: hidden;
}

.kw-load-more {
  display: flex;
  justify-content: center;
  margin-top: 12px;
}

.kw-empty-inline {
  margin: 40px 0;
  color: var(--ref-muted);
  font-size: 13px;
  text-align: center;
}

.kw-unread-badge {
  display: inline-grid;
  min-width: 16px;
  height: 16px;
  place-items: center;
  padding: 0 4px;
  color: #fff;
  background: var(--ref-danger);
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 600;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}

/* ── 订单工作区（左列表 + 右详情） ── */
.kw-workspace {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  height: calc(100vh - 172px);
  min-height: 520px;
  overflow: hidden;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: 8px;
}

.kw-ws-list {
  min-height: 0;
  overflow-y: auto;
  border-right: 1px solid var(--ref-line);
}

.kw-ws-list .kw-status-tabs {
  position: sticky;
  top: 0;
  z-index: 1;
  gap: 4px;
  margin: 0;
  padding: 10px 12px;
  background: var(--ref-surface);
  border-bottom: 1px solid var(--ref-line);
}

.kw-ws-list .kw-status-tab {
  height: 26px;
  padding: 0 8px;
  font-size: 12px;
}

.kw-ws-list .kw-status-hint {
  margin: 0;
  padding: 6px 12px 0;
}

.kw-ws-list .kw-empty-inline {
  margin: 28px 0;
}

.kw-ws-card {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px 12px;
  color: inherit;
  background: none;
  border: 0;
  text-align: left;
  cursor: pointer;
  transition: background-color 120ms ease;
}

.kw-ws-card + .kw-ws-card {
  border-top: 1px solid var(--ref-line);
}

.kw-ws-card:hover {
  background: color-mix(in srgb, var(--ref-sand) 70%, transparent);
}

.kw-ws-card.is-active {
  background: color-mix(in srgb, var(--ref-brand) 12%, transparent);
  box-shadow: inset 2px 0 0 var(--ref-brand);
}

.kw-ws-info {
  display: grid;
  min-width: 0;
  gap: 2px;
  line-height: 1.4;
}

.kw-ws-info > * {
  overflow: hidden;
  color: var(--ref-muted);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.kw-ws-info strong {
  color: var(--ref-ink);
  font-size: 13px;
  font-weight: 600;
}

.kw-ws-detail {
  display: flex;
  min-width: 0;
  min-height: 0;
  flex-direction: column;
  overflow-y: auto;
  padding: 18px 22px;
  overflow-wrap: anywhere;
}

.kw-ws-detail:focus {
  outline: none;
}

.kw-ws-detail > .kw-empty-inline {
  margin: auto;
}

.kw-ws-detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.kw-ws-detail-title {
  margin: 0;
  color: var(--ref-ink);
  font-size: 15px;
  font-weight: 600;
  letter-spacing: -0.01em;
}

.kw-ws-detail-sub {
  margin: 3px 0 0;
  color: var(--ref-muted);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.kw-ws-back {
  display: none;
  flex: 0 0 auto;
  height: 28px;
  padding: 0 10px;
  color: var(--ref-ink-soft);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: 6px;
  font-size: 12px;
  cursor: pointer;
}

.kw-seg {
  display: flex;
  align-items: center;
  gap: 2px;
  margin: 14px 0 12px;
  border-bottom: 1px solid var(--ref-line);
}

.kw-seg-btn {
  display: inline-flex;
  height: 32px;
  align-items: center;
  gap: 6px;
  padding: 0 10px;
  margin-bottom: -1px;
  color: var(--ref-ink-soft);
  background: none;
  border: 0;
  border-bottom: 2px solid transparent;
  font-size: 13px;
  cursor: pointer;
  transition: color 120ms ease;
}

.kw-seg-btn:hover {
  color: var(--ref-ink);
}

.kw-seg-btn.is-active {
  color: var(--ref-brand);
  border-color: currentColor;
  font-weight: 600;
}

/* ── 对话 ── */
.kw-chat {
  display: flex;
  min-height: 0;
  flex: 1;
  flex-direction: column;
  gap: 10px;
}

.kw-chat-box {
  display: flex;
  min-height: 140px;
  flex: 1;
  flex-direction: column;
  gap: 10px;
  overflow-y: auto;
  padding-right: 4px;
}

.kw-chat-empty {
  display: grid;
  justify-items: center;
  gap: 8px;
  margin: auto;
  color: var(--ref-muted);
  font-size: 13px;
}

.kw-msg-row {
  display: flex;
  align-items: flex-end;
  gap: 8px;
}

.kw-msg-row.is-me {
  flex-direction: row-reverse;
}

.kw-msg {
  max-width: 72%;
  padding: 8px 12px;
  background: var(--ref-sand);
  border: 1px solid var(--ref-line);
  border-radius: 10px;
  font-size: 13px;
  line-height: 1.6;
}

.kw-msg-row.is-me .kw-msg {
  background: color-mix(in srgb, var(--ref-brand) 18%, var(--ref-surface));
  border-color: color-mix(in srgb, var(--ref-brand) 32%, transparent);
}

.kw-msg-text {
  margin: 0;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.kw-msg-photo {
  display: block;
  width: min(220px, 100%);
  max-height: 200px;
  object-fit: contain;
  border-radius: 6px;
}

.kw-msg-time {
  flex: 0 0 auto;
  color: var(--ref-muted);
  font-size: 11px;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.kw-chat-input {
  padding: 10px 12px;
  background: var(--ref-canvas);
  border: 1px solid var(--ref-line);
  border-radius: 8px;
  transition: border-color 120ms ease, box-shadow 120ms ease;
}

.kw-chat-input:focus-within {
  border-color: var(--ref-brand);
  box-shadow: 0 0 0 2px color-mix(in srgb, var(--ref-brand) 20%, transparent);
}

.kw-input {
  display: block;
  width: 100%;
  min-height: 0;
  padding: 0;
  color: var(--ref-ink);
  background: transparent;
  border: 0;
  outline: none;
  font: inherit;
  font-size: 13px;
  line-height: 1.6;
  resize: none;
}

.kw-input::placeholder {
  color: var(--ref-muted);
}

.kw-chat-sendbar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
}

.kw-chat-hint {
  margin-left: auto;
  color: var(--ref-muted);
  font-size: 11px;
}

.kw-photo-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 8px;
}

.kw-photo-list button {
  padding: 3px;
  color: var(--ref-muted);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: 6px;
  font-size: 12px;
  cursor: pointer;
}

.kw-photo-list img {
  width: 40px;
  height: 40px;
  object-fit: cover;
  vertical-align: middle;
  border-radius: 4px;
}

/* ── 手机端抽屉 ── */
.kw-drawer-overlay {
  position: fixed;
  inset: 0;
  z-index: var(--z-modal);
  background: rgba(0, 0, 0, 0.62);
}

.kw-drawer {
  display: flex;
  width: min(280px, 84vw);
  height: 100vh;
  flex-direction: column;
  overflow-y: auto;
  background: var(--ref-surface);
  border-right: 1px solid var(--ref-line);
}

.kw-drawer .drawer-head {
  display: flex;
  min-height: var(--header-height);
  align-items: center;
  justify-content: space-between;
  padding: 0 12px 0 14px;
  border-bottom: 1px solid var(--ref-line);
}

.kw-drawer .drawer-brand {
  font-size: 14px;
  font-weight: 650;
  letter-spacing: -0.02em;
}

.kw-drawer .sidebar-nav {
  flex: 1;
}

.kw-drawer-close {
  display: grid;
  width: 28px;
  height: 28px;
  place-items: center;
  color: var(--ref-ink-soft);
  background: transparent;
  border: 0;
  border-radius: 6px;
  cursor: pointer;
}

.kw-drawer-close:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

/* ═══════════════════════════════════════════════════════
   子组件（KeeperOrdersTab / KeeperDailyTab / 考勤面板 / 弹窗）的 Linear 化覆盖
   ═══════════════════════════════════════════════════════ */

.kw-page .btn {
  height: 32px;
  min-height: 32px;
  gap: 6px;
  padding: 0 12px;
  color: var(--ref-ink);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: 6px;
  box-shadow: none;
  font-size: 13px;
  font-weight: 550;
  transition: color 120ms ease, background-color 120ms ease, border-color 120ms ease;
}

.kw-page .btn:hover:not(:disabled),
.kw-page .btn:active:not(:disabled) {
  transform: none;
}

.kw-page .btn:hover:not(:disabled) {
  background: var(--ref-sand);
}

.kw-page .btn-sm {
  height: 28px;
  min-height: 28px;
  padding: 0 10px;
  font-size: 12px;
}

.kw-page .btn-primary {
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border-color: var(--ref-brand);
}

.kw-page .btn-primary:hover:not(:disabled) {
  color: var(--ref-on-brand);
  background: var(--ref-brand-deep);
  border-color: var(--ref-brand-deep);
}

.kw-page .btn-outline,
.kw-page .btn-secondary {
  color: var(--ref-ink);
  background: var(--ref-surface);
  border-color: var(--ref-line);
}

.kw-page .btn-outline:hover:not(:disabled),
.kw-page .btn-secondary:hover:not(:disabled) {
  color: var(--ref-ink);
  background: var(--ref-sand);
  border-color: color-mix(in srgb, var(--ref-ink) 22%, transparent);
}

.kw-page .btn-success {
  color: var(--ref-canvas);
  background: var(--ref-success);
  border-color: var(--ref-success);
}

.kw-page .btn-success:hover:not(:disabled) {
  color: var(--ref-canvas);
  background: color-mix(in srgb, var(--ref-success) 86%, #000);
  border-color: color-mix(in srgb, var(--ref-success) 86%, #000);
}

.kw-page .btn-danger {
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 10%, var(--ref-surface));
  border-color: color-mix(in srgb, var(--ref-danger) 34%, transparent);
}

.kw-page .btn-danger:hover:not(:disabled) {
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 18%, var(--ref-surface));
  border-color: color-mix(in srgb, var(--ref-danger) 45%, transparent);
}

.kw-page .btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 我的订单卡片（KeeperOrdersTab） */
.kw-page :deep(.order-list) {
  overflow: hidden;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: 8px;
}

.kw-page :deep(.order-card) {
  display: grid;
  grid-template-columns: 40px minmax(180px, 1fr) minmax(220px, 1.25fr) auto;
  align-items: center;
  column-gap: 16px;
  row-gap: 8px;
  padding: 14px 16px;
  transition: background-color 120ms ease;
}

.kw-page :deep(.order-card + .order-card) {
  border-top: 1px solid var(--ref-line);
}

.kw-page :deep(.order-card:hover) {
  background: color-mix(in srgb, var(--ref-sand) 55%, transparent);
}

.kw-page :deep(.order-card__header) {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.kw-page :deep(.order-card__header h3) {
  margin: 0 0 2px;
  color: var(--ref-ink);
  font-size: 13.5px;
  font-weight: 600;
  letter-spacing: -0.01em;
}

.kw-page :deep(.order-no),
.kw-page :deep(.order-grid),
.kw-page :deep(.order-waiting-note) {
  color: var(--ref-muted);
  font-size: 12px;
  line-height: 1.6;
  font-variant-numeric: tabular-nums;
}

.kw-page :deep(.order-grid) {
  display: grid;
  gap: 2px;
}

.kw-page :deep(.order-grid > :first-child) {
  margin-bottom: 2px;
  color: var(--ref-ink);
  font-size: 13px;
}

.kw-page :deep(.order-actions) {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 6px;
}

.kw-page :deep(.order-actions .btn-primary),
.kw-page :deep(.order-actions .btn-success) {
  order: 1;
}

.kw-page :deep(.payment-countdown) {
  display: flex;
  grid-column: 2 / -1;
  grid-row: 2;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
  padding: 8px 10px;
  color: var(--ref-ink-soft);
  background: color-mix(in srgb, var(--ref-warning) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-warning) 30%, transparent);
  border-radius: 6px;
  font-size: 12px;
}

.kw-page :deep(.payment-countdown span),
.kw-page :deep(.payment-countdown small) {
  color: var(--ref-muted);
}

.kw-page :deep(.payment-countdown strong) {
  color: var(--ref-warning);
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
  font-variant-numeric: tabular-nums;
}

.kw-page :deep(.loading) {
  padding: 44px 20px;
  color: var(--ref-muted);
  font-size: 13px;
  text-align: center;
}

.kw-page :deep(.empty-state) {
  padding: 56px 20px;
  color: var(--ref-muted);
  text-align: center;
}

.kw-page :deep(.empty-state h3) {
  margin: 0 0 6px;
  color: var(--ref-ink);
  font-family: var(--ref-font-sans);
  font-size: 14px;
  font-weight: 600;
}

.kw-page :deep(.start-photo) {
  width: 100%;
  max-height: 42vh;
  object-fit: contain;
  background: var(--ref-sand);
  border: 1px solid var(--ref-line);
  border-radius: 8px;
}

/* 表单控件 */
.kw-page :deep(.form-control) {
  width: 100%;
  min-height: 34px;
  padding: 0 10px;
  color: var(--ref-ink);
  background: var(--ref-canvas);
  border: 1px solid var(--ref-line);
  border-radius: 6px;
  font-size: 13px;
  transition: border-color 120ms ease, box-shadow 120ms ease;
}

.kw-page :deep(.form-control:focus) {
  outline: none;
  border-color: var(--ref-brand);
  box-shadow: 0 0 0 2px color-mix(in srgb, var(--ref-brand) 20%, transparent);
}

.kw-page :deep(textarea.form-control) {
  min-height: 88px;
  padding: 8px 10px;
  line-height: 1.6;
  resize: vertical;
}

.kw-page :deep(.code-input) {
  max-width: 180px;
  height: 44px;
  font-size: 20px;
  letter-spacing: 4px;
  text-align: center;
  font-variant-numeric: tabular-nums;
}

.kw-page :deep(.modal-hint) {
  margin: 0;
  color: var(--ref-muted);
  font-size: 12.5px;
  line-height: 1.6;
}

.kw-page :deep(.dialog-body) {
  display: grid;
  gap: 12px;
}

/* 照护动态 / 异常上报（KeeperDailyTab + CareTimeline） */
.kw-page :deep(.daily-tools) {
  gap: 10px;
}

.kw-page :deep(.daily-tools span) {
  color: var(--ref-muted);
  font-size: 12px;
}

.kw-page :deep(.daily-editor) {
  gap: 10px;
  padding: 14px 0 4px;
}

.kw-page :deep(.record-tabs) {
  gap: 16px;
}

.kw-page :deep(.record-tabs button) {
  padding: 4px 2px;
  color: var(--ref-muted);
  font-size: 12.5px;
}

.kw-page :deep(.record-tabs [aria-pressed="true"]) {
  color: var(--ref-brand);
  border-color: currentColor;
  font-weight: 600;
}

.kw-page :deep(.draft-photos img) {
  border-radius: 6px;
}

.kw-page :deep(.remove-photo) {
  top: 4px;
  right: 4px;
  width: 22px;
  height: 22px;
  background: rgba(12, 13, 17, 0.72);
  font-size: 15px;
}

.kw-page :deep(.timeline-item) {
  margin-top: 16px;
  padding-top: 16px;
}

.kw-page :deep(.timeline-item strong) {
  font-size: 13.5px;
  font-weight: 600;
}

.kw-page :deep(.timeline-item time) {
  font-size: 12px;
}

.kw-page :deep(.timeline-item p) {
  margin: 6px 0 12px;
  color: var(--ref-ink-soft);
  font-size: 13px;
  line-height: 1.7;
}

.kw-page :deep(.daily-empty) {
  margin: 40px auto;
  color: var(--ref-muted);
  font-size: 13px;
}

.kw-page :deep(.care-gallery button) {
  border-radius: 8px;
}

/* 考勤面板（只在对话框里出现） */
.kw-page :deep(.attendance-panel) {
  display: grid;
  gap: 10px;
  margin: 0;
  padding: 0;
  background: transparent;
  border: 0;
  border-radius: 0;
}

.kw-page :deep(.attendance-main) {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.kw-page :deep(.attendance-main h3) {
  margin: 0;
  color: var(--ref-ink);
  font-size: 15px;
  font-weight: 600;
}

.kw-page :deep(.attendance-meta),
.kw-page :deep(.attendance-address) {
  margin: 4px 0 0;
  color: var(--ref-muted);
  font-size: 12px;
  line-height: 1.6;
}

.kw-page :deep(.attendance-records) {
  display: grid;
  gap: 6px;
  padding-top: 10px;
  border-top: 1px solid var(--ref-line);
}

.kw-page :deep(.attendance-record) {
  display: grid;
  grid-template-columns: 1fr 1fr 72px;
  gap: 8px;
  color: var(--ref-muted);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

/* 弹窗（AppDialog 渲染在本页 DOM 内，继承 Linear 令牌） */
.kw-page :deep(.app-dialog-overlay) {
  background: rgba(0, 0, 0, 0.62);
}

.kw-page :deep(.app-dialog) {
  padding: 18px;
  border: 1px solid var(--ref-line);
  border-radius: 10px;
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.5);
}

.kw-page :deep(.app-dialog__header) {
  margin-bottom: 14px;
}

.kw-page :deep(.app-dialog__header h2) {
  font-size: 15px;
  font-weight: 600;
}

.kw-page :deep(.app-dialog__description) {
  margin-top: 4px;
  color: var(--ref-muted);
  font-size: 12.5px;
}

.kw-page :deep(.app-dialog__close) {
  width: 28px;
  height: 28px;
  border-radius: 6px;
}

.kw-page :deep(.app-dialog__close:hover) {
  background: var(--ref-sand);
}

.kw-page :deep(.app-dialog__body) {
  color: var(--ref-ink-soft);
  font-size: 13px;
}

.kw-page :deep(.app-dialog__footer) {
  gap: 8px;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid var(--ref-line);
}

/* ── 响应式 ── */
@media (max-width: 960px) {
  .kw-sidebar {
    display: none;
  }

  .kw-menu-btn {
    display: grid;
  }

  .kw-topbar {
    padding: 0 14px;
  }

  .kw-content {
    padding: 16px;
  }
}

@media (max-width: 900px) {
  .kw-workspace {
    grid-template-columns: minmax(0, 1fr);
    height: auto;
    min-height: 0;
  }

  .kw-workspace.has-selection .kw-ws-list,
  .kw-workspace:not(.has-selection) .kw-ws-detail {
    display: none;
  }

  .kw-ws-list {
    border-right: 0;
  }

  .kw-ws-detail {
    min-height: 60vh;
  }

  .kw-ws-back {
    display: inline-block;
  }

  .kw-page :deep(.order-grid) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .kw-identity-text {
    display: none;
  }

  .kw-page :deep(.order-card) {
    grid-template-columns: 40px minmax(0, 1fr);
    padding: 12px;
  }

  .kw-page :deep(.order-card > .badge) {
    grid-column: 1 / -1;
    justify-self: start;
  }

  .kw-page :deep(.order-grid) {
    grid-column: 1 / -1;
    grid-template-columns: minmax(0, 1fr);
  }

  .kw-page :deep(.order-actions) {
    grid-column: 1 / -1;
    justify-content: flex-start;
  }

  .kw-page :deep(.payment-countdown) {
    grid-column: 1 / -1;
  }

  .kw-page :deep(.attendance-main) {
    align-items: flex-start;
    flex-direction: column;
  }

  .kw-page :deep(.attendance-record) {
    grid-template-columns: 1fr;
  }

  .kw-chat-hint {
    display: none;
  }

  .kw-chat-sendbar .btn-primary {
    margin-left: auto;
  }

  .kw-ws-detail {
    padding: 14px 16px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .kw-msg,
  .kw-ws-card,
  .kw-status-tab,
  .kw-nav-item {
    animation: none !important;
    transition: none;
  }
}
</style>
