<template>
  <div class="agent-page page-shell section-stack">
    <PageHeader
      title="智能助手"
      description="告诉我宠物、服务和时间，我会查询空档并报价。核对后再确认预约，请勿在聊天中发送密码或联系方式。"
    >
      <button type="button" class="btn btn-secondary" :disabled="busy" @click="newSession">
        新会话
      </button>
    </PageHeader>

    <section class="card chat-panel" aria-label="对话">
      <div ref="messagesRef" class="message-list" :aria-busy="loading">
        <EmptyState
          v-if="!messages.length"
          icon="问"
          title="试试这样问"
          description="可以直接询问宠物档案、服务价格、可预约时间或近期订单。"
        >
          <div class="suggestion-list">
            <button
              v-for="suggestion in suggestions"
              :key="suggestion"
              type="button"
              class="btn btn-secondary btn-sm"
              @click="useSuggestion(suggestion)"
            >
              {{ suggestion }}
            </button>
          </div>
        </EmptyState>

        <article
          v-for="message in messages"
          :key="message.id"
          class="message-row"
          :class="{ 'is-user': message.role === 'user' }"
        >
          <div class="message-bubble">
            <p class="message-text">
              {{ message.content }}<span v-if="message.streaming" class="message-cursor" aria-hidden="true" />
            </p>
            <p v-if="message.toolStatus" class="message-status">{{ message.toolStatus }}</p>
            <p v-else-if="message.streaming && !message.content" class="message-status">正在思考…</p>
          </div>
        </article>
      </div>
    </section>

    <form v-if="booking" class="card booking-panel ag-booking" @submit.prevent="confirm">
      <h2>核对预约</h2>
      <p class="booking-summary">
        <strong>{{ booking.pet_wsh }} · {{ booking.service_wsh }}</strong>
        <span>
          {{ booking.merchant_wsh }} · {{ formatTime(quote.delivery_time_wsh) }} 至
          {{ formatTime(quote.pickup_time_wsh) }}
        </span>
        <span>门店地址 {{ quote.merchant_address_wsh || '待门店补充' }}</span>
      </p>
      <p v-if="quote.billing_unit_wsh" class="booking-line">
        单价 ¥{{ money(quote.unit_price_wsh) }}/{{ units[quote.billing_unit_wsh] }} · {{ quantityText }}
      </p>
      <p class="booking-line">
        原价 ¥{{ money(quote.total_amount_wsh) }} · 优惠券抵扣 ¥{{ money(quote.coupon_discount_wsh) }}
      </p>

      <label class="booking-field">
        <span>优惠券</span>
        <select
          :value="booking.coupon_id_wsh ?? ''"
          :disabled="busy || !booking.coupons_wsh.length"
          @change="changeCoupon"
        >
          <option value="">{{ booking.coupons_wsh.length ? '不使用优惠券' : '暂无可用优惠券' }}</option>
          <option
            v-for="item in booking.coupons_wsh"
            :key="item.id_wsh"
            :value="item.id_wsh"
          >
            {{ item.name_wsh }} · 满 ¥{{ money(item.threshold_wsh) }} 减 ¥{{ money(item.amount_wsh) }}
          </option>
        </select>
      </label>

      <div class="contact-fields">
        <label class="booking-field">
          <span>联系人</span>
          <input v-model.trim="contact" maxlength="50" required :disabled="busy">
        </label>
        <label class="booking-field">
          <span>联系电话</span>
          <input
            v-model.trim="phone"
            type="tel"
            maxlength="20"
            placeholder="至少 6 位数字"
            required
            :disabled="busy"
          >
        </label>
      </div>

      <p class="booking-note">
        请自行送宠到店并到店接回。联系方式的修改仅用于本次预约。报价 10 分钟内有效，确认后前往支付中心，不会自动扣款。
      </p>
      <button type="submit" class="btn btn-primary" :disabled="busy || !contact || !validPhone">
        {{ busy ? '处理中…' : `确认预约 · 应付 ¥${money(quote.final_amount_wsh)}` }}
      </button>
    </form>

    <p v-if="bookingError" class="inline-alert" role="alert">
      {{ bookingError }}
      <router-link to="/orders">查看我的订单</router-link>
    </p>

    <form class="chat-composer ag-input" @submit.prevent="send">
      <textarea
        v-model.trim="input"
        rows="2"
        maxlength="500"
        placeholder="例如：帮我算一下我家猫寄养 3 晚多少钱？"
        :disabled="loading || busy"
        @keydown.enter.exact.prevent="send"
      />
      <button v-if="loading" type="button" class="btn btn-secondary" @click="stop">停止</button>
      <button v-else type="submit" class="btn btn-primary" :disabled="!input || busy">发送</button>
    </form>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import { agentChatStream, changeBookingCoupon, confirmBooking } from '@/api/agent'
import { isContactPhone, useBookingContact } from '@/composables/useBookingContact'

const router = useRouter()
const booking = ref(null)
const quote = computed(() => booking.value?.quote_wsh)
const units = { night: '夜', session: '次', hour: '小时' }
const quantityText = computed(() => {
  const {
    billing_unit_wsh: unit,
    quantity_wsh: quantity,
    duration_minutes_wsh: minutes,
  } = quote.value
  return unit === 'hour' ? `共 ${quantity * minutes} 分钟` : `共 ${quantity} ${units[unit]}`
})
const { contact, phone } = useBookingContact(() => Boolean(booking.value))
const validPhone = computed(() => isContactPhone(phone.value))
const bookingError = ref('')
const busy = ref(false)
const money = amount => Number(amount || 0).toFixed(2)
const formatTime = time => time?.replace('T', ' ').slice(0, 16)

function resetBooking() {
  booking.value = null
  bookingError.value = ''
}

async function changeCoupon(event) {
  if (busy.value || !booking.value) return
  busy.value = true
  try {
    booking.value = await changeBookingCoupon(
      booking.value.token_wsh,
      Number(event.target.value) || null,
    )
  } catch (error) {
    resetBooking()
    bookingError.value = error?.response?.data?.message
      || error.message
      || '换券失败，请重新询价。'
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
    bookingError.value = error?.response?.data?.message
      || '请先核对订单状态，未下单时再重新询价。'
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
  const aiMessage = messages.value[messages.value.length - 1]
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
            aiMessage.toolStatus = toolLabels[payload.name] || '正在调用工具…'
          } else if (event === 'delta') {
            aiMessage.content += payload.text || ''
            aiMessage.toolStatus = ''
            scrollToBottom()
          } else if (event === 'booking') {
            preview = payload
          } else if (event === 'done') {
            booking.value = preview
            if (payload.session_id_wsh) sessionId.value = payload.session_id_wsh
            if (payload.reply_wsh) aiMessage.content = payload.reply_wsh
            finished = true
          } else if (event === 'error') {
            throw new Error(payload.message || '服务暂时不可用，请稍后再试。')
          }
        },
      },
    )
    if (!finished) {
      throw new Error(
        aiMessage.content
          ? '回答已中断，请重试。'
          : '服务暂时不可用，请稍后再试。',
      )
    }
  } catch (error) {
    if (error?.name === 'AbortError') {
      if (!aiMessage.content) aiMessage.content = '已停止生成。'
    } else {
      const message = error instanceof TypeError
        ? '网络异常，请检查网络后重试。'
        : (error?.message || '请求失败，请稍后重试。')
      aiMessage.content = aiMessage.content
        ? `${aiMessage.content}\n（${message}）`
        : message
    }
  } finally {
    aiMessage.streaming = false
    aiMessage.toolStatus = ''
    loading.value = false
    controller = null
    scrollToBottom()
  }
}

function scrollToBottom() {
  nextTick(() => {
    const element = messagesRef.value
    if (element) element.scrollTop = element.scrollHeight
  })
}
</script>

<style scoped>
.agent-page {
  width: 100%;
}

.chat-panel {
  padding: var(--space-5);
}

.message-list {
  display: grid;
  align-content: start;
  gap: var(--space-4);
  min-height: calc(var(--space-16) * 5);
  max-height: calc(var(--space-16) * 8);
  overflow-y: auto;
}

.suggestion-list {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: var(--space-2);
}

.message-row {
  display: flex;
}

.message-row.is-user {
  justify-content: flex-end;
}

.message-bubble {
  max-width: 84%;
  padding: var(--space-3) var(--space-4);
  color: var(--ref-ink);
  background: var(--ref-canvas);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.message-row.is-user .message-bubble {
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border-color: var(--ref-brand);
}

.message-text {
  line-height: var(--leading-relaxed);
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.message-status {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.message-row.is-user .message-status {
  color: var(--ref-on-brand);
}

.message-cursor {
  display: inline-block;
  width: 2px;
  height: 1em;
  margin-left: var(--space-1);
  vertical-align: -0.12em;
  background: currentColor;
  animation: cursor-blink 1s steps(2, start) infinite;
}

@keyframes cursor-blink {
  to {
    visibility: hidden;
  }
}

.booking-panel {
  display: grid;
  gap: var(--space-3);
}

.booking-panel h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
}

.booking-summary {
  display: grid;
  gap: var(--space-1);
  color: var(--ref-ink-soft);
}

.booking-summary strong {
  color: var(--ref-ink);
}

.booking-line,
.booking-note {
  color: var(--ref-ink-soft);
}

.booking-note {
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.booking-field {
  display: grid;
  gap: var(--space-2);
  min-width: 0;
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.contact-fields {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}

.inline-alert {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line));
  border-radius: var(--radius-control);
}

.chat-composer {
  display: flex;
  align-items: flex-end;
  gap: var(--space-3);
  padding: var(--space-4);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-sm);
}

.chat-composer textarea {
  min-height: var(--space-16);
  flex: 1;
  resize: none;
}

@media (max-width: 640px) {
  .message-bubble {
    max-width: 100%;
  }

  .contact-fields {
    grid-template-columns: 1fr;
  }

  .chat-composer,
  .inline-alert {
    align-items: stretch;
    flex-direction: column;
  }
}

@media (prefers-reduced-motion: reduce) {
  .message-cursor {
    animation: none;
  }
}
</style>
