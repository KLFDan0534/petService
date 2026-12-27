<template>
  <AppDialog
    :visible="Boolean(currentNotice)"
    :title="currentNotice?.title_wsh || '公告'"
    :width="480"
    @close="dismiss(currentIndex)"
  >
    <div class="popup-body">{{ currentNotice?.content_wsh }}</div>
    <template #footer>
      <div class="popup-footer">
        <span class="popup-counter">
          {{ popups.length > 1 ? `${currentIndex + 1} / ${popups.length}` : '公告' }}
        </span>
        <button class="btn btn-primary btn-sm" type="button" @click="dismiss(currentIndex)">
          {{ popups.length > 1 ? '下一条' : '我知道了' }}
        </button>
      </div>
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { useAuthStore } from '@/stores/auth'
import { getActiveNotices, getPopupNotices, dismissPopup } from '@/api/notice'

const authStore = useAuthStore()
const popups = ref([])
const currentIndex = ref(0)
let requestId = 0

const currentNotice = computed(() => popups.value[currentIndex.value] || null)

function isPopupNotice(notice) {
  return String(notice?.type_wsh || '').toLowerCase() === 'notice'
    && String(notice?.delivery_type_wsh || '').toLowerCase().includes('popup')
}

function publicReadKey(id) {
  return `notice_read_public_${id}`
}

async function loadPopupNotices() {
  const currentRequestId = ++requestId
  try {
    const loggedIn = authStore.isLoggedIn
    const response = loggedIn
      ? await getPopupNotices()
      : await getActiveNotices({ type: 'notice', _t: Date.now() })
    if (currentRequestId !== requestId) return

    const notices = Array.isArray(response.data) ? response.data : []
    if (response.code !== 200 || notices.length === 0) {
      popups.value = []
      currentIndex.value = 0
      return
    }

    popups.value = loggedIn
      ? notices.filter(isPopupNotice)
      : notices.filter((notice) => (
        isPopupNotice(notice)
        && !localStorage.getItem(publicReadKey(notice.id_wsh))
      ))
    currentIndex.value = 0
  } catch {
    // Announcements are optional and must not interrupt the page.
  }
}

async function dismiss(index) {
  const notice = popups.value[index]
  if (!notice) return
  try {
    if (authStore.isLoggedIn) await dismissPopup(notice.id_wsh)
    else localStorage.setItem(publicReadKey(notice.id_wsh), '1')
  } catch {
    // Keep the notice dismissible even if read-state persistence fails.
  }

  popups.value.splice(index, 1)
  currentIndex.value = Math.min(currentIndex.value, Math.max(0, popups.value.length - 1))
}

watch(
  () => authStore.isLoggedIn,
  loadPopupNotices,
  { immediate: true },
)
</script>

<style scoped>
.popup-body {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  white-space: pre-wrap;
}

.popup-footer {
  display: flex;
  width: 100%;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
}

.popup-counter {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}
</style>
