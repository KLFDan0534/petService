<template>
  <PageShell>
    <header class="border-b-2 border-outline bg-surface">
      <Container class-name="flex h-16 items-center gap-1">
        <NavDrawer class-name="-ml-2 lg:hidden">
          <NavGroups :groups="drawerGroups" :current="current" />
          <button
            v-if="session.signedIn"
            type="button"
            class="mt-5 flex h-control w-full items-center gap-2 border-2 border-outline px-3 font-bold text-danger hover:bg-sunken"
            @click="logout"
          >
            <LogOutIcon :size="18" :stroke-width="2.5" aria-hidden="true" />
            退出登录
          </button>
        </NavDrawer>
        <Brand />
        <nav aria-label="主导航" class="ml-6 hidden gap-1 lg:flex">
          <NavLink v-for="item in USER_PRIMARY" :key="item.href" :item="item" :active="item.href === current" />
        </nav>
        <div class="ml-auto flex min-w-0 items-center gap-1">
          <ThemeToggle />
          <span v-if="session.signedIn && isAdmin" class="hidden sm:inline-flex">
            <NavLink
              :item="{ href: '/admin/dashboard', label: '管理后台' }"
              :active="path.startsWith('/admin')"
            />
          </span>
          <template v-if="session.signedIn">
            <MessageMenu />
            <AiMenu />
            <AppLink
              href="/profile"
              label="我的资料"
              aria-label="我的资料"
              :title="displayName"
              class="grid size-control shrink-0 place-items-center overflow-hidden rounded-full border-2 border-outline bg-action p-0 font-bold text-on-action"
            >
              <img v-if="avatarUrl" :src="avatarUrl" alt="" class="size-full object-cover" @error="avatarFailed">
              <span v-else aria-hidden="true">{{ initial }}</span>
            </AppLink>
          </template>
          <NavLink
            v-else
            :item="{ href: `/login?redirect=${encodeURIComponent(path)}`, label: '登录' }"
            :active="false"
          />
          <IconButton
            v-if="session.signedIn"
            label="退出登录"
            title="退出登录"
            plain
            class-name="header-logout"
            @click="logout"
          >
            <LogOutIcon :size="20" :stroke-width="2.5" aria-hidden="true" />
          </IconButton>
        </div>
      </Container>
    </header>
    <Container v-if="hasParent" class-name="pt-2">
      <BackLink :path="path" />
    </Container>
    <slot />
  </PageShell>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { LogOutIcon } from 'lucide-vue-next'
import { useAvatar } from '@/composables/useAvatar'
import { useAuthStore } from '@/stores/auth'
import { useSession } from '../lib/session'
import { USER_ACCOUNT, USER_PRIMARY, activeHref, allowed, flatten, parentOf } from '../lib/nav'
import AppLink from '../ui/AppLink.vue'
import BackLink from '../ui/BackLink.vue'
import Container from '../ui/Container.vue'
import IconButton from '../ui/IconButton.vue'
import Brand from './Brand.vue'
import MessageMenu from './MessageMenu.vue'
import AiMenu from './AiMenu.vue'
import NavDrawer from './NavDrawer.vue'
import NavGroups from './NavGroups.vue'
import NavLink from './NavLink.vue'
import PageShell from './PageShell.vue'
import ThemeToggle from './ThemeToggle.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const session = useSession()
const { avatarUrl, avatarFailed } = useAvatar(() => auth.user?.avatar_wsh || '')
const displayName = computed(() => auth.user?.nickname_wsh || auth.user?.username_wsh || '我')
const initial = computed(() => displayName.value.slice(0, 1).toUpperCase())
const path = computed(() => route.path)

const account = computed(() => (session.value.signedIn ? allowed(USER_ACCOUNT, session.value.roles) : []))
const isAdmin = computed(() => session.value.roles.includes('ADMIN'))
const adminGroup = { title: '工作台', items: [{ href: '/admin/dashboard', label: '管理后台' }] }
const current = computed(() => activeHref([
  ...USER_PRIMARY,
  ...(isAdmin.value ? adminGroup.items : []),
  ...flatten(account.value),
], path.value))
const drawerGroups = computed(() => [
  { title: '逛一逛', items: USER_PRIMARY },
  ...(isAdmin.value ? [adminGroup] : []),
  ...account.value,
])
const hasParent = computed(() => Boolean(parentOf(path.value)))

async function doLogout() {
  await auth.logout()
  // 动态导入路由模块，避免组件单测里 vue-router 被局部 mock 时连带加载路由实例
  const { resetDynamicRoutes } = await import('@/router')
  resetDynamicRoutes()
  router.push('/login')
}

function logout() {
  // 全局确认弹窗由 App.vue 挂载；没有弹窗时直接退出，保证入口始终可用
  if (window.$modal?.open) {
    window.$modal.open('提示', '确定要退出登录吗？', doLogout)
  } else {
    doLogout()
  }
}
</script>
