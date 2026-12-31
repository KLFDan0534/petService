import { ref, watch } from 'vue'
import { getAddresses } from '@/api/address'

export function isContactPhone(phone) {
  return /^[0-9+() -]{6,20}$/.test(phone) && phone.replace(/\D/g, '').length >= 6
}

export function useBookingContact(visible) {
  const contact = ref('')
  const phone = ref('')

  watch(visible, async (open, _, onCleanup) => {
    contact.value = phone.value = ''
    if (!open) return

    let closed = false
    onCleanup(() => { closed = true })
    // 读取失败仍可手填，迟到的默认值不能覆盖用户已输入的内容。
    const result = await getAddresses().catch(() => null)
    if (closed || contact.value || phone.value) return
    const saved = result?.data?.find(item => Number(item.is_default_wsh) === 1)
    if (saved) {
      contact.value = saved.name_wsh
      phone.value = saved.phone_wsh
    }
  }, { immediate: true })

  return { contact, phone }
}
