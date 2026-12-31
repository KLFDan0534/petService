<template>
  <section
    v-if="count"
    aria-label="平台广告"
    class="wobble mb-2 mt-6 flex h-24 min-w-0 overflow-hidden border-2 border-outline bg-surface"
    @mouseenter="hovered = true"
    @mouseleave="hovered = false"
    @focusin="focused = true"
    @focusout="focused = false"
  >
    <div class="w-28 shrink-0 border-r-2 border-outline sm:w-36">
      <Photo :key="current.id_wsh" :src="current.image_url_wsh" alt="" eager />
    </div>
    <div class="flex min-w-0 flex-1 flex-col justify-between py-2 pl-4 pr-3 sm:flex-row sm:items-center sm:gap-4">
      <p class="line-clamp-2 pr-2 font-bold">
        <AppLink
          v-if="link"
          :href="link"
          :label="title"
          external
          class="hover:underline hover:underline-offset-4"
        >
          {{ title }}
        </AppLink>
        <template v-else>{{ title }}</template>
      </p>
      <div class="flex h-8 shrink-0 items-center gap-1 text-note text-ink-2">
        <span class="mr-auto">广告</span>
        <template v-if="count > 1">
          <button
            type="button"
            aria-label="上一条广告"
            class="grid size-8 place-items-center rounded-full hover:text-ink"
            @click="index = index - 1 + count"
          >
            <ChevronLeftIcon :size="16" />
          </button>
          <span class="tabular-nums">{{ slides.indexOf(current) + 1 }}/{{ count }}</span>
          <button
            type="button"
            aria-label="下一条广告"
            class="grid size-8 place-items-center rounded-full hover:text-ink"
            @click="index = index + 1"
          >
            <ChevronRightIcon :size="16" />
          </button>
        </template>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { ChevronLeftIcon, ChevronRightIcon } from 'lucide-vue-next'
import { toSafeUrl } from '../lib/media'
import AppLink from './AppLink.vue'
import Photo from './Photo.vue'

const INTERVAL = 6000

const props = defineProps({
  banners: { type: Array, default: () => [] },
})

const slides = computed(() => (props.banners || []).filter((item) => item?.id_wsh && item.status_wsh !== 0))
const count = computed(() => slides.value.length)
const index = ref(0)
const hovered = ref(false)
const focused = ref(false)
const paused = computed(() => hovered.value || focused.value)

const current = computed(() => slides.value[((index.value % count.value) + count.value) % count.value])
const title = computed(() => current.value?.title_wsh || '平台精选活动')
const link = computed(() => toSafeUrl(current.value?.link_url_wsh))

let timer = 0
function stop() {
  window.clearInterval(timer)
  timer = 0
}
function start() {
  stop()
  if (count.value < 2 || paused.value) return
  if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return
  timer = window.setInterval(() => {
    index.value += 1
  }, INTERVAL)
}

watch([count, paused, index], start, { immediate: true })
onBeforeUnmount(stop)
</script>
