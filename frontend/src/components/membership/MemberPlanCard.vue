<template>
  <div
    class="mp"
    :class="{ 'is-selected': selected, 'is-current': isCurrent, 'is-featured': featured }"
    :style="cardStyle"
    role="radio"
    :aria-checked="selected"
    tabindex="0"
    @click="emit('select')"
    @keydown.enter.self.prevent="emit('select')"
    @keydown.space.self.prevent="emit('select')"
  >
    <header class="mp-head">
      <div class="mp-head-copy">
        <p class="mp-kicker">
          <span v-if="featured" class="mp-badge">主推</span>
          {{ tier.en }} · {{ tier.lv }}
        </p>
        <h3 class="mp-name">{{ plan.name_wsh }}</h3>
        <p v-if="tier.tagline" class="mp-tagline">{{ tier.tagline }}</p>
      </div>

      <div class="mp-head-side">
        <span v-if="selected" class="mp-selected" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
            <path d="M20 6 9 17l-5-5" />
          </svg>
          已选
        </span>
        <TierEmblem :tier="tier" :size="EMBLEM.card" ring class="mp-emblem" />
      </div>
    </header>

    <div class="mp-price-row">
      <RollingNumber :value="priceText" class="mp-price" />
      <span class="mp-days">/ {{ plan.duration_days_wsh ?? '—' }} 天</span>
    </div>
    <p class="mp-perday">{{ dayText }}</p>

    <ul class="mp-perks">
      <li v-for="perk in perks" :key="perk">
        <svg class="mp-check" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M20 6 9 17l-5-5" />
        </svg>
        {{ perk }}
      </li>
      <li v-if="!perks.length" class="mp-perk-empty">
        <svg class="mp-check" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M20 6 9 17l-5-5" />
        </svg>
        暂无赠券
      </li>
    </ul>

    <div class="mp-foot">
      <button type="button" class="mp-cta" :disabled="busy" @click.stop="emit('open')">{{ ctaText }}</button>
      <p class="mp-note">{{ noteText }}</p>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { EMBLEM, perDay, planExtras, tierOf, tierVars } from '@/domain/MembershipTier'
import RollingNumber from './RollingNumber.vue'
import TierEmblem from './TierEmblem.vue'

const props = defineProps({
  plan: { type: Object, required: true },
  featured: { type: Boolean, default: false },
  current: { type: Object, default: null },
  selected: { type: Boolean, default: false },
  hasPending: { type: Boolean, default: false },
  busy: { type: Boolean, default: false },
})

const emit = defineEmits(['select', 'open'])

const tier = computed(() => tierOf(props.plan?.level_wsh))
const isCurrent = computed(() => Boolean(props.current) && props.current.id_wsh === props.plan?.id_wsh)
const perks = computed(() => planExtras(props.plan))
const cardStyle = computed(() => tierVars(tier.value))

const priceText = computed(() => {
  const price = Number(props.plan?.price_wsh)
  return Number.isFinite(price) ? `¥${price.toLocaleString('zh-CN')}` : '—'
})
const dayText = computed(() => {
  const day = perDay(props.plan)
  return day == null ? '' : `约 ¥${day.toFixed(2)} / 天`
})

const ctaText = computed(() => {
  if (isCurrent.value) return '续费本套餐'
  if (props.hasPending) return '继续支付'
  return '立即开通'
})
const noteText = computed(() => {
  if (isCurrent.value) return '当前生效中的套餐'
  if (props.hasPending) return '有一笔待支付订单'
  return ''
})
</script>

<style scoped>
.mp {
  display: flex;
  height: 100%;
  flex-direction: column;
  padding: var(--space-5);
  color: var(--t-ink);
  background: var(--t-surface) var(--t-brushed) 44% 50% / 122% 100%;
  border: 1px solid var(--t-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-sm);
  cursor: pointer;
}

.mp:hover { border-color: var(--t-border-hover); }
.mp.is-selected { border-color: var(--t-border-hover); box-shadow: inset 0 0 0 1px var(--t-border-hover), var(--shadow-sm); }
.mp:focus-visible { outline: 2px solid var(--t-border-hover); outline-offset: 3px; }

.mp-head,
.mp-head-side {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
}
.mp-head-copy { min-width: 0; }
.mp-head-side { flex: 0 0 auto; flex-direction: column; align-items: flex-end; gap: var(--space-2); }

.mp-kicker {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  color: var(--t-sub);
  font-family: var(--ref-font-mono);
  font-size: var(--text-xs);
  letter-spacing: 0.12em;
  text-transform: uppercase;
}
.mp-badge {
  padding: 0 var(--space-2);
  border: 1px solid var(--t-border-hover);
  border-radius: var(--radius-xs);
  color: var(--t-ink);
  font-family: var(--ref-font-sans);
  font-size: var(--text-xs);
  font-weight: 600;
  letter-spacing: normal;
  text-transform: none;
}
.mp-selected {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  color: var(--t-ink);
  font-size: var(--text-xs);
  font-weight: 600;
}
.mp-name {
  margin: var(--space-2) 0 0;
  color: var(--t-ink);
  font-family: var(--ref-font-display);
  font-size: var(--text-lg);
  font-weight: 600;
  line-height: var(--leading-tight);
  overflow-wrap: anywhere;
}
.mp-tagline {
  margin: var(--space-1) 0 0;
  color: var(--t-sub);
  font-size: var(--text-sm);
  line-height: var(--leading-normal);
}
.mp-emblem { flex: 0 0 auto; }

.mp-price-row {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: var(--space-2);
  margin-top: var(--space-5);
}
.mp-price {
  color: var(--t-ink);
  font-family: var(--ref-font-display);
  font-size: var(--text-2xl);
  line-height: 1;
}
.mp-days { color: var(--t-sub); font-size: var(--text-sm); }
.mp-perday {
  margin: var(--space-2) 0 0;
  color: var(--t-sub);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
}

.mp-perks {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--space-2);
  margin: var(--space-5) 0 0;
  padding: var(--space-4) 0 0;
  border-top: 1px solid color-mix(in srgb, var(--t-ink) 18%, transparent);
  list-style: none;
}
.mp-perks li {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  font-size: var(--text-sm);
  line-height: var(--leading-normal);
}
.mp-check { flex: 0 0 auto; margin-top: 3px; color: var(--t-accent); }
.mp-perk-empty { color: var(--t-sub); }

.mp-foot {
  margin-top: auto;
  padding-top: var(--space-5);
}
.mp-cta {
  display: inline-flex;
  width: 100%;
  height: var(--control-height);
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: var(--radius-control);
  color: var(--t-cta-ink);
  background: var(--t-cta);
  font-size: var(--text-sm);
  font-weight: 600;
  white-space: nowrap;
}
.mp-cta:hover:not(:disabled) { background: var(--t-cta-hover); }
.mp-cta:disabled { opacity: 0.6; cursor: not-allowed; }
.mp-note {
  min-height: 18px;
  margin: var(--space-2) 0 0;
  color: var(--t-sub);
  font-size: var(--text-xs);
  line-height: var(--leading-normal);
  text-align: center;
}
</style>
