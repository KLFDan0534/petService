<template>
  <div class="app-layout workbench-layout workbench-layout--linear">
    <aside class="sidebar" :class="{ 'sidebar--sunken': sidebarTone === 'sunken' }">
      <div class="sidebar-logo">
        <span>栖屿宠护</span>
        <small v-if="title">{{ title }}</small>
      </div>
      <div class="sidebar-user">
        <button class="sidebar-avatar" type="button" aria-label="打开个人中心" :title="userName || '未登录用户'" @click="emit('profile')">
          <img v-if="avatarUrl" :src="avatarUrl" alt="" @error="avatarFailed">
          <span v-else aria-hidden="true">{{ initial }}</span>
        </button>
        <div class="workbench-user-copy">
          <div class="name">{{ userName || '未登录用户' }}</div>
          <div class="role" :title="merchantName ? `所属商家：${merchantName}` : undefined">{{ roleName }}<template v-if="merchantName"> · {{ merchantName }}</template></div>
        </div>
      </div>

      <nav class="sidebar-nav" :aria-label="`${title}导航`">
        <slot name="navigation" />
      </nav>

      <div class="workbench-footer">
        <button type="button" @click="emit('logout')">退出登录</button>
        <router-link to="/dashboard">返回首页</router-link>
      </div>
    </aside>

    <div class="main-content">
      <header class="top-bar">
        <button
          class="menu-button"
          type="button"
          aria-label="打开导航"
          :aria-expanded="drawerOpen"
          @click="drawerOpen = true"
        >
          <AppIcon aria-hidden="true"><Menu /></AppIcon>
        </button>
        <div class="breadcrumb">{{ pageTitle || title }}</div>
        <div class="top-bar-right">
          <button
            class="linear-theme-toggle"
            type="button"
            :aria-label="isDarkTheme ? '切换到日间主题' : '切换到夜间主题'"
            :title="isDarkTheme ? '切换到日间主题' : '切换到夜间主题'"
            @click="appStore.toggleTheme()"
          >
            <AppIcon aria-hidden="true"><Sunny v-if="isDarkTheme" /><Moon v-else /></AppIcon>
          </button>
          <slot name="header-actions" />
          <button
            v-if="showHeaderAvatar"
            class="user-avatar"
            type="button"
            aria-label="打开个人中心"
            :title="userName || '个人中心'"
            @click="emit('profile')"
          >
            <img v-if="avatarUrl" :src="avatarUrl" alt="" @error="avatarFailed">
            <span v-else aria-hidden="true">{{ initial }}</span>
          </button>
        </div>
      </header>
      <main class="content-area">
        <slot />
      </main>
    </div>

    <div v-if="drawerOpen" class="drawer-overlay" @mousedown.self="drawerOpen = false">
      <aside class="drawer-panel" role="dialog" aria-modal="true" :aria-label="`${title}导航`">
        <div class="drawer-head">
          <span class="drawer-brand">栖屿宠护</span>
          <button class="drawer-close" type="button" aria-label="关闭导航" @click="drawerOpen = false">
            <AppIcon aria-hidden="true"><Close /></AppIcon>
          </button>
        </div>
        <nav class="sidebar-nav" @click="drawerOpen = false">
          <slot name="navigation" />
        </nav>
        <div class="workbench-footer">
          <button type="button" @click="drawerOpen = false; emit('logout')">退出登录</button>
          <router-link to="/dashboard">返回首页</router-link>
        </div>
      </aside>
    </div>

    <nav v-if="tabs.length" class="bottom-tabs" aria-label="常用">
      <router-link
        v-for="tab in tabs"
        :key="tab.to || tab.route"
        :to="tab.to || tab.route"
        active-class="is-active"
      >
        <AppIcon v-if="tab.icon" aria-hidden="true"><component :is="tab.icon" /></AppIcon>
        <span>{{ tab.label }}</span>
      </router-link>
    </nav>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { Close, Menu, Moon, Sunny } from '@element-plus/icons-vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { useAvatar } from '@/composables/useAvatar'
import { useAppStore } from '@/stores/app'

const props = defineProps({
  title: { type: String, required: true },
  pageTitle: { type: String, default: '' },
  userName: { type: String, default: '' },
  roleName: { type: String, default: '' },
  merchantName: { type: String, default: '' },
  avatarUrl: { type: String, default: '' },
  showHeaderAvatar: { type: Boolean, default: true },
  sidebarTone: { type: String, default: 'surface' },
  tabs: { type: Array, default: () => [] },
})

const emit = defineEmits(['logout', 'profile'])
const { avatarUrl, avatarFailed } = useAvatar(() => props.avatarUrl)
const initial = computed(() => (props.userName || '?').slice(0, 1).toUpperCase())
const drawerOpen = ref(false)

// 主题唯一来源：appStore.theme（html[data-theme]），与用户端 / 客服 / 照护师端共用同一偏好
const appStore = useAppStore()
const isDarkTheme = computed(() => appStore.isDarkTheme)

function onKeydown(event) {
  if (event.key === 'Escape' && drawerOpen.value) drawerOpen.value = false
}

onMounted(() => document.addEventListener('keydown', onKeydown))
onBeforeUnmount(() => document.removeEventListener('keydown', onKeydown))
</script>

<style scoped>
.sidebar--sunken {
  background: var(--ref-sand);
}

.sidebar-logo small {
  margin-left: var(--space-2);
  color: var(--ref-ink-soft);
  font-family: var(--font-sans);
  font-size: var(--text-note);
  font-weight: 700;
}

.sidebar-avatar {
  display: grid;
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  place-items: center;
  overflow: hidden;
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-full);
  font-size: var(--text-sm);
  font-weight: 700;
}

.sidebar-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.user-avatar {
  display: grid;
  width: var(--control-height);
  height: var(--control-height);
  flex: 0 0 var(--control-height);
  place-items: center;
  overflow: hidden;
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-full);
  font-size: var(--text-sm);
  font-weight: 700;
}

.user-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.workbench-user-copy {
  min-width: 0;
}

.workbench-footer {
  display: grid;
  gap: var(--space-1);
  padding: var(--space-3) var(--space-4);
  border-top: 2px solid var(--ref-line);
}

.workbench-footer button,
.workbench-footer a {
  min-height: var(--control-height-sm);
  padding: var(--space-1) var(--space-3);
  color: var(--ref-ink-soft);
  background: transparent;
  border: 2px solid transparent;
  border-radius: var(--radius-wobble-sm);
  font-size: var(--text-note);
  font-weight: 700;
  text-align: left;
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast);
}

.workbench-footer button:hover,
.workbench-footer a:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

.linear-theme-toggle {
  display: grid;
  width: var(--control-height-sm);
  height: var(--control-height-sm);
  place-items: center;
  color: var(--ref-ink-soft);
  background: transparent;
  border: 1px solid transparent;
  border-radius: 6px;
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast);
}

.linear-theme-toggle:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

/* 手机：侧栏收起，改为左侧抽屉 */
.menu-button {
  display: none;
  width: var(--control-height);
  height: var(--control-height);
  flex: 0 0 auto;
  place-items: center;
  color: var(--ref-ink);
  background: transparent;
  border: 2px solid transparent;
  border-radius: var(--radius-wobble-sm);
}

.menu-button:hover {
  background: var(--ref-sand);
}

.drawer-overlay {
  position: fixed;
  inset: 0;
  z-index: var(--z-modal);
  background: rgba(36, 28, 20, 0.56);
}

.drawer-panel {
  display: flex;
  width: min(320px, 86vw);
  height: 100vh;
  flex-direction: column;
  overflow-y: auto;
  background: var(--ref-surface);
  border-right: 2px solid var(--ink-outline);
}

.drawer-head {
  display: flex;
  min-height: var(--header-height);
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-4);
  border-bottom: 2px solid var(--ref-line);
}

.drawer-brand {
  font-family: var(--font-cute);
  font-size: var(--text-section);
}

.drawer-close {
  display: grid;
  width: var(--control-height);
  height: var(--control-height);
  place-items: center;
  color: var(--ref-ink);
  background: transparent;
  border: 2px solid transparent;
  border-radius: var(--radius-full);
}

.drawer-close:hover {
  background: var(--ref-sand);
}

.drawer-panel .sidebar-nav {
  flex: 1;
  padding: var(--space-3);
}

.bottom-tabs {
  display: none;
}

@media (max-width: 960px) {
  .sidebar {
    display: none;
  }

  .menu-button {
    display: grid;
  }

  .workbench-layout {
    padding-bottom: 72px;
  }

  .content-area {
    padding: var(--space-4);
  }

  .bottom-tabs {
    position: fixed;
    inset-inline: 0;
    bottom: 0;
    z-index: var(--z-sticky);
    display: grid;
    grid-auto-columns: 1fr;
    grid-auto-flow: column;
    background: var(--ref-surface);
    border-top: 2px solid var(--ink-outline);
  }

  .bottom-tabs a {
    display: flex;
    height: 64px;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 2px;
    color: var(--ref-ink-soft);
    font-size: var(--text-note);
    white-space: nowrap;
  }

  .bottom-tabs a :deep(.el-icon) {
    font-size: 22px;
  }

  .bottom-tabs a.is-active {
    color: var(--on-tint);
    background: var(--tint-sun);
    font-weight: 700;
  }
}
</style>
