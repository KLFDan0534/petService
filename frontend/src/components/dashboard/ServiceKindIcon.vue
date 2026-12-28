<template>
  <!-- 服务类型图标：和插画同款粗线，五个大类的形状固定 -->
  <svg
    class="kind-icon"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="2"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <template v-if="kind === 'grooming'">
      <path d="M3 13h18l-2 7H5z" />
      <circle cx="8" cy="8.5" r="2.5" />
      <circle cx="14" cy="6" r="2" />
      <circle cx="17.5" cy="9.5" r="1" />
    </template>
    <template v-else-if="kind === 'walk'">
      <circle cx="7" cy="6.5" r="3.5" />
      <path d="M9.5 9c3 3-3 6 1 8.5s4-3 6.5-2" />
      <circle cx="19" cy="16" r="2" />
    </template>
    <template v-else-if="kind === 'training'">
      <circle cx="12" cy="12" r="8.5" />
      <path d="M6 6c4 3 4 9 0 12M18 6c-4 3-4 9 0 12" />
    </template>
    <template v-else-if="kind === 'medical'">
      <g transform="rotate(-38 12 12)">
        <rect x="2.5" y="7.5" width="19" height="9" rx="4.5" />
        <path d="M8.5 7.5v9M15.5 7.5v9M12 10.5v.01M12 13.5v.01" />
      </g>
    </template>
    <template v-else>
      <path d="M3 11.5 12 4l9 7.5" />
      <path d="M5.5 10v10h13V10" />
      <path d="M9.5 20v-4a2.5 2.5 0 0 1 5 0v4" />
    </template>
  </svg>
</template>

<script setup>
defineProps({
  kind: { type: String, default: 'boarding' },
})
</script>

<style scoped>
.kind-icon {
  width: 24px;
  height: 24px;
  flex-shrink: 0;
}
</style>
