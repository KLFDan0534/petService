<template>
  <div class="ai-home section-stack">
    <PageHeader title="AI 助手" description="咨询照护和平台规则，或者让智能助手帮你查询服务、宠物与预约信息。">
      <router-link to="/ai/chat" class="btn btn-primary">开始对话</router-link>
    </PageHeader>

    <section class="tool-grid" aria-label="AI 助手入口">
      <article v-for="tool in tools" :key="tool.key" class="card tool-card" :class="{ 'tool-card--primary': tool.primary }">
        <div>
          <p class="tool-card__type">{{ tool.type }}</p>
          <h2>{{ tool.title }}</h2>
          <p class="tool-card__description">{{ tool.description }}</p>
        </div>
        <ul class="tool-card__examples" aria-label="示例问题">
          <li v-for="example in tool.examples" :key="example">{{ example }}</li>
        </ul>
        <router-link :to="tool.to" :class="['btn', tool.primary ? 'btn-primary' : 'btn-secondary']">{{ tool.action }}</router-link>
      </article>
    </section>

    <section class="card report-panel" aria-labelledby="report-title">
      <header class="panel-heading">
        <div>
          <h2 id="report-title">宠物健康报告</h2>
          <p>选择一只宠物和它的已完成订单，生成寄养总结或照护建议。历史报告仍可在宠物档案中查看。</p>
        </div>
        <router-link to="/pets" class="btn btn-secondary btn-sm">打开宠物档案</router-link>
      </header>

      <div v-if="optionsLoading" class="loading">正在加载宠物和订单…</div>
      <div v-else-if="optionsError" class="inline-alert" role="alert">
        <span>{{ optionsError }}</span>
        <button class="btn btn-sm btn-secondary" type="button" @click="loadOptions">重试</button>
      </div>
      <div v-else class="report-form">
        <div class="form-group">
          <label for="ai-pet">宠物</label>
          <select id="ai-pet" v-model="selectedPetId" :disabled="reportLoading" @change="onPetChange">
            <option value="">请选择宠物</option>
            <option v-for="pet in pets" :key="pet.id_wsh" :value="pet.id_wsh">{{ pet.name_wsh || pet.pet_name_wsh }}</option>
          </select>
        </div>
        <div class="form-group">
          <label for="ai-order">已完成订单</label>
          <select id="ai-order" v-model="selectedOrderId" :disabled="!selectedPetId || reportLoading">
            <option value="">{{ selectedPetId ? '请选择订单' : '先选择宠物' }}</option>
            <option v-for="order in completedOrders" :key="order.id_wsh" :value="order.id_wsh">
              #{{ order.id_wsh }} · {{ formatDate(order.created_at_wsh) }}
            </option>
          </select>
          <p v-if="selectedPetId && !completedOrders.length" class="field-hint">这只宠物还没有可用于生成报告的已完成订单。</p>
        </div>
        <div class="report-actions">
          <button class="btn btn-secondary" type="button" :disabled="!canGenerate" @click="generateReport('care_suggestion')">
            {{ reportLoading && reportType === 'care_suggestion' ? '生成中…' : '照护建议' }}
          </button>
          <button class="btn btn-primary" type="button" :disabled="!canGenerate" @click="generateReport('boarding_report')">
            {{ reportLoading && reportType === 'boarding_report' ? '生成中…' : '寄养报告' }}
          </button>
        </div>
      </div>

      <div v-if="reportError" class="inline-alert report-feedback" role="alert">{{ reportError }}</div>
      <article v-if="reportContent" class="report-result" aria-live="polite">
        <header>
          <span class="badge badge-primary">{{ reportType === 'care_suggestion' ? '照护建议' : '寄养报告' }}</span>
          <time>生成于 {{ generatedAt }}</time>
        </header>
        <p>{{ reportContent }}</p>
      </article>
    </section>

    <section class="card boundary-panel" aria-labelledby="boundary-title">
      <h2 id="boundary-title">能力边界</h2>
      <dl class="boundary-list">
        <div v-for="limit in limits" :key="limit.title">
          <dt>{{ limit.title }}</dt>
          <dd>{{ limit.description }}</dd>
        </div>
      </dl>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { getPets } from '@/api/pet'
import { getOrders } from '@/api/order'
import { getCareSuggestion, getBoardingReport } from '@/api/ai'
import { formatDate } from '@/utils/format'

const tools = [
  {
    key: 'chat', type: '照护问答', title: '照护助手', primary: true, to: '/ai/chat', action: '进入照护助手',
    description: '解答寄养准备、饮食、应激和日常照护问题，答复会说明依据，没有把握时会建议转人工。',
    examples: ['柯基第一次寄养要准备什么？', '猫到新环境不吃饭怎么办？'],
  },
  {
    key: 'agent', type: '预约执行', title: '智能预约', primary: false, to: '/ai/agent', action: '进入智能预约',
    description: '查询宠物、服务和空档，核对报价与优惠券后确认预约。支付由你本人完成。',
    examples: ['查一下我最近的订单', '我家猫寄养三晚多少钱？'],
  },
]
const limits = [
  { title: '不做诊断，不给用药建议', description: '出现持续呕吐、不吃东西或精神萎靡时，请直接联系宠物医院。' },
  { title: '付款由本人确认', description: '助手可以准备预约和打开支付页面，不能代替你输入支付密码。' },
  { title: '不确定时转人工', description: '无法确认答案时会明确说明，并提供人工客服入口。' },
]

const pets = ref([])
const orders = ref([])
const selectedPetId = ref('')
const selectedOrderId = ref('')
const optionsLoading = ref(true)
const optionsError = ref('')
const reportLoading = ref(false)
const reportType = ref('')
const reportContent = ref('')
const reportError = ref('')
const generatedAt = ref('')

const completedOrders = computed(() => {
  if (!selectedPetId.value) return []
  return orders.value.filter(order => order.status_wsh === 'completed' && String(order.pet_id_wsh) === String(selectedPetId.value))
})
const canGenerate = computed(() => Boolean(selectedPetId.value && selectedOrderId.value && !reportLoading.value))

function responseError(response, fallback) { return response?.message || fallback }
function thrownError(error, fallback) { return error?.response?.data?.message || error?.message || fallback }

async function loadOptions() {
  if (optionsLoading.value && (pets.value.length || orders.value.length)) return
  optionsLoading.value = true
  optionsError.value = ''
  const errors = []
  try {
    const [petsResult, ordersResult] = await Promise.allSettled([getPets(), getOrders()])
    if (petsResult.status === 'fulfilled' && petsResult.value?.code === 200) {
      pets.value = Array.isArray(petsResult.value.data) ? petsResult.value.data : []
    } else {
      errors.push(petsResult.status === 'fulfilled' ? responseError(petsResult.value, '宠物加载失败') : thrownError(petsResult.reason, '宠物加载失败'))
    }
    if (ordersResult.status === 'fulfilled' && ordersResult.value?.code === 200) {
      orders.value = Array.isArray(ordersResult.value.data) ? ordersResult.value.data : []
    } else {
      errors.push(ordersResult.status === 'fulfilled' ? responseError(ordersResult.value, '订单加载失败') : thrownError(ordersResult.reason, '订单加载失败'))
    }
    optionsError.value = errors.join('；')
  } finally {
    optionsLoading.value = false
  }
}

function onPetChange() {
  selectedOrderId.value = ''
}

async function generateReport(type) {
  if (!canGenerate.value) return
  reportLoading.value = true
  reportType.value = type
  reportContent.value = ''
  reportError.value = ''
  try {
    const request = type === 'care_suggestion' ? getCareSuggestion : getBoardingReport
    const response = await request({ pet_id_wsh: Number(selectedPetId.value), order_id_wsh: Number(selectedOrderId.value) })
    if (response.code !== 200) throw new Error(response.message || '报告生成失败')
    reportContent.value = response.data?.content_wsh || '报告已生成'
    generatedAt.value = new Date().toLocaleString('zh-CN')
  } catch (error) {
    reportError.value = thrownError(error, '报告生成失败，请稍后重试。')
  } finally {
    reportLoading.value = false
  }
}

onMounted(loadOptions)
</script>

<style scoped>
.ai-home { width: 100%; }
.tool-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: var(--space-4); }
.tool-card { display: flex; min-height: 100%; flex-direction: column; gap: var(--space-5); }
.tool-card--primary { border-color: color-mix(in srgb, var(--ref-brand) 36%, var(--ref-line)); background: color-mix(in srgb, var(--ref-brand) 4%, var(--ref-surface)); }
.tool-card__type { margin-bottom: var(--space-2); color: var(--ref-brand-deep); font-size: var(--text-xs); font-weight: 700; }
.tool-card h2 { font-size: var(--text-lg); line-height: var(--leading-tight); }
.tool-card__description { margin-top: var(--space-2); color: var(--ref-ink-soft); line-height: var(--leading-relaxed); }
.tool-card__examples { display: grid; gap: var(--space-2); margin: 0; padding: 0; list-style: none; }
.tool-card__examples li { padding: var(--space-3); color: var(--ref-ink-soft); background: var(--ref-cream); border-radius: var(--radius-control); font-size: var(--text-xs); }
.tool-card > .btn { align-self: flex-start; margin-top: auto; }
.panel-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: var(--space-4); margin-bottom: var(--space-5); }
.panel-heading h2, .boundary-panel h2 { font-size: var(--text-lg); line-height: var(--leading-tight); }
.panel-heading p { max-width: 64ch; margin-top: var(--space-2); color: var(--ref-muted); }
.report-form { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 var(--space-4); align-items: start; }
.report-actions { display: flex; flex-wrap: wrap; gap: var(--space-2); grid-column: 1 / -1; }
.field-hint { margin-top: var(--space-2); color: var(--ref-muted); font-size: var(--text-xs); }
.report-feedback { margin-top: var(--space-4); }
.report-result { display: grid; gap: var(--space-3); margin-top: var(--space-5); padding-top: var(--space-5); border-top: 1px solid var(--ref-line); }
.report-result header { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); }
.report-result time { color: var(--ref-muted); font-size: var(--text-xs); }
.report-result p { color: var(--ref-ink-soft); line-height: var(--leading-relaxed); white-space: pre-wrap; }
.boundary-panel { display: grid; gap: var(--space-4); }
.boundary-list { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: var(--space-4); }
.boundary-list div { padding-left: var(--space-4); border-left: 1px solid var(--ref-line); }
.boundary-list dt { font-weight: 700; }
.boundary-list dd { margin-top: var(--space-1); color: var(--ref-muted); font-size: var(--text-xs); line-height: var(--leading-relaxed); }
.inline-alert { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); padding: var(--space-3) var(--space-4); color: var(--ref-danger); background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface)); border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line)); border-radius: var(--radius-control); }

@media (max-width: 820px) {
  .tool-grid, .boundary-list { grid-template-columns: 1fr; }
  .report-form { grid-template-columns: 1fr; }
}
@media (max-width: 600px) {
  .panel-heading { flex-direction: column; }
}
</style>
