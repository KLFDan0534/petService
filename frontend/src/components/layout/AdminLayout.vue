<template>
  <WorkbenchLayout
    title="管理"
    sidebar-tone="sunken"
    :page-title="pageTitle"
    :user-name="userName"
    :role-name="roleName"
    :avatar-url="authStore.user?.avatar_wsh || ''"
    @logout="logout"
    @profile="goProfile"
  >
    <template #navigation>
      <label class="nav-search">
        <input
          v-model.trim="menuQuery"
          type="search"
          aria-label="找菜单"
          placeholder="找菜单"
          autocomplete="off"
        >
      </label>
      <template v-for="group in visibleNavItems" :key="group.label">
        <div v-if="group.items" class="nav-group">
          <p class="nav-group-title">{{ group.label }}</p>
          <div class="nav-group-items">
            <router-link
              v-for="item in group.items"
              :key="item.route"
              :to="item.route"
              active-class="active"
              class="nav-item"
            >
              {{ item.label }}
            </router-link>
          </div>
        </div>
        <router-link v-else :key="group.route" :to="group.route" active-class="active" class="nav-item">
          {{ group.label }}
        </router-link>
      </template>
      <p v-if="!visibleNavItems.length" class="nav-empty">没有叫这个名字的菜单。</p>
    </template>

    <template #header-actions>
      <ThemeToggle />
      <MessageIndicator />
    </template>

    <slot />
  </WorkbenchLayout>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import WorkbenchLayout from '@/components/layout/WorkbenchLayout.vue'
import MessageIndicator from '@/components/common/MessageIndicator.vue'
import ThemeToggle from '@/components/common/ThemeToggle.vue'
import { resetDynamicRoutes } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { getCurrentUser } from '@/api/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const navGroups = [
  {
    label: '总览',
    items: [{ route: '/admin/dashboard', label: '控制台' }],
  },
  {
    label: '用户与权限',
    items: [
      { route: '/admin/users', label: '用户管理' },
      { route: '/admin/roles', label: '角色管理' },
      { route: '/admin/real-name-reviews', label: '实名审核' },
    ],
  },
  {
    label: '订单与财务',
    items: [
      { route: '/admin/orders', label: '订单管理' },
      { route: '/admin/refunds', label: '退款审核' },
      { route: '/admin/coupons', label: '优惠券管理' },
      { route: '/admin/member-plans', label: '会员套餐管理' },
      { route: '/admin/membership-users', label: '会员用户管理' },
      { route: '/admin/membership-orders', label: '会员订单管理' },
      { route: '/admin/wallets', label: '钱包管理' },
      { route: '/admin/transactions', label: '交易记录' },
      { route: '/admin/payments', label: '支付记录' },
    ],
  },
  {
    label: '商家与宠物',
    items: [
      { route: '/admin/merchants', label: '商家审核' },
      { route: '/admin/keepers', label: '寄养员管理' },
      { route: '/admin/qualifications', label: '资质审核' },
      { route: '/admin/pets', label: '宠物查看' },
      { route: '/admin/categories', label: '宠物品种管理' },
      { route: '/admin/service-categories', label: '服务分类管理' },
      { route: '/admin/attendance', label: '看护出勤' },
    ],
  },
  {
    label: '客服与审核',
    items: [
      { route: '/admin/tickets', label: '工单管理' },
      { route: '/admin/complaints', label: '投诉处理' },
      { route: '/admin/reviews', label: '内容审核' },
    ],
  },
  {
    label: '内容与运营',
    items: [
      { route: '/admin/notices', label: '公告管理' },
      { route: '/admin/banners', label: '广告管理' },
      { route: '/admin/files', label: '文件资源' },
      { route: '/admin/notifications', label: '通知推送' },
    ],
  },
  {
    label: '系统',
    items: [{ route: '/admin/operation-logs', label: '操作日志' }],
  },
]

const csNavItems = [
  { route: '/admin/tickets', label: '工单管理' },
  { route: '/admin/complaints', label: '投诉处理' },
  { route: '/admin/reviews', label: '内容审核' },
]

const isAdmin = computed(() => authStore.isAdmin)
const isCs = computed(() => authStore.isCs)
const navItems = computed(() => (isCs.value && !isAdmin.value ? csNavItems : navGroups))
const flatNavItems = computed(() => navItems.value.flatMap((item) => item.items || [item]))
const pageTitle = computed(() => (
  route.meta?.title
  || flatNavItems.value.find((item) => item.route === route.path)?.label
  || '控制台'
))
const userName = computed(() => authStore.user?.nickname_wsh || authStore.user?.username_wsh || '管理员')
const roleName = computed(() => (isAdmin.value ? '管理员' : '客服'))

const menuQuery = ref('')
const visibleNavItems = computed(() => {
  const word = menuQuery.value.trim()
  if (!word) return navItems.value
  return navItems.value
    .map((item) => {
      if (item.items) {
        return {
          ...item,
          items: item.label.includes(word)
            ? item.items
            : item.items.filter((navItem) => navItem.label.includes(word)),
        }
      }
      return item.label.includes(word) ? item : null
    })
    .filter((item) => item && (!item.items || item.items.length > 0))
})

function goProfile() {
  router.push('/profile')
}

async function logout() {
  await authStore.logout()
  resetDynamicRoutes()
  router.push('/login')
}

onMounted(async () => {
  try {
    const response = await getCurrentUser()
    if (response.code === 200 && response.data && 'avatar_wsh' in response.data && authStore.user) {
      authStore.user = { ...authStore.user, avatar_wsh: response.data.avatar_wsh || '' }
      localStorage.setItem('user', JSON.stringify(authStore.user))
    }
  } catch {
    // The layout still works with cached user information.
  }
})
</script>

<style scoped>
.nav-search {
  display: block;
  margin-bottom: var(--space-4);
  padding: 0 var(--space-1);
}

.nav-search input {
  height: var(--control-height);
  padding: 0 var(--space-3);
  border-width: 2px;
  border-radius: var(--radius-wobble-sm);
  font-size: var(--text-note);
}

.nav-group + .nav-group {
  margin-top: var(--space-5);
}

.nav-group-title {
  padding: 0 var(--space-3) var(--space-1);
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
  font-weight: 700;
}

.nav-group-items {
  display: grid;
  gap: var(--space-1);
}

.nav-item {
  padding-left: var(--space-3);
}

.nav-empty {
  padding: 0 var(--space-3);
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}
</style>
