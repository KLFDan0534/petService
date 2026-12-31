import { computed, nextTick, ref } from 'vue'
import { getMyConversations, getConversations, sendChatMessage, markConversationRead } from '@/api/chat'
import { uploadFileToDirectory } from '@/api/file'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'

// 同一联系人可以同时有普通私聊和多笔订单对话。
export const chatKey = c => `${c.other_user_id_wsh}/${c.order_id_wsh || ''}`

export function useChat(fetchConversations = getMyConversations) {
  const app = useAppStore()
  const auth = useAuthStore()
  const conversations = ref([])
  const convLoading = ref(true)
  const convError = ref('')
  const active = ref(null)
  const activeUserName = computed(() => active.value?.other_user_name_wsh || `用户#${active.value?.other_user_id_wsh}`)
  const messages = ref([])
  const messageBox = ref(null)
  const draft = ref('')
  const sending = ref(false)
  const photoUrls = ref([])
  const fileInput = ref(null)
  let request = 0

  function scrollToBottom() {
    if (messageBox.value) messageBox.value.scrollTop = messageBox.value.scrollHeight
  }

  async function loadConversations() {
    convLoading.value = true
    convError.value = ''
    try {
      const r = await fetchConversations()
      if (r.code !== 200) throw new Error(r.message || '会话加载失败')
      const list = r.data || []
      // 新接入的客服还没有第一条消息，刷新也应保留输入框。
      if (active.value) {
        const index = list.findIndex(c => chatKey(c) === chatKey(active.value))
        if (index < 0) list.unshift(active.value)
        else list[index] = Object.assign(active.value, list[index])
      }
      conversations.value = list
    } catch (e) {
      convError.value = e.response?.data?.message || e.message || '会话加载失败'
      app.addToast(convError.value, 'error')
    } finally {
      convLoading.value = false
    }
  }

  function closeConversation() {
    request++
    active.value = null
    messages.value = []
    draft.value = ''
    photoUrls.value = []
  }

  async function read(c) {
    const { other_user_id_wsh, order_id_wsh } = c
    const r = await markConversationRead({ other_user_id_wsh, order_id_wsh })
    if (r.code === 200) c.unread_count_wsh = 0
  }

  async function openConversation(target) {
    if (sending.value) return
    if (!active.value || chatKey(active.value) !== chatKey(target)) closeConversation()
    const c = conversations.value.find(item => chatKey(item) === chatKey(target)) || target
    if (!conversations.value.includes(c)) conversations.value.unshift(c)
    active.value = c
    const seq = ++request
    const start = messages.value.length
    try {
      const r = await getConversations({ otherUserId: c.other_user_id_wsh, orderId: c.order_id_wsh })
      if (seq !== request || r.code !== 200) return
      // 请求期间也可能已收到 SSE 或自己发出的消息。
      const history = r.data || []
      const ids = new Set(history.map(m => m.id_wsh))
      messages.value = history.concat(messages.value.slice(start).filter(m => !ids.has(m.id_wsh)))
      if (c.unread_count_wsh || history.some(m => m.to_user_id_wsh === auth.user?.id_wsh && !m.read_wsh)) {
        read(active.value).catch(() => {})
      }
      await nextTick()
      scrollToBottom()
    } catch {
      if (seq === request) app.addToast('消息加载失败，请重试', 'error')
    }
  }

  function showMessage(c, msg) {
    c.last_message_wsh = msg.content_wsh || '[图片]'
    c.last_time_wsh = msg.created_at_wsh
    conversations.value = [c, ...conversations.value.filter(item => chatKey(item) !== chatKey(c))]
    if (active.value !== c) {
      c.unread_count_wsh = (c.unread_count_wsh || 0) + 1
      return
    }
    if (!messages.value.some(m => m.id_wsh === msg.id_wsh)) messages.value.push(msg)
    nextTick(scrollToBottom)
  }

  function receive(msg) {
    if (!msg || msg.to_user_id_wsh !== auth.user?.id_wsh) return
    const target = { other_user_id_wsh: msg.from_user_id_wsh, order_id_wsh: msg.order_id_wsh, other_user_name_wsh: msg.from_user_name_wsh }
    const c = conversations.value.find(item => chatKey(item) === chatKey(target)) || target
    showMessage(c, { ...msg, id_wsh: msg.id_wsh ?? msg.message_id_wsh })
    if (active.value === c) read(c).catch(() => {})
  }

  async function handlePhoto(event) {
    const files = Array.from(event.target.files || [])
    event.target.value = ''
    const c = active.value
    for (const file of files) {
      const fd = new FormData()
      fd.append('file', file)
      try {
        const r = await uploadFileToDirectory('chat', fd)
        if (active.value !== c) return
        if (r.code === 200 && r.data?.url_wsh) photoUrls.value.push(r.data.url_wsh)
        else app.addToast(r.message || '照片上传失败', 'error')
      } catch { app.addToast(`照片 ${file.name} 上传失败`, 'error') }
    }
  }

  async function send(event) {
    const c = active.value
    const content = draft.value.trim()
    if (!c || sending.value || event?.isComposing || event?.repeat || (!content && !photoUrls.value.length)) return
    sending.value = true
    const parts = [...photoUrls.value]
    if (content) parts.push(null)
    try {
      for (const url of parts) {
        const r = await sendChatMessage({
          to_user_id_wsh: c.other_user_id_wsh, order_id_wsh: c.order_id_wsh,
          content_wsh: url ? '' : content, type_wsh: url ? 'image' : 'text', file_url_wsh: url,
        })
        if (r.code !== 200 || !r.data) throw new Error(r.message || '发送失败')
        showMessage(c, r.data)
        // 逐条清除成功项，失败后重试不会重复发送前几张照片。
        if (url) photoUrls.value.shift()
        else if (draft.value.trim() === content) draft.value = ''
      }
    } catch (e) { app.addToast(e.response?.data?.message || e.message || '发送失败', 'error') }
    finally { sending.value = false }
  }

  return { conversations, convLoading, convError, loadConversations, active, activeUserName, openConversation,
    closeConversation, messages, messageBox, scrollToBottom, draft, sending, photoUrls, fileInput, handlePhoto, send, receive }
}
