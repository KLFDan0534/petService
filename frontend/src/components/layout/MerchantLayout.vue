<template>
  <WorkbenchLayout
    :title="isSupportOnly ? '客服中心' : '商户中心'"
    :page-title="pageTitle"
    :user-name="userName"
    :role-name="isSupportOnly ? '商家客服' : '商户'"
    :avatar-url="authStore.user?.avatar_wsh || ''"
    @logout="logout"
    @profile="goProfile"
  >
    <template #navigation>
      <router-link
        v-for="item in navItems"
        :key="item.route"
        :to="item.route"
        active-class="active"
      >
        <span class="nav-icon" aria-hidden="true">
          <AppIcon><component :is="item.icon" /></AppIcon>
        </span>
        <span>{{ item.label }}</span>
      </router-link>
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
import { resetDynamicRoutes } from '@/router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const merchantNavItems = [
  { route: '/merchant/dashboard', label: '控制台', icon: Odometer },
  { route: '/merchant/profile', label: '商家资料', icon: Shop },
  { route: '/merchant/services', label: '服务管理', icon: Goods },
  { route: '/merchant/business-hours', label: '营业时间', icon: Clock },
  { route: '/merchant/pets', label: '宠物管理', icon: Avatar },
  { route: '/merchant/orders', label: '订单管理', icon: List },
  { route: '/merchant/keepers', label: '寄养员管理', icon: User },
  { route: '/merchant/customer-service', label: '客服管理', icon: Headset },
  { route: '/merchant/support/dashboard', label: '客服工作台', icon: DataBoard },
  { route: '/merchant/support/tickets', label: '支持工单', icon: Tickets },
  { route: '/merchant/support/complaints', label: '投诉处理', icon: Warning },
  { route: '/merchant/statistics', label: '数据统计', icon: TrendCharts },
]

const supportNavItems = [
  { route: '/merchant/support/dashboard', label: '工作台', icon: DataBoard },
  { route: '/merchant/support/tickets', label: '支持工单', icon: Tickets },
  { route: '/merchant/support/complaints', label: '投诉处理', icon: Warning },
  { route: '/merchant/support/chat', label: '实时聊天', icon: ChatDotRound },
]

const isSupportOnly = computed(() => (
  authStore.isCs
  && !authStore.isAdmin
  && !authStore.isMerchant
))
const navItems = computed(() => (isSupportOnly.value ? supportNavItems : merchantNavItems))
const pageTitle = computed(() => (
  route.meta?.title
  || navItems.value.find((item) => item.route === route.path)?.label
  || (isSupportOnly.value ? '客服中心' : '商户中心')
))
const userName = computed(() => authStore.user?.nickname_wsh || authStore.user?.username_wsh || '商户用户')

function goProfile() {
  router.push('/profile')
}

async function logout() {
  await authStore.logout()
  resetDynamicRoutes()
  router.push('/login')
}
</script>
