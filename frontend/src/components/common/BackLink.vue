<template>
  <button v-if="to" type="button" class="back-link" aria-label="返回上一页" title="返回" @click="go">
    <AppIcon aria-hidden="true"><ArrowLeft /></AppIcon>
    <span>返回</span>
  </button>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import AppIcon from '@/components/common/AppIcon.vue'

const props = defineProps({
  /** 站内没有历史时的兜底去处；不传表示一级页，不显示 */
  to: { type: String, default: '' },
})

const router = useRouter()

function go() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push(props.to)
  }
}
</script>

<style scoped>
/* 界面9 BackLink：全站唯一返回样式，wobble-sm 44 高，悬停 sunken */
.back-link {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  height: var(--control-height);
  margin-left: calc(var(--space-3) * -1);
  padding: 0 var(--space-2);
  color: var(--ref-ink);
  background: transparent;
  border: 2px solid transparent;
  border-radius: var(--radius-wobble-sm);
  font-size: var(--text-body);
  font-weight: 700;
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast);
}

.back-link:hover {
  background: var(--ref-sand);
}
</style>
