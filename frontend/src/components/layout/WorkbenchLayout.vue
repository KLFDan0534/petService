<template>
  <div class="app-layout workbench-layout">
    <aside class="sidebar">
      <div class="sidebar-logo">{{ title }}</div>
      <div class="sidebar-user">
        <button class="sidebar-avatar" type="button" aria-label="打开个人中心" @click="emit('profile')">
          <img v-if="avatarUrl" :src="avatarUrl" alt="" @error="avatarFailed">
          <span v-else aria-hidden="true">{{ initial }}</span>
        </button>
        <div class="workbench-user-copy">
          <div class="name">{{ userName || '未登录用户' }}</div>
          <div class="role">{{ roleName }}</div>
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
        <div class="breadcrumb">{{ pageTitle || title }}</div>
        <div class="top-bar-right">
          <slot name="header-actions" />
          <button
            v-if="showHeaderAvatar"
            class="user-avatar"
            type="button"
            aria-label="打开个人中心"
            title="个人中心"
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
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useAvatar } from '@/composables/useAvatar'

const props = defineProps({
  title: { type: String, required: true },
  pageTitle: { type: String, default: '' },
  userName: { type: String, default: '' },
  roleName: { type: String, default: '' },
  avatarUrl: { type: String, default: '' },
  showHeaderAvatar: { type: Boolean, default: true },
})

const emit = defineEmits(['logout', 'profile'])
const { avatarUrl, avatarFailed } = useAvatar(() => props.avatarUrl)
const initial = computed(() => (props.userName || '?').slice(0, 1).toUpperCase())
</script>

<style scoped>
.sidebar-avatar {
  display: grid;
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  place-items: center;
  overflow: hidden;
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border: 0;
  border-radius: var(--radius-control);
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
  border: 1px solid var(--ref-brand);
  border-radius: var(--radius-control);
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
  border-top: 1px solid rgba(255, 255, 255, 0.09);
}

.workbench-footer button,
.workbench-footer a {
  min-height: 32px;
  padding: var(--space-1) var(--space-2);
  color: rgba(255, 255, 255, 0.66);
  background: transparent;
  border: 0;
  border-radius: var(--radius-inline);
  font-size: var(--text-xs);
  text-align: left;
}

.workbench-footer button:hover,
.workbench-footer a:hover {
  color: #FFFFFF;
  background: rgba(255, 255, 255, 0.08);
}
</style>
