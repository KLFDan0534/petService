<template>
  <div class="ag-page">
    <div class="ag-shell">
      <nav class="ag-crumb" aria-label="面包屑">
        <router-link to="/dashboard" class="ag-crumb-link">首页</router-link>
        <span class="ag-crumb-sep" aria-hidden="true">›</span>
        <router-link to="/ai" class="ag-crumb-link">AI 助手</router-link>
        <span class="ag-crumb-sep" aria-hidden="true">›</span>
        <span class="ag-crumb-here">智能助手</span>
      </nav>

      <header class="ag-head">
        <div>
          <p class="ag-eyebrow">宠物服务 · 预约</p>
          <h1 class="ag-title">智能助手</h1>
          <p class="ag-sub">告诉我宠物、服务和时间，我会查询空档并报价。核对后再确认预约，请勿在聊天中发送密码或联系方式。</p>
        </div>
        <button type="button" class="cta cta-outline" :disabled="busy" @click="newSession">新会话</button>
      </header>

      <section class="ag-chat" aria-label="对话">
        <div ref="messagesRef" class="ag-messages">
          <div v-if="!messages.length" class="ag-welcome">
            <p class="ag-welcome-title">试试这样问</p>
            <div class="ag-suggestions">
              <button v-for="s in suggestions" :key="s" type="button" class="ag-chip" @click="useSuggestion(s)">
                {{ s }}
              </button>
            </div>
          </div>

          <div
            v-for="msg in messages"
            :key="msg.id"
            class="ag-row"
            :class="{ 'is-user': msg.role === 'user' }"
          >
            <div class="ag-bubble">
              <p class="ag-text">{{ msg.content }}<span v-if="msg.streaming" class="ag-cursor" aria-hidden="true" /></p>
              <p v-if="msg.toolStatus" class="ag-status">{{ msg.toolStatus }}</p>
              <p v-else-if="msg.streaming && !msg.content" class="ag-status">正在思考…</p>
            </div>
          </div>
        </div>

        <form v-if="booking" class="ag-booking" @submit.prevent="confirm">
          <strong>核对预约 · {{ booking.pet_wsh }} · {{ booking.service_wsh }}</strong>
          <span>{{ booking.merchant_wsh }} · {{ formatTime(quote.delivery_time_wsh) }} 至 {{ formatTime(quote.pickup_time_wsh) }}</span>
          <span v-if="quote.billing_unit_wsh">单价 ¥{{ money(quote.unit_price_wsh) }}/{{ units[quote.billing_unit_wsh] }} · {{ quantityText }}</span>
          <span>原价 ¥{{ money(quote.total_amount_wsh) }} · 优惠券抵扣 ¥{{ money(quote.coupon_discount_wsh) }}</span>
          <label>优惠券
            <select :value="booking.coupon_id_wsh ?? ''" :disabled="busy || !booking.coupons_wsh.length" @change="changeCoupon">
              <option value="">{{ booking.coupons_wsh.length ? '不使用优惠券' : '暂无可用优惠券' }}</option>
              <option v-for="item in booking.coupons_wsh" :key="item.id_wsh" :value="item.id_wsh">{{ item.name_wsh }} · 满 ¥{{ money(item.threshold_wsh) }} 减 ¥{{ money(item.amount_wsh) }}</option>
            </select>
          </label>
          <div class="ag-contact">
            <label>紧急联系人<input v-model.trim="contact" maxlength="50" required :disabled="busy"></label>
            <label>联系电话<input v-model.trim="phone" type="tel" maxlength="20" placeholder="至少 6 位数字" required :disabled="busy"></label>
          </div>
          <span class="ag-status">报价 10 分钟内有效。联系人仅随订单提交，确认后前往支付中心，不会自动扣款。</span>
          <button type="submit" class="cta cta-primary" :disabled="busy || !contact || !validPhone">
            {{ busy ? '处理中…' : `确认预约 · 应付 ¥${money(quote.final_amount_wsh)}` }}
          </button>
        </form>
        <p v-if="bookingError" role="alert">{{ bookingError }} <router-link to="/orders">查看我的订单</router-link></p>
        <form class="ag-input" @submit.prevent="send">
          <textarea
            v-model.trim="input"
            rows="2"
            maxlength="500"
            placeholder="例如：帮我算一下我家猫寄养 3 晚多少钱？"
            :disabled="loading || busy"
            @keydown.enter.exact.prevent="send"
          />
          <button v-if="loading" type="button" class="cta cta-outline" @click="stop">停止</button>
          <button v-else type="submit" class="cta cta-primary" :disabled="!input || busy">发送</button>
        </form>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { agentChatStream, changeBookingCoupon, confirmBooking } from '@/api/agent'

const router = useRouter()
const booking = ref(null)
const quote = computed(() => booking.value?.quote_wsh)
const units = { night: '夜', session: '次', hour: '小时' }
const quantityText = computed(() => {
  const { billing_unit_wsh: unit, quantity_wsh: quantity, duration_minutes_wsh: minutes } = quote.value
  return unit === 'hour' ? `共 ${quantity * minutes} 分钟` : `共 ${quantity} ${units[unit]}`
})
const contact = ref('')
const phone = ref('')
const validPhone = computed(() => /^[0-9+() -]{6,20}$/.test(phone.value) && phone.value.replace(/\D/g, '').length >= 6)
const bookingError = ref('')
const busy = ref(false)
const money = amount => Number(amount || 0).toFixed(2)
const formatTime = time => time?.replace('T', ' ').slice(0, 16)

function resetBooking() {
  booking.value = null
  contact.value = phone.value = bookingError.value = ''
}

async function changeCoupon(event) {
  if (busy.value || !booking.value) return
  busy.value = true
  try {
    booking.value = await changeBookingCoupon(booking.value.token_wsh, Number(event.target.value) || null)
  } catch (error) {
    resetBooking()
    bookingError.value = error?.response?.data?.message || error.message || '换券失败，请重新询价。'
  } finally {
    busy.value = false
  }
}

async function confirm() {
  if (busy.value || !booking.value || !contact.value || !validPhone.value) return
  busy.value = true
  try {
    const orderId = await confirmBooking(booking.value.token_wsh, contact.value, phone.value)
    resetBooking()
    await router.push({ name: 'Payments', query: { orderId } })
  } catch (error) {
    resetBooking()
    bookingError.value = error?.response?.data?.message || '请先核对订单状态，未下单时再重新询价。'
  } finally {
    busy.value = false
  }
}

onBeforeUnmount(stop)

const suggestions = [
  '我有哪些宠物？',
  '平台上有哪些寄养服务？',
  '帮我算一下我家猫寄养 3 晚多少钱？',
  '查一下我最近的订单',
]

// 工具名 → 给用户看的进度提示（后端 tool 事件只带工具名）
const toolLabels = {
  listMyPets: '正在查询你的宠物…',
  searchServices: '正在搜索平台服务…',
  checkAvailability: '正在查询可预约时间…',
  previewOrder: '正在计算价格…',
  listMyOrders: '正在查询你的订单…',
}

const messages = ref([])
const input = ref('')
const loading = ref(false)
const sessionId = ref('')
const messagesRef = ref(null)

let controller = null
let seq = 0
const nextId = () => ++seq

function newSession() {
  stop()
  resetBooking()
  sessionId.value = ''
  messages.value = []
  scrollToBottom()
}

function useSuggestion(text) {
  input.value = text
  send()
}

// 停止生成：中止 fetch，send() 的 catch 里按 AbortError 收尾
function stop() {
  if (controller) controller.abort()
}

async function send() {
  if (!input.value || loading.value || busy.value) return
  resetBooking()
  if (/(?:^|\D)\d{6}(?!\d)/.test(input.value)) {
    bookingError.value = '请勿在聊天中发送六位密码或验证码。'
    return
  }
  const text = input.value
  messages.value.push({ id: nextId(), role: 'user', content: text })
  messages.value.push({ id: nextId(), role: 'ai', content: '', toolStatus: '', streaming: true })
  // 必须拿 push 之后的元素（响应式代理）来改，改 push 进去的原始对象不会触发视图更新
  const aiMsg = messages.value[messages.value.length - 1]
  input.value = ''
  loading.value = true
  controller = new AbortController()
  scrollToBottom()
  let finished = false
  let preview = null
  try {
    await agentChatStream(
      { message_wsh: text, session_id_wsh: sessionId.value || undefined },
      {
        signal: controller.signal,
        onEvent(event, payload) {
          if (controller?.signal.aborted) return
          if (event === 'meta') {
            if (payload.session_id_wsh) sessionId.value = payload.session_id_wsh
          } else if (event === 'tool') {
            aiMsg.toolStatus = toolLabels[payload.name] || '正在调用工具…'
          } else if (event === 'delta') {
            aiMsg.content += payload.text || ''
            aiMsg.toolStatus = ''
            scrollToBottom()
          } else if (event === 'booking') {
            preview = payload
          } else if (event === 'done') {
            booking.value = preview
            if (payload.session_id_wsh) sessionId.value = payload.session_id_wsh
            if (payload.reply_wsh) aiMsg.content = payload.reply_wsh
            finished = true
          } else if (event === 'error') {
            // 抛出去交给下面的 catch 统一收尾（同时让 agentChatStream 取消底层流）
            throw new Error(payload.message || '服务暂时不可用，请稍后再试。')
          }
        },
      },
    )
    // 流正常结束却没收到 done：连接被中途掐断
    if (!finished) throw new Error(aiMsg.content ? '回答已中断，请重试。' : '服务暂时不可用，请稍后再试。')
  } catch (e) {
    if (e?.name === 'AbortError') {
      if (!aiMsg.content) aiMsg.content = '已停止生成。'
    } else {
      const message = e instanceof TypeError ? '网络异常，请检查网络后重试。' : (e?.message || '请求失败，请稍后重试。')
      // 已输出部分正文就保留并注明中断原因；一个字都没输出才整段换成错误提示
      aiMsg.content = aiMsg.content ? `${aiMsg.content}\n（${message}）` : message
    }
  } finally {
    aiMsg.streaming = false
    aiMsg.toolStatus = ''
    loading.value = false
    controller = null
    scrollToBottom()
  }
}

function scrollToBottom() {
  nextTick(() => {
    const el = messagesRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}
</script>

<style scoped>
.ag-booking { display: grid; gap: 12px; padding: 18px; background: var(--ref-surface); border: 1px solid var(--ref-line); border-radius: 14px; font-size: 14px; }
.ag-booking label { display: grid; gap: 6px; min-width: 0; }
.ag-contact { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 12px; }
.ag-booking input, .ag-booking select { width: 100%; min-width: 0; padding: 10px; background: var(--ref-canvas); color: inherit; border: 1px solid var(--ref-line); border-radius: 8px; }

.ag-page {
  width: 100%;
  padding: 6px 0 72px;
  background: var(--ref-canvas);
  color: var(--ref-ink);
}
.ag-shell {
  max-width: 900px;
  margin: 0 auto;
  padding: 0 24px;
}
.ag-crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 18px 0;
  font-size: 13px;
  color: var(--ref-muted);
}
.ag-crumb-link { color: var(--ref-muted); text-decoration: none; }
.ag-crumb-link:hover { color: var(--ref-ink); }
.ag-crumb-here { color: var(--ref-ink); }
.ag-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 0 24px;
  border-bottom: 1px solid var(--ref-line);
}
.ag-eyebrow {
  margin: 0 0 8px;
  font-size: 11px;
  letter-spacing: 0.12em;
  color: var(--ref-muted);
}
.ag-title {
  margin: 0;
  font-size: 28px;
  font-weight: 600;
  letter-spacing: -0.01em;
}
.ag-sub {
  margin: 8px 0 0;
  max-width: 620px;
  font-size: 13.5px;
  line-height: 1.7;
  color: var(--ref-muted);
}
.ag-chat {
  margin-top: 22px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.ag-messages {
  min-height: 360px;
  max-height: 560px;
  overflow-y: auto;
  padding: 20px;
  border: 1px solid var(--ref-line);
  border-radius: 14px;
  background: var(--ref-surface);
}
.ag-welcome {
  padding: 40px 0;
  text-align: center;
}
.ag-welcome-title {
  margin: 0 0 14px;
  font-size: 14px;
  color: var(--ref-muted);
}
.ag-suggestions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
}
.ag-chip {
  padding: 7px 14px;
  border: 1px solid var(--ref-line);
  border-radius: 999px;
  background: var(--ref-canvas);
  color: var(--ref-ink);
  font-size: 13px;
  cursor: pointer;
}
.ag-chip:hover { border-color: var(--ref-ink); }
.ag-row {
  display: flex;
  margin-bottom: 14px;
}
.ag-row.is-user { justify-content: flex-end; }
.ag-bubble {
  max-width: 84%;
  padding: 12px 16px;
  border-radius: 12px;
  background: var(--ref-canvas);
  border: 1px solid var(--ref-line);
}
.ag-row.is-user .ag-bubble {
  background: var(--ref-ink);
  color: var(--ref-canvas);
  border-color: var(--ref-ink);
}
.ag-text {
  margin: 0;
  font-size: 14px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}
.ag-status {
  margin: 6px 0 0;
  font-size: 12.5px;
  color: var(--ref-muted);
}
.ag-cursor {
  display: inline-block;
  width: 2px;
  height: 1em;
  margin-left: 2px;
  vertical-align: -0.12em;
  background: currentColor;
  animation: ag-blink 1s steps(2, start) infinite;
}
@keyframes ag-blink {
  to { visibility: hidden; }
}
@media (prefers-reduced-motion: reduce) {
  .ag-cursor { animation: none; }
}
.ag-input {
  display: flex;
  gap: 10px;
  align-items: flex-end;
}
.ag-input textarea {
  flex: 1;
  resize: none;
  padding: 12px 14px;
  border: 1px solid var(--ref-line);
  border-radius: 12px;
  background: var(--ref-surface);
  color: var(--ref-ink);
  font-size: 14px;
  line-height: 1.6;
  font-family: inherit;
  outline: none;
}
.ag-input textarea:focus { border-color: var(--ref-ink); }
@media (max-width: 640px) {
  .ag-shell { padding: 0 16px; }
  .ag-head { flex-direction: column; align-items: flex-start; }
  .ag-bubble { max-width: 100%; }
}
</style>
