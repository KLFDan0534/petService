<template>
  <WorkbenchLayout
    :title="isSupportOnly ? '客服' : '商家'"
    :page-title="pageTitle"
    :user-name="userName"
    :role-name="isSupportOnly ? '商家客服' : '商家'"
    :avatar-url="authStore.user?.avatar_wsh || ''"
    :tabs="bottomTabs"
    @logout="logout"
    @profile="goProfile"
  >
    <template #navigation>
      <div v-for="group in visibleNavItems" :key="group.label" class="nav-group">
        <p class="nav-group-title">{{ group.label }}</p>
        <router-link
          v-for="item in group.items"
          :key="item.route"
          :to="item.route"
          active-class="active"
          class="nav-link"
        >
          <span class="nav-icon" aria-hidden="true">
            <AppIcon><component :is="item.icon" /></AppIcon>
          </span>
          <span>{{ item.label }}</span>
        </router-link>
      </div>
    </template>

    <template #header-actions>
      <ThemeToggle />
      <MessageIndicator />
    </template>

    <slot />
  </WorkbenchLayout>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Avatar,
  ChatDotRound,
  Clock,
  DataBoard,
  Goods,
  Headset,
  List,
  Odometer,
  Shop,
  Tickets,
  TrendCharts,
  User,
  Warning,
} from '@element-plus/icons-vue'
import WorkbenchLayout from '@/components/layout/WorkbenchLayout.vue'
import MessageIndicator from '@/components/common/MessageIndicator.vue'
import ThemeToggle from '@/components/common/ThemeToggle.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { resetDynamicRoutes } from '@/router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const merchantNavGroups = [
  {
    label: '每天看',
    items: [
      { route: '/merchant/dashboard', label: '工作台', icon: Odometer },
      { route: '/merchant/orders', label: '订单', icon: List },
      { route: '/merchant/pets', label: '宠物', icon: Avatar },
      { route: '/merchant/statistics', label: '数据统计', icon: TrendCharts },
    ],
  },
  {
    label: '门店设置',
    items: [
      { route: '/merchant/services', label: '服务', icon: Goods },
      { route: '/merchant/business-hours', label: '营业时间', icon: Clock },
      { route: '/merchant/keepers', label: '照护师', icon: User },
      { route: '/merchant/customer-service', label: '客服人员', icon: Headset },
      { route: '/merchant/profile', label: '门店资料', icon: Shop },
    ],
  },
  {
    label: '客服',
    items: [
      { route: '/merchant/support/dashboard', label: '去客服台', icon: DataBoard },
    ],
  },
]

const supportNavGroup = {
  label: '客服台',
  items: [
    { route: '/merchant/support/dashboard', label: '工作台', icon: DataBoard },
    { route: '/merchant/support/chat', label: '会话', icon: ChatDotRound },
    { route: '/merchant/support/tickets', label: '工单', icon: Tickets },
    { route: '/merchant/support/complaints', label: '投诉', icon: Warning },
  ],
}

const isSupportOnly = computed(() => (
  authStore.isCs
  && !authStore.isAdmin
  && !authStore.isMerchant
))
const visibleNavItems = computed(() => (isSupportOnly.value ? [supportNavGroup] : merchantNavGroups))
const pageTitle = computed(() => (
  route.meta?.title
  || visibleNavItems.value.flatMap((group) => group.items).find((item) => item.route === route.path)?.label
  || (isSupportOnly.value ? '客服' : '商家')
))
const userName = computed(() => authStore.user?.nickname_wsh || authStore.user?.username_wsh || '商家用户')
const bottomTabs = computed(() => (isSupportOnly.value ? [] : merchantNavGroups[0].items))

function goProfile() {
  router.push('/profile')
}

async function logout() {
  await authStore.logout()
  resetDynamicRoutes()
  router.push('/login')
}
</script>

<style scoped>
.nav-group + .nav-group {
  margin-top: var(--space-5);
}

.nav-group-title {
  padding: 0 var(--space-3) var(--space-1);
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
  font-weight: 700;
}

.nav-link {
  padding-left: var(--space-3);
}

.nav-link .nav-icon {
  display: inline-grid;
  width: 20px;
  flex: 0 0 20px;
  place-items: center;
  font-size: 16px;
}
</style>
