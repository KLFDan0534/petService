<template>
  <article
    class="mi"
    :style="tierVars(tier)"
    :aria-label="previewing ? `预览${name}身份卡` : active ? `${name}身份卡` : '尚未开通会员'"
  >
    <div class="mi-material" aria-hidden="true">
      <div class="mi-base" />
      <TierLight :tier="tier" />
    </div>

    <header class="mi-head">
      <div class="mi-head-copy">
        <p class="mi-kicker">
          {{ previewing ? `预览 · ${tier.en} ${tier.lv}` : active ? `${tier.en} ${tier.lv}` : '未开通' }}
        </p>
        <h3 class="mi-name">{{ name }}</h3>
        <p class="mi-tagline">{{ tagline }}</p>
        <ul v-if="perks.length" class="mi-perks" aria-label="套餐赠券">
          <li v-for="perk in perks" :key="perk">
            <span class="mi-perk-dot" aria-hidden="true" />
            {{ perk }}
          </li>
        </ul>
      </div>

      <div class="mi-head-side">
        <span v-if="soonDays !== null" class="mi-soon">
          {{ soonDays === 0 ? '今天到期' : `${soonDays} 天后到期` }}
        </span>
        <TierEmblem
          :key="`emblem-${sweep}-${tier.key}`"
          :tier="tier"
          :size="EMBLEM.hero"
          :heartbeat="sweep > 0"
          class="mi-emblem"
        />
      </div>
    </header>

    <div class="mi-foot">
      <dl class="mi-facts">
        <div v-for="fact in facts" :key="fact.key">
          <dt>{{ fact.label }}</dt>
          <dd>
            <RollingNumber v-if="fact.rolling" :value="fact.value" />
            <template v-else>{{ fact.value }}</template>
          </dd>
        </div>
      </dl>

      <div v-if="previewing" class="mi-actions">
        <button type="button" class="mi-quiet" @click="emit('clear-preview')">
          {{ active ? '回到当前等级' : '收起预览' }}
        </button>
        <button type="button" class="mi-cta" @click="emit('open-preview')">开通</button>
      </div>
      <div v-else-if="!active" class="mi-actions">
        <button type="button" class="mi-cta" @click="emit('browse')">查看套餐</button>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import {
  EMBLEM,
  fmtDate,
  getValidity,
  isActiveMembership,
  memberName,
  perDay,
  planExtras,
  tierOf,
  tierVars,
} from '@/domain/MembershipTier'
import RollingNumber from './RollingNumber.vue'
import TierEmblem from './TierEmblem.vue'
import TierLight from './TierLight.vue'

const props = defineProps({
  membership: { type: Object, default: null },
  plan: { type: Object, default: null },
  preview: { type: Object, default: null },
  sweep: { type: Number, default: 0 },
})

const emit = defineEmits(['browse', 'open-preview', 'clear-preview'])

const validity = computed(() => getValidity(props.membership))
const active = computed(() => isActiveMembership(props.membership) && !validity.value.expired)
const previewing = computed(() => Boolean(props.preview))
const level = computed(() => (previewing.value
  ? props.preview?.level_wsh
  : active.value ? props.membership?.level_wsh : null))
const tier = computed(() => tierOf(level.value))

const name = computed(() => {
  if (previewing.value) return props.preview?.name_wsh || '会员'
  if (active.value) return memberName(props.membership, props.plan) || '会员'
  return '尚未开通会员'
})

const tagline = computed(() => tier.value.tagline
  || '开通或续费成功即赠满减券，到期不自动续费。')

const shownPlan = computed(() => (previewing.value ? props.preview : active.value ? props.plan : null))
const perks = computed(() => (shownPlan.value ? planExtras(shownPlan.value) : []))

const soonDays = computed(() => {
  if (!active.value || previewing.value) return null
  const days = validity.value.remainingDays
  return days != null && days <= 7 ? days : null
})

const facts = computed(() => {
  if (previewing.value) {
    const daily = props.preview ? perDay(props.preview) : null
    return [
      { key: 'price', label: '价格', value: `¥${Number(props.preview?.price_wsh || 0).toLocaleString('zh-CN')}`, rolling: true },
      { key: 'days', label: '有效期', value: `${props.preview?.duration_days_wsh ?? '—'} 天`, rolling: true },
      { key: 'daily', label: '日均', value: daily != null ? `¥${daily.toFixed(2)}/天` : '—', rolling: true },
    ]
  }
  if (!active.value) return []
  return [
    { key: 'no', label: '会员号', value: `MS-${String(props.membership?.id_wsh ?? 0).padStart(6, '0')}`, rolling: false },
    { key: 'expires', label: '有效期至', value: fmtDate(validity.value.expiresAt), rolling: false },
  ]
})
</script>

<style scoped>
.mi {
  position: relative;
  isolation: isolate;
  display: flex;
  min-height: 232px;
  flex-direction: column;
  justify-content: space-between;
  gap: var(--space-6);
  overflow: hidden;
  padding: var(--space-5);
  border: 1px solid var(--t-card-line);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-sm);
}

.mi-material {
  position: absolute;
  inset: 0;
  z-index: -1;
  border-radius: inherit;
  overflow: hidden;
}
.mi-base {
  position: absolute;
  inset: 0;
  background: var(--t-card);
}

.mi-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}
.mi-head-copy { min-width: 0; }
.mi-kicker {
  margin: 0;
  color: var(--t-card-sub);
  font-family: var(--ref-font-mono);
  font-size: var(--text-xs);
  font-weight: 500;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}
.mi-name {
  margin: var(--space-2) 0 0;
  color: var(--t-card-ink);
  font-family: var(--ref-font-display);
  font-size: var(--text-xl);
  font-weight: 600;
  line-height: var(--leading-tight);
  overflow-wrap: anywhere;
}
.mi-tagline {
  max-width: 30ch;
  margin: var(--space-2) 0 0;
  color: var(--t-card-sub);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}
.mi-perks {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-1) var(--space-4);
  margin: var(--space-3) 0 0;
  padding: 0;
  list-style: none;
}
.mi-perks li {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--t-card-ink);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}
.mi-perk-dot {
  width: 4px;
  height: 4px;
  flex: 0 0 auto;
  border-radius: var(--radius-full);
  background: var(--t-card-sub);
}

.mi-head-side {
  display: flex;
  flex: 0 0 auto;
  flex-direction: column;
  align-items: flex-end;
  gap: var(--space-2);
}
.mi-soon {
  padding: 0 var(--space-2);
  border-radius: var(--radius-inline);
  color: var(--t-card-sub);
  background: var(--t-card-glass);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.mi-foot {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4);
}
.mi-facts {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-3) var(--space-6);
  margin: 0;
}
.mi-facts dt {
  color: var(--t-card-sub);
  font-size: var(--text-xs);
}
.mi-facts dd {
  margin: var(--space-1) 0 0;
  color: var(--t-card-ink);
  font-family: var(--ref-font-mono);
  font-size: var(--text-base);
  font-weight: 500;
  font-variant-numeric: tabular-nums;
}

.mi-actions {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  gap: var(--space-1);
}
.mi-quiet {
  height: var(--control-height-sm);
  padding: 0 var(--space-3);
  border: 0;
  border-radius: var(--radius-control);
  color: var(--t-card-sub);
  background: transparent;
  font-size: var(--text-sm);
  font-weight: 500;
  white-space: nowrap;
  text-decoration: underline;
  text-decoration-color: transparent;
  text-underline-offset: 4px;
}
.mi-quiet:hover { color: var(--t-card-ink); text-decoration-color: currentColor; }
.mi-cta {
  display: inline-flex;
  height: var(--control-height-sm);
  align-items: center;
  justify-content: center;
  padding: 0 var(--space-4);
  border: 0;
  border-radius: var(--radius-control);
  color: var(--t-cta-ink);
  background: var(--t-cta);
  font-size: var(--text-sm);
  font-weight: 600;
  white-space: nowrap;
}
.mi-cta:hover { background: var(--t-cta-hover); }
</style>
