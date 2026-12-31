<template>
  <div class="relative" @mouseenter="openMenu" @mouseleave="scheduleClose">
    <button
      type="button"
      aria-label="AI 对话"
      title="AI 对话"
      :aria-expanded="open"
      aria-haspopup="true"
      class="grid size-control shrink-0 place-items-center rounded-full border-2 border-transparent text-ink transition-colors duration-150 ease-out hover:bg-sunken"
      @click="goChat"
    >
      <BotIcon :size="20" :stroke-width="2.5" aria-hidden="true" />
    </button>

    <div
      v-if="open"
      class="wobble absolute right-0 top-full z-menu mt-2 w-64 border-2 border-outline bg-surface p-4 shadow-float"
      @mouseenter="cancelClose"
      @mouseleave="scheduleClose"
    >
      <p class="font-bold">AI 对话</p>
      <p class="mt-1 text-note text-ink-2">找服务、写需求、解答照护问题，都可以问问它。</p>
      <div class="mt-3 grid gap-1">
        <AppLink
          href="/ai/chat"
          class="flex h-control-sm items-center px-2 text-note font-bold hover:bg-sunken"
          @click="open = false"
        >智能问答</AppLink>
        <AppLink
          href="/ai/agent"
          class="flex h-control-sm items-center px-2 text-note font-bold hover:bg-sunken"
          @click="open = false"
        >AI 代办</AppLink>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { BotIcon } from 'lucide-vue-next'
import AppLink from '../ui/AppLink.vue'

const router = useRouter()
const open = ref(false)
let closeTimer = null

function openMenu() {
  if (closeTimer) { clearTimeout(closeTimer); closeTimer = null }
  open.value = true
}

function scheduleClose() {
  closeTimer = setTimeout(() => { open.value = false }, 120)
}

function cancelClose() {
  if (closeTimer) { clearTimeout(closeTimer); closeTimer = null }
}

function goChat() {
  open.value = false
  router.push('/ai/chat')
}

onBeforeUnmount(() => {
  if (closeTimer) { clearTimeout(closeTimer); closeTimer = null }
})
</script>
