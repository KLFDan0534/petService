<template>
  <aside v-if="notice" aria-label="公告" class="border-b-2 border-outline bg-surface">
    <Container class-name="flex items-center gap-3 py-1">
      <p class="min-w-0 flex-1">
        <AppLink
          :href="`/notices/${notice.id_wsh}`"
          :label="notice.title_wsh || '公告'"
          class="font-bold underline decoration-2 underline-offset-4"
        >
          {{ notice.title_wsh || '看看这条公告' }}
        </AppLink>
      </p>
      <IconButton plain label="关闭这条公告" @click="close(notice)">
        <XIcon :size="18" :stroke-width="2.5" />
      </IconButton>
    </Container>
  </aside>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { XIcon } from 'lucide-vue-next'
import { dismissPopup, getPopupNotices } from '@/api/notice'
import { normalizeList } from '../lib/list'
import AppLink from './AppLink.vue'
import Container from './Container.vue'
import IconButton from './IconButton.vue'

const items = ref([])
const closed = ref([])
const notice = computed(() => items.value.find((item) => !closed.value.includes(item.id_wsh)))

async function load() {
  try {
    const response = await getPopupNotices()
    if (response?.code === 200) items.value = normalizeList(response.data)
  } catch {
    items.value = []
  }
}

function close(item) {
  closed.value = [...closed.value, item.id_wsh]
  dismissPopup(item.id_wsh).catch(() => undefined)
}

onMounted(load)
</script>
