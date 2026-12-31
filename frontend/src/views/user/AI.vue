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
import PageHeader from '@/components/common/PageHeader.vue'

const tools = [
  {
    key: 'chat', type: '照护问答', title: '照护助手', primary: true, to: '/ai/chat', action: '进入照护助手',
    description: '解答寄养准备、饮食、应激和日常照护问题，答复会说明依据，没有把握时会提示联系管理员。',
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
  { title: '不确定时给提示', description: '无法确认答案时会明确说明，并提示联系管理员。' },
]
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
