<template>
  <StatePanel v-if="load.error" art="error" :title="errorTitle">
    {{ load.error }}
    <template #action>
      <Button :busy-label="load.loading && '正在加载…'" @click="load.retry()">重新加载</Button>
    </template>
  </StatePanel>
  <div v-else-if="load.data === undefined" role="status" class="grid min-h-[40vh] place-items-center">
    <PawTrail :label="loadingLabel" />
  </div>
  <slot v-else :data="load.data" />
</template>

<script setup>
import Button from './Button.vue'
import PawTrail from './PawTrail.vue'
import StatePanel from './StatePanel.vue'

defineProps({
  load: { type: Object, required: true },
  loadingLabel: { type: String, default: '正在加载' },
  errorTitle: { type: String, default: '加载失败' },
})
</script>
