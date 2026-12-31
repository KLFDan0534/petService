<template>
  <!-- data-ai-ignore：整个浮窗不进入元素采集清单，也不会被 AI 自己点到 -->
  <div class="voice-agent" data-ai-ignore>
    <section v-if="open" class="va-panel" aria-label="语音操作助手">
      <header class="va-head">
        <strong>语音操作助手</strong>
        <button type="button" class="va-close" aria-label="收起语音助手" @click="open = false">×</button>
      </header>

      <p class="va-status" :class="`is-${status}`">{{ statusText }}</p>
      <!-- 当前麦克风：戴耳机没识别时，先看这里是不是切到了耳机麦克风、有没有采到声音 -->
      <p v-if="active && micInfo.label" class="va-mic" :class="{ 'is-silent': !micHeard }">
        麦克风：{{ micInfo.label }}<span v-if="micInfo.sampleRate"> · {{ micInfo.sampleRate }}Hz</span>
        <span v-if="!micHeard"> · 尚未收到声音</span>
      </p>
      <p v-if="active && latency" class="va-mic">
        <span v-if="latency.start != null">收音结束至操作约 {{ latency.start }} ms · </span>
        <span v-else-if="latency.transcript != null">转写至操作 {{ latency.transcript }} ms · </span>
        首个操作{{ latency.duration == null ? '执行中' : `耗时 ${latency.duration} ms` }}
      </p>
      <p v-if="error" class="va-error" role="alert">{{ error }}</p>

      <div class="va-lines" aria-live="polite">
        <p v-for="(line, index) in lines" :key="index" class="va-line" :class="`is-${line.role}`">{{ line.text }}</p>
        <p v-if="!lines.length" class="va-hint">点“开始对话”说话，或直接在下面打字：帮我点第二个服务的立即预约</p>
      </div>

      <button v-if="active" type="button" class="va-btn is-stop" @click="stop()">停止</button>
      <button v-else type="button" class="va-btn" @click="start()">开始对话</button>

      <form class="va-form" @submit.prevent="submitText">
        <input
          v-model="draft"
          type="text"
          class="va-input"
          maxlength="500"
          placeholder="也可以直接打字：点第二个立即预约"
          aria-label="文字指令输入框"
        />
        <button type="submit" class="va-send" :disabled="!draft.trim()">发送</button>
      </form>
      <div class="va-log-actions">
        <button type="button" @click="downloadTrace">导出操作日志</button>
        <button type="button" @click="clearTrace">清空本页日志</button>
      </div>
    </section>

    <button v-else type="button" class="va-fab" @click="open = true">语音操作</button>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useVoiceAgent } from '@/ai/useVoiceAgent'

const open = ref(false)
const draft = ref('')
const router = useRouter()
const { status, mode, lines, error, micInfo, micHeard, latency, start, stop, sendText, downloadTrace, clearTrace } = useVoiceAgent(router)

const active = computed(() => !['idle', 'error'].includes(status.value))
const statusText = computed(() => {
  // 纯文字会话（没开麦克风）连接成功后不提示“请说”
  if (status.value === 'listening' && mode.value === 'text') return '已连接，可以直接打字'
  return {
    idle: '未开始',
    connecting: '连接语音服务中…',
    listening: '聆听中，请说',
    thinking: '思考中…',
    acting: '正在操作界面…',
    error: '出错了',
  }[status.value] || status.value
})

/** 打字发送：语音会话开着就注入当前对话；没开会话则自动开一个纯文字会话。 */
function submitText() {
  const text = draft.value.trim()
  if (!text) return
  if (sendText(text)) draft.value = ''
}
</script>

<style scoped>
.voice-agent {
  position: fixed;
  /* 让出右下角回到顶部按钮的位置（48px 按钮 + 24px 边距 + 12px 间隙） */
  right: 84px;
  bottom: 24px;
  z-index: 9990;
  font-family: inherit;
}
@media (max-width: 720px) {
  .voice-agent {
    right: 76px;
    bottom: 16px;
  }
}
.va-fab {
  padding: 10px 16px;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  background: var(--color-primary, #2563eb);
  border: none;
  border-radius: 999px;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.28);
  cursor: pointer;
}
.va-panel {
  display: grid;
  gap: 10px;
  width: min(340px, calc(100vw - 104px));
  padding: 14px;
  background: var(--color-card, #fff);
  border: 1px solid var(--color-border, #e2e8f0);
  border-radius: 14px;
  box-shadow: 0 18px 46px rgba(15, 23, 42, 0.24);
}
.va-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
}
.va-close {
  width: 26px;
  height: 26px;
  font-size: 16px;
  line-height: 1;
  color: var(--color-muted-foreground, #64748b);
  background: transparent;
  border: none;
  border-radius: 6px;
  cursor: pointer;
}
.va-close:hover { background: var(--color-muted, #f1f5f9); }
.va-status {
  margin: 0;
  font-size: 12px;
  font-weight: 600;
  color: var(--color-muted-foreground, #64748b);
}
.va-status.is-listening { color: var(--color-success, #16a34a); }
.va-status.is-thinking, .va-status.is-acting { color: var(--color-primary, #2563eb); }
.va-status.is-error { color: var(--color-danger, #dc2626); }
.va-mic {
  margin: 0;
  font-size: 11.5px;
  line-height: 1.5;
  color: var(--color-muted-foreground, #64748b);
  word-break: break-all;
}
.va-mic.is-silent { color: var(--color-warning, #d97706); }
.va-log-actions { display: flex; justify-content: space-between; }
.va-log-actions button {
  border: 0;
  padding: 3px 0;
  background: none;
  color: var(--color-muted-foreground, #64748b);
  font-size: 12px;
  cursor: pointer;
}
.va-error {
  margin: 0;
  font-size: 12px;
  color: var(--color-danger, #dc2626);
}
.va-lines {
  display: grid;
  gap: 6px;
  max-height: 190px;
  overflow-y: auto;
}
.va-line,
.va-hint {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.5;
}
.va-hint { color: var(--color-muted-foreground, #64748b); }
.va-line.is-user { color: var(--color-foreground, #0f172a); }
.va-line.is-assistant { color: var(--color-muted-foreground, #475569); }
.va-line.is-ui {
  padding: 4px 8px;
  color: var(--color-primary, #2563eb);
  background: var(--color-muted, #eff6ff);
  border-radius: 6px;
}
.va-btn {
  width: 100%;
  padding: 9px 12px;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  background: var(--color-primary, #2563eb);
  border: none;
  border-radius: 8px;
  cursor: pointer;
}
.va-btn.is-stop { background: var(--color-danger, #dc2626); }
.va-form {
  display: flex;
  gap: 6px;
}
.va-input {
  flex: 1;
  min-width: 0;
  height: 34px;
  padding: 0 10px;
  font-size: 12.5px;
  font-family: inherit;
  color: var(--color-foreground, #0f172a);
  background: var(--color-card, #fff);
  border: 1px solid var(--color-border, #e2e8f0);
  border-radius: 8px;
}
.va-input:focus {
  outline: none;
  border-color: var(--color-primary, #2563eb);
}
.va-send {
  flex: 0 0 auto;
  height: 34px;
  padding: 0 12px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--color-foreground, #0f172a);
  background: var(--color-muted, #f1f5f9);
  border: 1px solid var(--color-border, #e2e8f0);
  border-radius: 8px;
  cursor: pointer;
}
.va-send:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
