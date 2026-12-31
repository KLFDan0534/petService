import { defineStore } from 'pinia'
import { ref } from 'vue'
import { useAuthStore } from './auth'
import { getUnreadCount, getNotifications, markAsRead as apiMarkRead, markBatchAsRead as apiMarkBatchRead, markAllAsRead as apiMarkAllAsRead } from '@/api/notification'
import socketManager from '@/utils/SocketManager'

export const useNotificationStore = defineStore('notification', () => {
  const unreadCount = ref(0)
  const notifications = ref([])
  // 列表缓存：只有首次打开或收到新通知/标已读后才重新请求，避免每次悬浮都打接口
  const notificationsLoaded = ref(false)
  let cleanup = null
  let fetchSeq = 0

  // 没登录就别查了，接口只会返回 401
  async function fetchUnreadCount() {
    const authStore = useAuthStore()
    if (!authStore.isLoggedIn) return
    try {
      const r = await getUnreadCount()
      if (r.code === 200) unreadCount.value = r.data.count
    } catch (e) {}
  }

  async function fetchNotifications({ force = false } = {}) {
    const authStore = useAuthStore()
    if (!authStore.isLoggedIn) return
    if (notificationsLoaded.value && !force) return
    const seq = ++fetchSeq
    try {
      const r = await getNotifications()
      if (r.code === 200 && seq === fetchSeq) {
        notifications.value = r.data
        notificationsLoaded.value = true
      }
    } catch (e) {}
  }

  function invalidateNotifications() {
    notificationsLoaded.value = false
  }

  function reset() {
    unreadCount.value = 0
    notifications.value = []
    notificationsLoaded.value = false
  }

  // 标已读成功后就地改这一条，再减一个未读数，不用重拉整个列表
  async function markAsRead(id) {
    const authStore = useAuthStore()
    try {
      const r = await apiMarkRead(id)
      if (r.code === 200) {
        const notif = notifications.value.find(n => n.id_wsh === id)
        if (notif) notif.is_read_wsh = 1
        unreadCount.value = Math.max(0, unreadCount.value - 1)
      }
    } catch (e) {}
  }

  // 列表里的每一项是「同来源聚合」后的一组（group_ids_wsh 为该组全部通知ID）。
  // 点开一组就把整组标已读，红点数量减掉这组的未读数。
  async function markGroupAsRead(item) {
    const authStore = useAuthStore()
    if (!item) return
    const ids = item.group_ids_wsh?.length ? item.group_ids_wsh : (item.id_wsh ? [item.id_wsh] : [])
    const unread = item.group_unread_wsh ?? (item.is_read_wsh ? 0 : 1)
    if (!ids.length || unread <= 0) return
    try {
      const r = await apiMarkBatchRead(ids)
      if (r.code === 200) {
        item.is_read_wsh = 1
        item.group_unread_wsh = 0
        unreadCount.value = Math.max(0, unreadCount.value - unread)
      }
    } catch (e) {}
  }

  async function markAllAsRead() {
    try {
      const r = await apiMarkAllAsRead()
      if (r.code === 200) {
        notifications.value.forEach(n => {
          n.is_read_wsh = 1
          n.group_unread_wsh = 0
        })
        unreadCount.value = 0
        await fetchNotifications({ force: true })
      }
    } catch (e) {}
  }

  // 推送在线时每五分钟校准一次，断线时恢复短轮询。后台标签页回到前台再查。
  function startPolling(intervalMs = 30000) {
    stopPolling()
    let lastCheck = 0
    function sync() {
      if (document.hidden) return
      lastCheck = Date.now()
      fetchUnreadCount()
    }
    socketManager.on('reconnected', sync)
    socketManager.on('notification', () => {
      sync()
      if (!document.hidden) fetchNotifications({ force: true })
    })
    // HTTP/1.1 下多个标签页的 SSE 会占满同源连接，让普通请求一直排队。
    // 仅广播接管信号。其他可见窗口继续按原间隔轮询，隐藏页释放连接。
    const channel = typeof BroadcastChannel === 'function' ? new BroadcastChannel('pet-notifications') : null
    let ownsStream = false
    let refreshList = false
    function releaseStream() {
      if (!ownsStream) return
      ownsStream = false
      socketManager.closeConnection()
      refreshList = notificationsLoaded.value
      invalidateNotifications()
    }
    function activateStream() {
      if (document.hidden || ownsStream) return
      const token = localStorage.getItem('token')
      if (!token) return
      ownsStream = true
      channel?.postMessage('active')
      socketManager.connectSSE('/api/notification-events/stream', token)
      sync()
      if (refreshList) fetchNotifications({ force: true })
    }
    function onVisibilityChange() {
      if (document.hidden) releaseStream()
      else activateStream()
    }
    if (channel) channel.onmessage = ({ data }) => {
      if (data === 'active') releaseStream()
    }
    activateStream()
    const timer = setInterval(() => {
      if (!socketManager.connected || Date.now() - lastCheck >= 300000) sync()
    }, intervalMs)
    document.addEventListener('visibilitychange', onVisibilityChange)
    window.addEventListener('focus', activateStream)
    cleanup = () => {
      clearInterval(timer)
      document.removeEventListener('visibilitychange', onVisibilityChange)
      window.removeEventListener('focus', activateStream)
      channel?.close()
      socketManager.disconnect()
    }
  }

  function stopPolling() {
    if (cleanup) {
      cleanup()
      cleanup = null
    }
  }

  return { unreadCount, notifications, notificationsLoaded, fetchUnreadCount, fetchNotifications, invalidateNotifications, reset, markAsRead, markGroupAsRead, markAllAsRead, startPolling, stopPolling }
})
