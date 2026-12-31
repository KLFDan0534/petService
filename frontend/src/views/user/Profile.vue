<template>
  <div class="profile-page section-stack">
    <PageHeader title="个人中心" />

    <LoadingSpinner v-if="loading" text="正在加载个人中心…" />

    <EmptyState
      v-else-if="loadError"
      icon="!"
      title="个人中心加载失败"
      :description="loadError"
    >
      <button type="button" class="btn btn-primary" @click="reloadAll">重新加载</button>
    </EmptyState>

    <div v-else class="profile-layout">
      <aside class="profile-sidebar">
        <section class="profile-card" aria-label="个人资料">
          <div class="profile-card__main">
            <div class="profile-identity">
              <button
                type="button"
                class="profile-avatar"
                :disabled="avatarUploading || submitting"
                aria-label="更换头像"
                @click="triggerAvatarInput"
              >
                <img
                  v-if="avatarUrl"
                  :src="avatarUrl"
                  :alt="`${displayName} 的头像`"
                  class="profile-avatar__img"
                  @error="avatarFailed"
                >
                <span v-else class="profile-avatar__initial">{{ avatarInitial }}</span>
                <span class="profile-avatar__overlay" aria-hidden="true">
                  <AppIcon><Camera /></AppIcon>
                </span>
                <span v-if="avatarUploading" class="profile-avatar__busy" aria-hidden="true">上传中</span>
              </button>
              <input
                ref="avatarInputRef"
                type="file"
                accept="image/*"
                class="ph-avatar-file"
                tabindex="-1"
                @change="onAvatarFile"
              >

              <div class="profile-copy">
                <h2 class="profile-name">{{ displayName }}</h2>
                <div class="profile-tags">
                  <MemberPill
                    v-if="memberTag"
                    :name="memberTag.name"
                    :level="memberTag.level"
                  />
                  <span v-for="role in roleTags" :key="role" class="tag-pill">{{ roleLabel(role) }}</span>
                </div>
                <p class="profile-meta">
                  <span v-if="profile.username_wsh">@{{ profile.username_wsh }}</span>
                  <span v-if="joinedLabel">{{ joinedLabel }}</span>
                </p>
              </div>
            </div>

            <div class="profile-actions">
              <button type="button" class="btn btn-primary btn-sm" @click="openEditDialog">编辑资料</button>
              <router-link to="/profile/account" class="btn btn-secondary btn-sm">账户与安全</router-link>
            </div>
          </div>

          <div v-if="activeStay" class="profile-stay">
            <p class="profile-stay__text">
              <span class="profile-stay__dot" aria-hidden="true"></span>
              <span class="profile-stay__trunc">
                <strong>{{ activeStay.pet_name_wsh || '你的宠物' }}</strong>
                正在 {{ activeStay.merchant_name_wsh || '门店' }}
                <span aria-hidden="true">·</span>
                {{ statusLabel(activeStay.status_wsh) }}
              </span>
            </p>
            <router-link to="/orders" class="profile-stay__link">查看服务动态</router-link>
          </div>
        </section>

        <section id="wallet" class="wallet-card" aria-label="账户余额">
          <div>
            <p class="wallet-card__label">可用余额</p>
            <p class="wallet-card__amount">
              <span class="wallet-card__yen">¥</span>
              <span>{{ formatMoney(walletAvailable) }}</span>
            </p>
            <dl class="wallet-card__stats">
              <div>
                <dt>账户总额</dt>
                <dd>¥ {{ formatMoney(wallet.balance_wsh) }}</dd>
              </div>
              <div>
                <dt>冻结金额</dt>
                <dd>¥ {{ formatMoney(wallet.frozen_amount_wsh) }}</dd>
              </div>
            </dl>
          </div>
          <div class="wallet-card__actions">
            <button type="button" class="btn btn-primary btn-sm" @click="openRecharge">充值</button>
            <router-link to="/wallet" class="wallet-card__link">
              查看钱包
            </router-link>
          </div>
        </section>
      </aside>

      <div class="profile-main">
        <section class="service-section" aria-label="我的服务">
          <header class="profile-section-heading">
            <h2>我的服务</h2>
          </header>

          <div class="service-panel">
            <div class="service-heroes">
              <router-link
                v-for="card in heroCards"
                :key="card.key"
                :to="card.to"
                class="service-hero"
              >
                <span class="service-hero__title">
                  <AppIcon aria-hidden="true"><component :is="card.icon" /></AppIcon>
                  <strong>{{ card.title }}</strong>
                </span>
                <span class="service-hero__desc">{{ card.desc }}</span>
                <span class="service-hero__foot">
                  <span>{{ card.footLabel }}</span>
                  <strong>{{ card.footVal }}</strong>
                </span>
              </router-link>
            </div>

            <nav class="service-tiles" aria-label="更多入口">
              <router-link
                v-for="entry in serviceEntries"
                :key="entry.key"
                :to="entry.to"
                class="service-tile"
              >
                <span class="service-tile__icon">
                  <AppIcon aria-hidden="true"><component :is="entry.icon" /></AppIcon>
                </span>
                <span class="service-tile__copy">
                  <strong>{{ entry.label }}</strong>
                  <span>{{ entry.desc }}</span>
                </span>
              </router-link>
            </nav>
          </div>
        </section>

        <section class="benefits-section" aria-label="权益与入口">
          <header class="profile-section-heading">
            <h2>权益与入口</h2>
          </header>

          <div class="benefit-grid">
            <router-link
              v-for="action in memberActions"
              :key="action.key"
              :to="action.to"
              class="benefit-card"
            >
              <span class="benefit-card__body">
                <strong class="benefit-card__title">
                  <AppIcon aria-hidden="true"><component :is="action.icon" /></AppIcon>
                  {{ action.label }}
                </strong>
                <span>
                  {{ action.key === 'membership' && memberTag
                    ? `${memberTag.name} · 会员有效期内`
                    : action.desc }}
                </span>
              </span>
            </router-link>
          </div>
        </section>
      </div>
    </div>

    <AppDialog
      :visible="editDialogOpen"
      title="编辑资料"
      description="更新昵称、性别或头像，保存后立即生效。"
      :width="500"
      :show-close="!submitting"
      :close-on-overlay="!submitting"
      @close="closeEditDialog"
    >
      <div class="dialog-form">
        <div class="dialog-avatar-row">
          <button
            type="button"
            class="dialog-avatar"
            :disabled="avatarUploading || submitting"
            aria-label="更换头像"
            @click="triggerAvatarInput"
          >
            <img v-if="avatarUrl" :src="avatarUrl" alt="头像" @error="avatarFailed">
            <span v-else>{{ avatarInitial }}</span>
            <span class="dialog-avatar__overlay" aria-hidden="true">
              <AppIcon><Camera /></AppIcon>
            </span>
            <span v-if="avatarUploading" class="dialog-avatar__busy" aria-hidden="true">上传中</span>
          </button>
          <p class="dialog-avatar__hint">点击头像上传，支持 JPG / PNG，不超过 5MB</p>
        </div>

        <div class="dialog-field">
          <label for="dlg-nickname">昵称</label>
          <input id="dlg-nickname" v-model="editDraft.nickname_wsh" placeholder="请输入昵称">
        </div>
        <div class="dialog-field">
          <label for="dlg-gender">性别</label>
          <select id="dlg-gender" v-model.number="editDraft.gender_wsh">
            <option :value="1">男</option>
            <option :value="2">女</option>
          </select>
        </div>
      </div>
      <template #footer>
        <button type="button" class="btn btn-secondary" :disabled="submitting" @click="closeEditDialog">取消</button>
        <button
          type="button"
          class="btn btn-primary"
          :disabled="submitting || avatarUploading"
          @click="submitProfileEdit"
        >
          {{ submitting ? '保存中...' : '保存修改' }}
        </button>
      </template>
    </AppDialog>

    <AppDialog
      :visible="rechargeDialogOpen"
      title="余额充值"
      description="充值成功后余额即时到账，并生成对应充值记录。"
      :width="440"
      :show-close="!rechargeSubmitting"
      :close-on-overlay="!rechargeSubmitting"
      @close="closeRechargeDialog"
    >
      <div class="dialog-form">
        <div class="dialog-balance">
          <span>当前余额</span>
          <strong>¥ {{ formatMoney(wallet.balance_wsh) }}</strong>
          <small>冻结金额 ¥ {{ formatMoney(wallet.frozen_amount_wsh) }}</small>
        </div>
        <div class="dialog-field">
          <label for="dlg-recharge-amount">充值金额 (¥)</label>
          <input
            id="dlg-recharge-amount"
            v-model="rechargeAmount"
            type="number"
            min="0.01"
            step="0.01"
            placeholder="输入金额"
            :disabled="rechargeSubmitting"
          >
        </div>
        <div class="dialog-field">
          <label for="dlg-recharge-method">支付方式</label>
          <select id="dlg-recharge-method" v-model="rechargeMethod" :disabled="rechargeSubmitting">
            <option value="wechat">微信支付</option>
            <option value="alipay">支付宝</option>
            <option value="bank">银行卡</option>
          </select>
        </div>
        <p class="dialog-note">金额不能为 0 或负数。支付方式仅用于记录本次充值来源。</p>
      </div>
      <template #footer>
        <button
          type="button"
          class="btn btn-secondary"
          :disabled="rechargeSubmitting"
          @click="closeRechargeDialog"
        >
          取消
        </button>
        <button
          type="button"
          class="btn btn-primary"
          :disabled="rechargeSubmitting"
          @click="submitRecharge"
        >
          {{ rechargeSubmitting ? '充值中...' : '确认充值' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import {
  Camera,
  Collection,
  Medal,
  Phone,
  Shop,
  Star,
  Ticket,
  Warning,
} from '@element-plus/icons-vue'
import { useAvatar } from '@/composables/useAvatar'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { getCurrentUser, updateCurrentUser } from '@/api/auth'
import { uploadFileToDirectory } from '@/api/file'
import { getMyWallet, rechargeWallet } from '@/api/wallet'
import { getUserStatistics } from '@/api/statistics'
import { getOrders } from '@/api/order'
import { getMyMembership } from '@/api/membership'
import { getPage as getFavoritePage } from '@/services/favoriteService'
import PageHeader from '@/components/common/PageHeader.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MemberPill from '@/components/membership/MemberPill.vue'
import { isActiveMembership, memberName } from '@/domain/MembershipTier'

const authStore = useAuthStore()
const appStore = useAppStore()

/* status vocabulary (mirrors Orders/orderMeta) */
const ORDER_STATUS_LABEL = {
  pending: '待付款', paid: '已支付', confirmed: '待接收', received: '已接收',
  in_progress: '服务中', completed: '已完成', cancelled: '已取消', refunding: '退款中', refunded: '已退款',
}
const ACTIVE_STATUSES = ['pending', 'paid', 'confirmed', 'received', 'in_progress']
const STAYING_STATUSES = ['received', 'in_progress']
const NON_BILLED = ['pending', 'cancelled', 'refunded']

const ROLE_LABEL = {
  OWNER: '宠物家长', USER: '宠物家长', MERCHANT: '商家', KEEPER: '照护师',
  CS: '客服', CUSTOMER_SERVICE: '客服', ADMIN: '管理员',
}
function roleLabel(role) { return ROLE_LABEL[String(role).toUpperCase()] || role }

function statusLabel(status) {
  return ORDER_STATUS_LABEL[String(status ?? '')] || status || '未知状态'
}

function formatMoney(value) {
  const n = Number(value || 0)
  return Number.isFinite(n)
    ? n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    : '0.00'
}
function orderAmount(order) {
  return Number(order.final_amount_wsh || order.total_amount_wsh || 0) || 0
}
function normalizeList(data) {
  if (Array.isArray(data)) return data
  if (Array.isArray(data?.list)) return data.list
  return []
}

/* state */
const loading = ref(true)
const loadError = ref('')
const submitting = ref(false)
const avatarUploading = ref(false)
const avatarInputRef = ref(null)

const profile = reactive({
  username_wsh: '', nickname_wsh: '', phone_wsh: '', avatar_wsh: '', gender_wsh: 0,
  email_wsh: '', real_name_wsh: '', id_card_no_wsh: '', real_name_status_wsh: 0,
  payment_password_set_wsh: false, created_at_wsh: '',
})
const stats = ref({ pets_wsh: 0, active_orders_wsh: 0, completed_orders_wsh: 0, total_spent_wsh: 0 })
const wallet = ref({})
const orders = ref([])
const membership = ref(null)
/* 收藏总数：只给「我的收藏」入口卡做计数，取不到就显示 0 */
const favoriteTotal = ref(0)

/* dialogs */
const editDialogOpen = ref(false)
/* 编辑弹窗的草稿：只有点“保存修改”并成功后才写回 profile，避免切换选项就改掉页面数据 */
const editDraft = reactive({ nickname_wsh: '', gender_wsh: 0 })
const rechargeDialogOpen = ref(false)
const rechargeAmount = ref('')
const rechargeMethod = ref('wechat')
const rechargeSubmitting = ref(false)
let rechargeRequestId = ''
let rechargeRequestAmount = ''

/* computed */
const { avatarUrl, avatarFailed } = useAvatar(() => profile.avatar_wsh || authStore.user?.avatar_wsh || '')
const displayName = computed(() => profile.nickname_wsh || authStore.user?.nickname_wsh || authStore.user?.username_wsh || '宠物家长')
const avatarInitial = computed(() => displayName.value.slice(0, 1).toUpperCase())
const joinedLabel = computed(() => {
  const value = profile.created_at_wsh || authStore.user?.created_at_wsh
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return `${date.getFullYear()} 年 ${date.getMonth() + 1} 月加入`
})
const roleTags = computed(() => {
  const roles = authStore.user?.roles_wsh?.length ? authStore.user.roles_wsh : ['OWNER']
  return roles
})

/**
 * 会员胶囊：只有会员生效时才渲染（没有会员不占位、不写「未开通」）。
 * 名字取后端套餐名，等级只认 level_wsh —— 颜色与徽记都按等级取，不按名字猜。
 */
const memberTag = computed(() => {
  if (!isActiveMembership(membership.value)) return null
  const name = memberName(membership.value)
  if (!name) return null
  return {
    name,
    level: membership.value?.level_wsh ?? 1,
  }
})

const activeStay = computed(() =>
  orders.value.find(o => STAYING_STATUSES.includes(String(o.status_wsh))) ?? null
)

const summary = computed(() => {
  const list = orders.value
  const billed = list.filter(o => !NON_BILLED.includes(String(o.status_wsh)))
  return {
    pets_wsh: stats.value.pets_wsh ?? 0,
    active_orders_wsh: stats.value.active_orders_wsh ?? list.filter(o => ACTIVE_STATUSES.includes(String(o.status_wsh))).length,
    completed_orders_wsh: stats.value.completed_orders_wsh ?? list.filter(o => o.status_wsh === 'completed').length,
    total_spent_wsh: stats.value.total_spent_wsh ?? billed.reduce((total, o) => total + orderAmount(o), 0),
  }
})

const walletAvailable = computed(() =>
  Math.max(Number(wallet.value.balance_wsh || 0) - Number(wallet.value.frozen_amount_wsh || 0), 0)
)

/* 我的服务：两张主卡（顺序即展示顺序：宠物在前、订单在后） */
const heroCards = computed(() => [
  {
    key: 'pets', to: '/pets', icon: Collection, title: '我的宠物',
    desc: '疫苗 · 健康 · 照护记录',
    footLabel: '在册宠物', footVal: `${summary.value.pets_wsh} 只`,
  },
  {
    key: 'orders', to: '/orders', icon: Ticket, title: '我的订单',
    desc: `${summary.value.active_orders_wsh} 张进行中 · 已完成 ${summary.value.completed_orders_wsh} 次`,
    footLabel: '累计照护投入', footVal: `¥ ${formatMoney(summary.value.total_spent_wsh)}`,
  },
])

/* 次要入口 */
const serviceEntries = computed(() => [
  { key: 'tickets', label: '我的投诉', desc: '向平台投诉并查看处理结果', to: '/tickets', icon: Warning },
  { key: 'reviews', label: '我的评价', desc: '我评过的服务', to: '/my-reviews', icon: Star },
  { key: 'favorites', label: '我的收藏', desc: `已收藏 ${favoriteTotal.value} 项`, to: '/favorites', icon: Star },
  { key: 'contacts', label: '联系方式', desc: '预约联系人和电话', to: '/contacts', icon: Phone },
  { key: 'identity', label: '身份与服务', desc: '商家 · 照护师 · 客服', to: '/profile/identity', icon: Shop },
])

/* 会员权益：只留会员中心与优惠券，顺序按重要度排，不再靠 filter+reverse 猜顺序 */
const memberActions = [
  { key: 'membership', label: '会员中心', desc: '套餐、有效期与会员订单', to: '/membership', icon: Medal },
  { key: 'coupons', label: '我的优惠券', desc: '可领取与已拥有的券', to: '/coupons', icon: Ticket },
]

/* data loading */
async function loadDashboard() {
  loading.value = true
  loadError.value = ''
  try {
    await Promise.all([
      getCurrentUser(),
      getUserStatistics(),
    ]).then(([ur, sr]) => {
      if (ur.code === 200) syncUser(ur.data)
      if (sr.code === 200) stats.value = sr.data
    })
  } catch (e) {
    loadError.value = '无法连接账户服务，请稍后重试。'
  } finally {
    loading.value = false
  }
  void loadCommunity()
}

async function loadCommunity() {
  const tasks = [
    loadWallet(),
    loadOrders(),
    loadMembership(),
    loadFavoriteTotal(),
  ]
  await Promise.all(tasks.map(t => t.catch(() => {})))
}

/** 会员状态只用来点亮名字旁边的胶囊，取不到就当没有会员，不影响页面其它部分 */
async function loadMembership() {
  try {
    const res = await getMyMembership()
    if (res?.code === 200) membership.value = res.data || null
  } catch (e) { membership.value = null }
}

async function loadOrders() {
  try {
    const res = await getOrders()
    if (res?.code === 200) orders.value = normalizeList(res.data)
  } catch (e) { orders.value = [] }
}

/** 收藏入口的计数，只取 total，不拉列表；失败静默为 0，不打断页面 */
async function loadFavoriteTotal() {
  try {
    const data = await getFavoritePage({ page: 1, size: 1 })
    favoriteTotal.value = Number(data?.total || 0)
  } catch (e) { favoriteTotal.value = 0 }
}

async function loadWallet() {
  try {
    const res = await getMyWallet()
    if (res.code === 200 && res.data) wallet.value = res.data
  } catch (e) {}
}

async function reloadAll() {
  await loadDashboard()
}

/* actions */
function openEditDialog() {
  editDraft.nickname_wsh = profile.nickname_wsh || ''
  editDraft.gender_wsh = Number(profile.gender_wsh || 0)
  editDialogOpen.value = true
}

function closeEditDialog() {
  if (!submitting.value) editDialogOpen.value = false
}

function triggerAvatarInput() { avatarInputRef.value?.click() }
function onAvatarFile(event) {
  const file = event.target.files?.[0]
  if (file) void uploadAvatar(file)
  event.target.value = ''
}
async function uploadAvatar(file) {
  if (avatarUploading.value || submitting.value) return
  if (!file.type.startsWith('image/')) { appStore.addToast('请选择图片文件', 'error'); return }
  if (file.size > 5 * 1024 * 1024) { appStore.addToast('头像需小于 5MB', 'error'); return }
  avatarUploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    const r = await uploadFileToDirectory('avatars', formData)
    if (r.code !== 200 || !r.data?.url_wsh) throw new Error('上传失败')
    const avatar_wsh = r.data.url_wsh
    const updateRes = await updateCurrentUser({ avatar_wsh })
    if (updateRes.code !== 200) throw new Error('保存失败')
    syncUser({ ...updateRes.data, avatar_wsh })
    appStore.addToast('头像上传成功', 'success')
  } catch (error) { appStore.addToast('头像上传失败', 'error') } finally { avatarUploading.value = false }
}

async function submitProfileEdit() {
  if (submitting.value || avatarUploading.value) return
  submitting.value = true
  try {
    const payload = {
      nickname_wsh: editDraft.nickname_wsh,
      avatar_wsh: profile.avatar_wsh,
      gender_wsh: editDraft.gender_wsh,
    }
    const r = await updateCurrentUser(payload)
    if (r.code === 200) {
      appStore.addToast('保存成功', 'success')
      syncUser(r.data || { ...profile, ...payload })
      editDialogOpen.value = false
    }
  } catch (e) { appStore.addToast('保存失败', 'error') } finally { submitting.value = false }
}

function openRecharge() {
  if (rechargeSubmitting.value) return
  rechargeAmount.value = ''
  rechargeMethod.value = 'wechat'
  rechargeDialogOpen.value = true
}

function closeRechargeDialog() {
  if (!rechargeSubmitting.value) rechargeDialogOpen.value = false
}

async function submitRecharge() {
  if (rechargeSubmitting.value) return
  if (!rechargeAmount.value || Number(rechargeAmount.value) <= 0) {
    appStore.addToast('请输入大于 0 的充值金额', 'warning'); return
  }
  const amount = Number(Number(rechargeAmount.value).toFixed(2))
  if (!rechargeRequestId || rechargeRequestAmount !== String(amount)) {
    rechargeRequestId = `recharge-fe-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
    rechargeRequestAmount = String(amount)
  }
  rechargeSubmitting.value = true
  try {
    const res = await rechargeWallet({ amount_wsh: amount, request_id_wsh: rechargeRequestId })
    if (res.code === 200) {
      rechargeRequestId = ''
      rechargeRequestAmount = ''
      if (res.data) wallet.value = res.data
      rechargeAmount.value = ''
      appStore.addToast('充值成功，余额已到账', 'success')
      rechargeDialogOpen.value = false
      loadWallet()
    } else {
      rechargeRequestId = ''
      rechargeRequestAmount = ''
      appStore.addToast(res.msg || res.message || '充值失败', 'error')
    }
  } catch (e) { appStore.addToast(e?.message || '充值失败', 'error') } finally { rechargeSubmitting.value = false }
}

function syncUser(userData) {
  if (!userData) return
  Object.assign(profile, userData)
  if (authStore.user) {
    authStore.user = { ...authStore.user, ...userData }
    localStorage.setItem('user', JSON.stringify(authStore.user))
  }
}

onMounted(async () => {
  await loadDashboard()
  if (window.location.hash === '#wallet') {
    await nextTick()
    document.getElementById('wallet')?.scrollIntoView?.({ block: 'center' })
  }
})
</script>

<style scoped>
.profile-page {
  width: 100%;
}

.profile-page :deep(.page-header) {
  margin-bottom: 0;
}

.profile-layout {
  display: grid;
  grid-template-columns: minmax(280px, 304px) minmax(0, 1fr);
  align-items: start;
  gap: var(--space-8);
}

.profile-sidebar {
  min-width: 0;
  overflow: hidden;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.profile-card {
  padding: 0;
}

.profile-card__main {
  display: grid;
  gap: var(--space-4);
  padding: var(--space-6);
}

.profile-identity {
  display: flex;
  min-width: 0;
  align-items: flex-start;
  gap: var(--space-3);
}

.profile-avatar,
.dialog-avatar {
  position: relative;
  display: grid;
  flex: 0 0 auto;
  place-items: center;
  overflow: hidden;
  padding: 0;
  color: var(--ref-ink-soft);
  background: var(--ref-sand);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
}

.profile-avatar {
  width: 56px;
  height: 56px;
}

.dialog-avatar {
  width: 64px;
  height: 64px;
  font-size: var(--text-lg);
}

.profile-avatar:disabled,
.dialog-avatar:disabled {
  cursor: wait;
  opacity: 0.72;
}

.profile-avatar__img,
.dialog-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-avatar__initial {
  font-size: var(--text-lg);
  font-weight: 600;
}

.profile-avatar__overlay,
.dialog-avatar__overlay {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: var(--ref-inverse-ink);
  background: color-mix(in srgb, var(--ref-inverse-surface) 58%, transparent);
  opacity: 0;
  transition: opacity var(--transition-fast);
}

.profile-avatar:hover .profile-avatar__overlay,
.profile-avatar:focus-visible .profile-avatar__overlay,
.dialog-avatar:hover .dialog-avatar__overlay,
.dialog-avatar:focus-visible .dialog-avatar__overlay {
  opacity: 1;
}

.profile-avatar__busy,
.dialog-avatar__busy {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: var(--ref-inverse-ink);
  background: color-mix(in srgb, var(--ref-inverse-surface) 72%, transparent);
  font-size: var(--text-xs);
  font-weight: 600;
}

.ph-avatar-file {
  display: none;
}

.profile-copy {
  min-width: 0;
}

.profile-name {
  margin: 0;
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 600;
  line-height: var(--leading-tight);
}

.profile-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  margin-top: var(--space-2);
}

.tag-pill {
  display: inline-flex;
  min-height: 24px;
  align-items: center;
  padding: 0 var(--space-2);
  color: var(--ref-ink-soft);
  background: var(--ref-sand);
  border-radius: var(--radius-xs);
  font-size: var(--text-xs);
  font-weight: 600;
  line-height: 1;
}

.profile-meta {
  display: grid;
  gap: var(--space-1);
  margin: var(--space-2) 0 0;
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.profile-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.profile-stay {
  display: grid;
  grid-template-columns: 1fr;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-6);
  background: var(--ref-cream);
  border-top: 1px solid var(--ref-line);
}

.profile-stay__text {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
}

.profile-stay__dot {
  width: 6px;
  height: 6px;
  flex: 0 0 auto;
  background: var(--ref-brand);
  border-radius: var(--radius-full);
}

.profile-stay__trunc {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-stay__link {
  justify-self: start;
  color: var(--ref-brand-deep);
  font-size: var(--text-xs);
  font-weight: 600;
  white-space: nowrap;
}

.profile-stay__link:hover {
  text-decoration: underline;
}

.wallet-card {
  display: grid;
  gap: var(--space-4);
  padding: var(--space-6);
  color: var(--ref-ink);
  background: var(--ref-cream);
  border-top: 1px solid var(--ref-line);
}

.wallet-card__label {
  margin: 0;
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.wallet-card__amount {
  display: flex;
  align-items: baseline;
  gap: var(--space-1);
  margin: var(--space-1) 0 0;
  font-size: var(--text-2xl);
  font-weight: 600;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
}

.wallet-card__yen {
  color: var(--ref-muted);
  font-size: var(--text-sm);
}

.wallet-card__stats {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
  margin: 0;
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.wallet-card__stats dt {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.wallet-card__stats dd {
  margin: var(--space-1) 0 0;
  font-size: var(--text-sm);
  font-variant-numeric: tabular-nums;
}

.wallet-card__actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.wallet-card__link {
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  font-weight: 600;
}

.wallet-card__link:hover {
  color: var(--ref-brand-deep);
  text-decoration: underline;
}

.profile-main {
  display: grid;
  min-width: 0;
  gap: var(--space-8);
}

.service-section,
.benefits-section {
  display: grid;
  gap: var(--space-3);
}

.profile-section-heading h2 {
  margin: 0;
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 600;
  line-height: var(--leading-tight);
}

.service-panel,
.benefit-grid {
  overflow: hidden;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.service-panel {
  display: grid;
}

.service-heroes,
.benefit-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.service-hero,
.benefit-card {
  min-width: 0;
  color: var(--ref-ink);
  background: transparent;
  transition: background-color var(--transition-fast);
}

.service-hero {
  display: grid;
  gap: var(--space-2);
  padding: var(--space-6);
}

.service-hero + .service-hero,
.benefit-card + .benefit-card {
  border-left: 1px solid var(--ref-line);
}

.service-hero:hover,
.service-tile:hover,
.benefit-card:hover {
  color: var(--ref-ink);
  background: var(--ref-cream);
}

.service-hero__title,
.benefit-card__title {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 600;
}

.service-hero__title .el-icon,
.benefit-card__title .el-icon {
  flex: 0 0 auto;
  color: var(--ref-muted);
  font-size: 18px;
}

.service-hero__desc,
.benefit-card__body > span {
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.service-hero__foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-2);
  margin-top: var(--space-2);
  padding-top: var(--space-3);
  color: var(--ref-muted);
  border-top: 1px solid var(--ref-line);
  font-size: var(--text-xs);
}

.service-hero__foot strong {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-variant-numeric: tabular-nums;
}

.service-tiles {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  border-top: 1px solid var(--ref-line);
}

.service-tile {
  display: grid;
  min-width: 0;
  grid-template-columns: 18px minmax(0, 1fr);
  align-items: start;
  gap: var(--space-2);
  padding: var(--space-4);
  color: var(--ref-ink);
  transition: background-color var(--transition-fast);
}

.service-tile + .service-tile {
  border-left: 1px solid var(--ref-line);
}

.service-tile__icon {
  display: grid;
  width: 18px;
  height: 18px;
  place-items: center;
  color: var(--ref-muted);
  font-size: 18px;
}

.service-tile__copy {
  display: grid;
  min-width: 0;
  gap: var(--space-1);
}

.service-tile__copy strong {
  overflow: hidden;
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.service-tile__copy span {
  overflow: hidden;
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: 1.5;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.benefit-card {
  display: grid;
  gap: var(--space-1);
  padding: var(--space-5) var(--space-6);
}

.benefit-card__body {
  display: grid;
  min-width: 0;
  gap: var(--space-1);
}

.dialog-form {
  display: grid;
  gap: var(--space-4);
}

.dialog-avatar-row {
  display: flex;
  align-items: center;
  gap: var(--space-4);
}

.dialog-avatar__hint {
  margin: 0;
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.dialog-field {
  display: grid;
  gap: var(--space-2);
}

.dialog-field label {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  font-weight: 600;
}

.dialog-balance {
  display: grid;
  gap: var(--space-1);
  padding: var(--space-4);
  background: var(--ref-cream);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.dialog-balance span,
.dialog-balance small {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.dialog-balance strong {
  color: var(--ref-brand-deep);
  font-size: var(--text-xl);
  font-variant-numeric: tabular-nums;
}

.dialog-note {
  margin: 0;
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

@media (max-width: 900px) {
  .profile-layout {
    grid-template-columns: 1fr;
  }

  .service-tiles {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .service-tile:nth-child(3) {
    border-top: 1px solid var(--ref-line);
    border-left: 0;
  }

  .service-tile:nth-child(4) {
    border-top: 1px solid var(--ref-line);
  }
}

@media (max-width: 640px) {
  .service-heroes,
  .benefit-grid {
    grid-template-columns: 1fr;
  }

  .service-hero + .service-hero,
  .benefit-card + .benefit-card {
    border-top: 1px solid var(--ref-line);
    border-left: 0;
  }
}
</style>
