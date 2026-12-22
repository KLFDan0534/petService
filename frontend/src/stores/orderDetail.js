import { defineStore } from 'pinia'
import { ref } from 'vue'
import {
  getOrder, getTimeline, getConversation,
  markConversationRead as markOrderConversationRead, cancelOrder as cancelOrderApi,
} from '@/api/order'
import { getOrderReport, getBoardingReport } from '@/api/ai'

export const useOrderDetailStore = defineStore('orderDetail', () => {
  const order = ref(null)
  const timeline = ref([])
  const messages = ref([])
  const reports = ref([])
  const loading = ref(true)
  const timelineLoading = ref(false)
  const messageLoading = ref(false)
  const reportLoading = ref(false)
  const error = ref(null)
  const timelineError = ref(false)
  let detailRequest = 0
  let timelineRequest = 0

  async function fetchOrderDetail(id) {
    const request = ++detailRequest
    loading.value = true
    error.value = null
    try {
      const response = await getOrder(id)
      if (request !== detailRequest) return
      if (response.code === 200) {
        order.value = response.data
        if (order.value && !['pending', 'paid', 'confirmed'].includes(order.value.status_wsh)) void fetchTimeline(id)
      } else {
        error.value = response.message || '加载失败'
      }
    } catch (e) {
      if (request === detailRequest) error.value = '网络错误，请稍后重试'
    } finally {
      if (request === detailRequest) loading.value = false
    }
  }

  async function fetchTimeline(orderId) {
    const request = ++timelineRequest
    timelineLoading.value = true
    timelineError.value = false
    try {
      const response = await getTimeline(orderId)
      if (request !== timelineRequest) return
      if (response.code !== 200) throw new Error()
      timeline.value = response.data || []
    } catch {
      if (request === timelineRequest) timelineError.value = true
    } finally {
      if (request === timelineRequest) timelineLoading.value = false
    }
  }

  async function fetchMessages(orderId) {
    messageLoading.value = true
    try {
      const response = await getConversation(orderId)
      if (response.code === 200) {
        messages.value = response.data || []
        await markConversationRead(orderId)
      }
    } catch (e) {
      messages.value = []
    } finally {
      messageLoading.value = false
    }
  }

  async function markConversationRead(orderId) {
    try {
      const response = await markOrderConversationRead(orderId)
      if (response.code === 200) {
        messages.value = messages.value.map(message => ({
          ...message,
          is_read_wsh: true,
          read_wsh: message.read_wsh === 0 ? 1 : message.read_wsh,
        }))
      }
    } catch (e) {
      // Read state is opportunistic; loading messages should not fail because of it.
    }
  }

  async function fetchReports(orderId) {
    reportLoading.value = true
    try {
      const response = await getOrderReport(orderId)
      if (response.code === 200) reports.value = response.data || []
    } catch (e) {
      reports.value = []
    } finally {
      reportLoading.value = false
    }
  }

  async function regenerate(orderId) {
    if (!order.value) return null
    const response = await getBoardingReport({ order_id_wsh: order.value.id_wsh })
    if (response.code === 200) await fetchReports(orderId)
    return response
  }

  async function cancel(id) {
    const response = await cancelOrderApi({ order_id_wsh: id })
    if (response.code === 200) {
      await fetchOrderDetail(id)
      return { success: true }
    }
    return { success: false, message: response.message }
  }

  function $reset() {
    order.value = null
    timeline.value = []
    timelineError.value = false
    detailRequest++
    timelineRequest++
    messages.value = []
    reports.value = []
    loading.value = true
    timelineLoading.value = false
    messageLoading.value = false
    reportLoading.value = false
    error.value = null
  }

  return {
    order,
    timeline,
    messages,
    reports,
    loading,
    timelineLoading,
    messageLoading,
    reportLoading,
    error,
    timelineError,
    fetchOrderDetail,
    fetchTimeline,
    fetchMessages,
    markConversationRead,
    fetchReports,
    regenerate,
    cancel,
    $reset
  }
})
