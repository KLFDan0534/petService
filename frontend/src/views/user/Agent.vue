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
          <p class="ag-eyebrow">AGENT · AiServices + @Tool</p>
          <h1 class="ag-title">智能助手</h1>
          <p class="ag-sub">它会自己决定调用哪个工具：先查你的宠物，再搜服务、算价格，最后给出回答。工具调用循环由 LangChain4j 的 AiServices 自动完成。</p>
        </div>
        <button type="button" class="cta cta-outline" @click="newSession">新会话</button>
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

        <form class="ag-input" @submit.prevent="send">
          <textarea
            v-model.trim="input"
            rows="2"
            maxlength="500"
            placeholder="例如：帮我算一下我家猫寄养 3 晚多少钱？"
            :disabled="loading"
            @keydown.enter.exact.prevent="send"
          />
          <button v-if="loading" type="button" class="cta cta-outline" @click="stop">停止</button>
          <button v-else type="submit" class="cta cta-primary" :disabled="!input">发送</button>
        </form>
      </section>
    </div>
  </div>
</template>

<script setup>
import { nextTick, ref } from 'vue'
import { agentChatStream } from '@/api/agent'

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
  if (!input.value || loading.value) return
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
  try {
    await agentChatStream(
      { message_wsh: text, session_id_wsh: sessionId.value || undefined },
      {
        signal: controller.signal,
        onEvent(event, payload) {
          if (event === 'meta') {
            if (payload.session_id_wsh) sessionId.value = payload.session_id_wsh
          } else if (event === 'tool') {
            aiMsg.toolStatus = toolLabels[payload.name] || '正在调用工具…'
          } else if (event === 'delta') {
            aiMsg.content += payload.text || ''
            aiMsg.toolStatus = ''
            scrollToBottom()
          } else if (event === 'done') {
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
