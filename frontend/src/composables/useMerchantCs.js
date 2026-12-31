import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { contactMerchantCs } from '@/api/chat'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'

// 联系商家客服：按商家随机分配客服并打开聊天页，服务页/商家主页/订单页共用
export function useMerchantCs() {
  const route = useRoute()
  const router = useRouter()
  const authStore = useAuthStore()
  const appStore = useAppStore()
  const contacting = ref(false)

  async function contactMerchantService(merchantId, orderId) {
    if (contacting.value) return
    if (!authStore.isLoggedIn) {
      if (route?.fullPath) appStore.loginRedirectPath = route.fullPath
      appStore.showLoginPrompt = true
      return
    }
    if (!merchantId) {
      appStore.addToast('缺少商家信息', 'error')
      return
    }
    contacting.value = true
    try {
      const res = await contactMerchantCs(merchantId)
      if (res.code !== 200 || !res.data?.user_id_wsh) {
        appStore.addToast(res.message || '该商家暂无客服', 'error')
        return
      }
      await router.push({
        path: '/chat',
        query: {
          userId: res.data.user_id_wsh,
          ...(orderId ? { orderId } : {}),
          name: res.data.name_wsh || '',
          merchantName: res.data.merchant_name_wsh || '',
        },
      })
    } catch (error) {
      appStore.addToast(error?.response?.data?.message || error?.message || '联系商家客服失败', 'error')
    } finally {
      contacting.value = false
    }
  }

  return { contacting, contactMerchantService }
}
