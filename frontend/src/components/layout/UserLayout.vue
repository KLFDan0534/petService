<template>
  <PetcareUserLayout>
    <main v-if="padded" class="user-content">
      <slot />
    </main>
    <slot v-else />
  </PetcareUserLayout>
</template>

<script setup>
// 旧版顶栏已整体替换为导出稿 src/shared/petcare/layouts/UserLayout.tsx 的 1:1 移植版。
// 导出稿里每个页面自己带 Container 控制宽度；尚未移植的旧页面仍依赖这里的 .user-content 统一左右留白。
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import PetcareUserLayout from '@/petcare/layouts/UserLayout.vue'

const route = useRoute()
const padded = computed(() => route.meta?.bleed !== true)
</script>
