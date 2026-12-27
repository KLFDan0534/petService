<template>
  <div class="account-security-page page-shell section-stack">
    <PageHeader
      title="账户与安全"
      description="手机号、邮箱、实名与支付密码都在这里维护，改动会立刻影响登录与支付。"
    />

    <LoadingSpinner v-if="loading" text="正在加载账户与安全设置…" />

    <EmptyState
      v-else-if="loadError"
      icon="!"
      title="账户信息加载失败"
      :description="loadError"
    >
      <button type="button" class="btn btn-primary" @click="reload">重新加载</button>
    </EmptyState>

    <template v-else>
      <section class="card account-list" aria-label="账户信息">
        <div v-for="row in rows" :key="row.key" class="account-row">
          <div class="account-row__copy">
            <span class="account-row__label">{{ row.label }}</span>
            <span class="account-row__value">
              <span class="account-row__text">{{ row.value }}</span>
              <span v-if="row.badge" :class="['badge', badgeClass(row.badge.tone)]">{{ row.badge.label }}</span>
            </span>
          </div>
          <button
            v-if="row.action"
            type="button"
            class="btn btn-secondary btn-sm"
            @click="row.action.onClick()"
          >
            {{ row.action.label }}
          </button>
        </div>
      </section>

      <section class="card danger-card" aria-label="危险操作">
        <div class="danger-copy">
          <h2>删除账号</h2>
          <p>删除后资料、宠物档案与订单记录都会一并删除，且不可恢复。</p>
        </div>
        <button type="button" class="btn btn-danger" :disabled="deleting" @click="openDeleteDialog">
          {{ deleting ? '删除中…' : '删除账号' }}
        </button>
      </section>
    </template>

    <AppDialog
      :visible="editOpen"
      title="修改基本资料"
      description="更新昵称与性别后会立即同步到当前账号。"
      :width="440"
      :show-close="!saving"
      :close-on-overlay="!saving"
      @close="closeEdit"
    >
      <form id="profile-security-form" class="profile-form" @submit.prevent="saveProfile">
        <p v-if="saveError" class="inline-alert" role="alert">{{ saveError }}</p>

        <div class="form-group">
          <label for="as-nickname">昵称</label>
          <input
            id="as-nickname"
            v-model="draft.nickname_wsh"
            type="text"
            maxlength="20"
            placeholder="请输入昵称"
          >
        </div>

        <div class="form-group">
          <span class="field-label">性别</span>
          <div class="gender-options" role="group" aria-label="性别">
            <button
              v-for="option in genderOptions"
              :key="option.value"
              type="button"
              :class="['btn', draft.gender_wsh === option.value ? 'btn-primary' : 'btn-secondary']"
              :aria-pressed="draft.gender_wsh === option.value"
              @click="draft.gender_wsh = option.value"
            >
              {{ option.label }}
            </button>
          </div>
        </div>
      </form>

      <template #footer>
        <button type="button" class="btn btn-secondary" :disabled="saving" @click="closeEdit">取消</button>
        <button type="submit" form="profile-security-form" class="btn btn-primary" :disabled="saving">
          {{ saving ? '保存中…' : '保存' }}
        </button>
      </template>
    </AppDialog>

    <AppDialog
      :visible="deleteDialogOpen"
      title="确认删除账号？"
      description="此操作不可恢复，资料、宠物档案与订单记录都会一并删除。"
      :width="440"
      :show-close="!deleting"
      :close-on-overlay="!deleting"
      @close="closeDeleteDialog"
    >
      <p class="delete-summary">
        {{ profile.nickname_wsh || profile.username_wsh || '当前账号' }} ·
        {{ summary.pets_wsh }} 份宠物档案 ·
        {{ summary.completed_orders_wsh }} 次已完成照护
      </p>
      <p v-if="deleteError" class="inline-alert" role="alert">{{ deleteError }}</p>

      <template #footer>
        <button type="button" class="btn btn-secondary" :disabled="deleting" @click="closeDeleteDialog">取消</button>
        <button type="button" class="btn btn-danger" :disabled="deleting" @click="confirmDeleteAccount">
          {{ deleting ? '删除中…' : '确认删除' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { deleteCurrentUser, getCurrentUser, updateCurrentUser } from '@/api/auth'
import { getUserStatistics } from '@/api/statistics'
import { getOrders } from '@/api/order'

const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()

const loading = ref(true)
const loadError = ref('')
const saving = ref(false)
const saveError = ref('')
const deleting = ref(false)
const deleteError = ref('')
const editOpen = ref(false)
const deleteDialogOpen = ref(false)

const profile = reactive({
  username_wsh: '',
  nickname_wsh: '',
  phone_wsh: '',
  email_wsh: '',
  avatar_wsh: '',
  gender_wsh: 0,
  real_name_wsh: '',
  real_name_status_wsh: 0,
  payment_password_set_wsh: false,
})
const stats = ref({ pets_wsh: 0, completed_orders_wsh: 0 })
const orders = ref([])
const draft = reactive({ nickname_wsh: '', gender_wsh: 0 })

const genderOptions = [
  { label: '未设置', value: 0 },
  { label: '男', value: 1 },
  { label: '女', value: 2 },
]
const GENDER_LABEL = { 0: '未设置', 1: '男', 2: '女' }

function realNameBadgeMeta(status) {
  const map = {
    0: { label: '未实名', tone: 'closed' },
    1: { label: '实名审核中', tone: 'action' },
    2: { label: '已实名', tone: 'active' },
    3: { label: '实名被驳回', tone: 'action' },
  }
  return map[Number(status || 0)] || map[0]
}

function badgeClass(tone) {
  return {
    action: 'badge-warning',
    active: 'badge-success',
    closed: 'badge-secondary',
  }[tone] || 'badge-secondary'
}

function errorText(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback
}

const summary = computed(() => ({
  pets_wsh: stats.value.pets_wsh ?? 0,
  completed_orders_wsh: stats.value.completed_orders_wsh
    ?? orders.value.filter(order => order.status_wsh === 'completed').length,
}))

const rows = computed(() => {
  const verified = Number(profile.real_name_status_wsh || 0) === 2
  return [
    { key: 'username', label: '用户名', value: profile.username_wsh || '—' },
    {
      key: 'nickname',
      label: '昵称',
      value: profile.nickname_wsh || '未设置',
      action: { label: '修改', onClick: openEdit },
    },
    {
      key: 'gender',
      label: '性别',
      value: GENDER_LABEL[Number(profile.gender_wsh || 0)] ?? '未设置',
      action: { label: '修改', onClick: openEdit },
    },
    {
      key: 'phone',
      label: '手机号',
      value: profile.phone_wsh || '未绑定',
      action: {
        label: profile.phone_wsh ? '修改' : '绑定',
        onClick: () => goAccountEdit('phone'),
      },
    },
    {
      key: 'email',
      label: '邮箱',
      value: profile.email_wsh || '未绑定',
      action: {
        label: profile.email_wsh ? '修改' : '绑定',
        onClick: () => goAccountEdit('email'),
      },
    },
    {
      key: 'realName',
      label: '实名认证',
      value: profile.real_name_wsh || '未提交',
      badge: realNameBadgeMeta(profile.real_name_status_wsh),
      action: verified ? undefined : { label: '去认证', onClick: () => goAccountEdit('real-name') },
    },
    {
      key: 'paymentPassword',
      label: '支付密码',
      value: profile.payment_password_set_wsh ? '已设置' : '未设置',
      action: {
        label: profile.payment_password_set_wsh ? '修改' : '设置',
        onClick: () => goAccountEdit('payment-password'),
      },
    },
  ]
})

function goAccountEdit(type) {
  router.push('/profile/' + type)
}

function openEdit() {
  draft.nickname_wsh = profile.nickname_wsh || ''
  draft.gender_wsh = Number(profile.gender_wsh || 0)
  saveError.value = ''
  editOpen.value = true
}

function closeEdit() {
  if (!saving.value) editOpen.value = false
}

function openDeleteDialog() {
  deleteError.value = ''
  deleteDialogOpen.value = true
}

function closeDeleteDialog() {
  if (!deleting.value) deleteDialogOpen.value = false
}

function syncUser(userData) {
  if (!userData) return
  Object.assign(profile, userData)
  if (authStore.user) {
    authStore.user = { ...authStore.user, ...userData }
    localStorage.setItem('user', JSON.stringify(authStore.user))
  }
}

async function saveProfile() {
  if (saving.value) return
  saving.value = true
  saveError.value = ''
  try {
    const payload = {
      nickname_wsh: draft.nickname_wsh,
      avatar_wsh: profile.avatar_wsh,
      gender_wsh: draft.gender_wsh,
    }
    const response = await updateCurrentUser(payload)
    if (response.code !== 200) {
      saveError.value = response.message || '保存失败'
      return
    }
    appStore.addToast('保存成功', 'success')
    syncUser(response.data || { ...profile, ...payload })
    editOpen.value = false
  } catch (error) {
    saveError.value = errorText(error, '保存失败')
  } finally {
    saving.value = false
  }
}

async function confirmDeleteAccount() {
  if (deleting.value) return
  deleting.value = true
  deleteError.value = ''
  try {
    const response = await deleteCurrentUser()
    if (response.code !== 200) {
      deleteError.value = response.message || '删除失败'
      return
    }
    appStore.addToast('账号已删除', 'success')
    authStore.clearAuth()
    router.replace('/login')
  } catch (error) {
    deleteError.value = errorText(error, '删除失败')
  } finally {
    deleting.value = false
  }
}

async function loadOrders() {
  try {
    const response = await getOrders()
    if (response?.code === 200) {
      orders.value = Array.isArray(response.data) ? response.data : (response.data?.list || [])
    }
  } catch {
    orders.value = []
  }
}

async function loadSecurity() {
  loading.value = true
  loadError.value = ''
  try {
    const [userResponse, statsResponse] = await Promise.all([getCurrentUser(), getUserStatistics()])
    if (userResponse.code !== 200) {
      throw new Error(userResponse.message || '账户信息加载失败')
    }
    syncUser(userResponse.data)
    if (statsResponse.code === 200) stats.value = statsResponse.data || {}
  } catch (error) {
    loadError.value = errorText(error, '账户信息加载失败')
  } finally {
    loading.value = false
  }
}

async function reload() {
  await loadSecurity()
  await loadOrders()
}

onMounted(async () => {
  await loadSecurity()
  await loadOrders()
})
</script>

<style scoped>
.account-security-page {
  width: 100%;
}

.account-list {
  display: grid;
  padding-block: 0;
}

.account-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: var(--space-4);
  padding-block: var(--space-4);
  border-bottom: 1px solid var(--ref-line);
}

.account-row:last-child {
  border-bottom: 0;
}

.account-row__copy {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 2fr);
  align-items: center;
  gap: var(--space-4);
  min-width: 0;
}

.account-row__label {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.account-row__value {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: var(--space-2);
}

.account-row__text {
  min-width: 0;
  overflow: hidden;
  color: var(--ref-ink);
  font-size: var(--text-sm);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.danger-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-5);
  border-color: color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line));
}

.danger-copy {
  min-width: 0;
}

.danger-copy h2 {
  color: var(--ref-ink);
  font-size: var(--text-base);
}

.danger-copy p {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.profile-form {
  display: grid;
  gap: var(--space-4);
}

.field-label {
  display: block;
  margin-bottom: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.gender-options {
  display: flex;
  gap: var(--space-2);
}

.gender-options .btn {
  flex: 1;
}

.delete-summary {
  color: var(--ref-ink-soft);
  line-height: var(--leading-relaxed);
}

.inline-alert {
  margin-bottom: var(--space-4);
  padding: var(--space-3) var(--space-4);
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line));
  border-radius: var(--radius-control);
  font-size: var(--text-sm);
}

@media (max-width: 640px) {
  .account-row__copy {
    grid-template-columns: 1fr;
    gap: var(--space-1);
  }

  .danger-card {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
