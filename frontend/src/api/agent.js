import request from '@/utils/request'

// 智能体对话（流式）：POST /api/agent/chat 返回 text/event-stream，服务端依次推送
// meta（会话ID）→ tool（工具调用进度）→ delta（正文增量）→ booking（可选预约预览）→ done（完整回复）/ error（错误）。
// 用 fetch + ReadableStream 逐帧解析（axios 拿不到分片），每解析出一帧调用一次 onEvent(event, payload)。
// 建流前失败（401/403/400 等）后端返回普通 JSON 信封，这里读出 message 抛 Error 给页面展示。
export async function agentChatStream(data, { signal, onEvent } = {}) {
  const token = localStorage.getItem('token')
  const res = await fetch('/api/agent/chat', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      // 同时声明可接受 JSON：建流前失败的 JSON 错误响应才不会因 Accept 不匹配被拒
      Accept: 'text/event-stream, application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify(data),
    signal,
  })

  const contentType = res.headers.get('content-type') || ''
  if (!res.ok || !contentType.includes('text/event-stream')) {
    let message = '请求失败，请稍后重试。'
    try {
      const body = await res.json()
      if (body && body.message) message = body.message
    } catch {
      // 响应不是 JSON，保留默认文案
    }
    throw new Error(message)
  }

  const reader = res.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  const dispatch = (frame) => {
    let eventName = 'message'
    const dataLines = []
    for (const line of frame.split(/\r?\n/)) {
      if (line.startsWith('event:')) eventName = line.slice(6).trim()
      else if (line.startsWith('data:')) dataLines.push(line.slice(5).trimStart())
    }
    if (!dataLines.length) return
    const raw = dataLines.join('\n')
    let payload = raw
    try {
      payload = JSON.parse(raw)
    } catch {
      // 保留原始文本
    }
    onEvent?.(eventName, payload)
  }

  try {
    for (;;) {
      const { value, done } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      let match
      // SSE 以空行分帧；网络分片可能把一帧切开，靠 buffer 续上
      while ((match = /\r?\n\r?\n/.exec(buffer))) {
        const frame = buffer.slice(0, match.index)
        buffer = buffer.slice(match.index + match[0].length)
        dispatch(frame)
      }
    }
    buffer += decoder.decode()
    if (buffer.trim()) dispatch(buffer)
  } catch (e) {
    // onEvent 抛错（error 事件）或中止时取消底层流，避免连接悬挂
    reader.cancel().catch(() => {})
    throw e
  }
}

export async function changeBookingCoupon(token, couponId) {
  const { data } = await request.post('/api/agent/booking/coupon', { token_wsh: token, coupon_id_wsh: couponId })
  if (data.code !== 200) throw new Error(data.message || '无法更新报价')
  return data.data
}

export async function confirmBooking(token, contact, phone) {
  const { data } = await request.post('/api/agent/booking/confirm', { token_wsh: token, contact_wsh: contact, phone_wsh: phone })
  if (data.code !== 200 || !data.data) throw new Error(data.message || '预约失败')
  return data.data
}
