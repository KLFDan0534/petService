import { computed, ref } from 'vue'
import { normalizeMediaUrl } from '@/utils/media'

export function useAvatar(source) {
  const failed = ref('')
  const url = computed(() => normalizeMediaUrl(source()))
  const avatarUrl = computed(() => url.value === failed.value ? '' : url.value)
  function avatarFailed() { failed.value = url.value }
  return { avatarUrl, avatarFailed }
}
