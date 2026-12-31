import { defineStore } from 'pinia'
import { ref } from 'vue'
import { useAuthStore } from './auth'

// App.vue 维护全局客服会话提醒，打开聊天页后同步更新会话列表。
export const useCsChatStore = defineStore('csChat', () => {
  const unreadCount = ref(0)           // 会话内新收到的未读消息数
  const incomingNotice = ref(null)     // 最近一条新消息，用于右上角浮窗
  const activeKey = ref(null)
  const listening = ref(false)

  let eventSource = null
  let audioCtx = null
  let noticeTimer = null
  let reconnectTimer = null
  let reconnectAttempts = 0
  const listeners = new Set()

  function playSound() {
    try {
      if (!audioCtx) {
        const Ctor = window.AudioContext || window.webkitAudioContext
        if (!Ctor) return
        audioCtx = new Ctor()
      }
      const ctx = audioCtx
      if (ctx.state === 'suspended') ctx.resume().catch(() => {})
      const oscillator = ctx.createOscillator()
      const gain = ctx.createGain()
      oscillator.type = 'sine'
      oscillator.frequency.setValueAtTime(880, ctx.currentTime)
      oscillator.frequency.exponentialRampToValueAtTime(1320, ctx.currentTime + 0.15)
      gain.gain.setValueAtTime(0.0001, ctx.currentTime)
      gain.gain.exponentialRampToValueAtTime(0.25, ctx.currentTime + 0.02)
      gain.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + 0.35)
      oscillator.connect(gain)
      gain.connect(ctx.destination)
      oscillator.start(ctx.currentTime)
      oscillator.stop(ctx.currentTime + 0.35)
    } catch (e) { /* 忽略声音失败 */ }
  }

  function onMessage(callback) {
    listeners.add(callback)
    return () => listeners.delete(callback)
  }

  function triggerNotice(payload) {
    incomingNotice.value = { ...payload, time: Date.now() }
    unreadCount.value += 1
    playSound()
    clearTimeout(noticeTimer)
    noticeTimer = setTimeout(() => { incomingNotice.value = null }, 6000)
  }

  function handleChatMessage(msg) {
    const userId = msg?.from_user_id_wsh
    const orderId = msg?.order_id_wsh
    const selfId = useAuthStore().user?.id_wsh
    if (userId == null || userId === selfId || msg.to_user_id_wsh !== selfId) return
    listeners.forEach(callback => callback(msg))
    if (activeKey.value === `${userId}/${orderId || ''}`) return
    triggerNotice({
      orderId, userId,
      name: msg.from_user_name_wsh || `用户#${userId}`,
      preview: msg.file_url_wsh ? '[图片]' : msg.content_wsh,
    })
  }

  function connect(force = false) {
    if (listening.value && !force) return
    disconnect(false)
    const authStore = useAuthStore()
    const token = authStore.token
    if (!token || !authStore.isCs) return
    listening.value = true
    try {
      eventSource = new EventSource(`/api/chat-events/stream?token=${encodeURIComponent(token)}`)
      eventSource.addEventListener('chat-message', (event) => {
        try { handleChatMessage(JSON.parse(event.data)) } catch (e) { /* 忽略异常事件 */ }
      })
      eventSource.onerror = () => {
        if (eventSource) { eventSource.close(); eventSource = null }
        listening.value = false
        scheduleReconnect()
      }
    } catch (e) {
      listening.value = false
    }
  }

  function scheduleReconnect() {
    if (reconnectAttempts >= 10) return
    reconnectAttempts++
    const delay = Math.min(2000 * Math.pow(1.5, reconnectAttempts - 1), 30000)
    clearTimeout(reconnectTimer)
    reconnectTimer = setTimeout(() => {
      const authStore = useAuthStore()
      if (authStore.token) connect(true)
    }, delay)
  }

  function disconnect(clearListeners = true) {
    clearTimeout(noticeTimer)
    clearTimeout(reconnectTimer)
    if (eventSource) { eventSource.close(); eventSource = null }
    eventSource = null
    listening.value = false
    if (audioCtx && audioCtx.close) audioCtx.close().catch(() => {})
    audioCtx = null
    if (clearListeners) {
      resetUnread()
      clearActive()
      reconnectAttempts = 0
      listeners.clear()
    }
  }

  function resetUnread() {
    unreadCount.value = 0
    incomingNotice.value = null
    clearTimeout(noticeTimer)
  }

  function setActive(key) { activeKey.value = key }
  function clearActive() { activeKey.value = null }
  function dismissNotice() { incomingNotice.value = null }

  return {
    unreadCount, incomingNotice, listening,
    onMessage, connect, disconnect, resetUnread, dismissNotice, setActive, clearActive,
  }
})
