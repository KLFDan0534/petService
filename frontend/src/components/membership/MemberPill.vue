<template>
  <router-link
    class="mpill"
    :class="`is-${tier.key}`"
    :style="pillStyle"
    to="/membership"
    :aria-label="`${name}，查看会员中心`"
    :title="`${name} · 查看会员中心`"
  >
    <TierEmblem :tier="tier" :size="14" class="mpill-emblem" />
    <span class="mpill-name">{{ name }}</span>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
import { tierOf, tierVars } from '@/domain/MembershipTier'
import TierEmblem from './TierEmblem.vue'

/**
 * 会员身份胶囊：跟在「已实名」旁边，一眼看出是哪一档。
 * 底色取本档材质（相伴银 / 守护金 / 挚爱藏蓝），只保留静态身份标记。
 * 只在有生效会员时渲染 —— 没有会员就不显示，不占位、不写「未开通」。
 */
const props = defineProps({
  name: { type: String, required: true },
  level: { type: [Number, String], default: 1 },
})

const tier = computed(() => tierOf(props.level))
const pillStyle = computed(() => tierVars(tier.value))
</script>

<style scoped>
.mpill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 9px 3px 7px;
  border: 1px solid var(--t-card-line);
  border-radius: var(--radius-xs);
  background: var(--t-card);
  color: var(--t-card-ink);
  font-size: 11px;
  font-weight: 600;
  line-height: 1.4;
  text-decoration: none;
  white-space: nowrap;
}
.mpill:hover {
  border-color: var(--t-card-ink);
}
.mpill:focus-visible {
  outline: 2px solid var(--t-card-ink);
  outline-offset: 2px;
}

.mpill-name {
  max-width: 9em;
  overflow: hidden;
  text-overflow: ellipsis;
}
.mpill-emblem {
  flex: 0 0 auto;
}
</style>
