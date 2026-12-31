<template>
  <svg
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="2"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
    class="size-6 shrink-0"
  >
    <template v-if="kind === 'boarding'">
      <path d="M3 11.500 12 4l9 7.500" />
      <path d="M5.500 10v10h13V10" />
      <path d="M9.500 20v-4a2.500 2.500 0 0 1 5 0v4" />
    </template>
    <template v-else-if="kind === 'grooming'">
      <path d="M3 13h18l-2 7H5z" />
      <circle cx="8" cy="8.500" r="2.500" />
      <circle cx="14" cy="6" r="2" />
      <circle cx="17.500" cy="9.500" r="1" />
    </template>
    <template v-else-if="kind === 'walk'">
      <circle cx="7" cy="6.500" r="3.500" />
      <path d="M9.500 9c3 3-3 6 1 8.500s4-3 6.500-2" />
      <circle cx="19" cy="16" r="2" />
    </template>
    <template v-else-if="kind === 'training'">
      <circle cx="12" cy="12" r="8.500" />
      <path d="M6 6c4 3 4 9 0 12M18 6c-4 3-4 9 0 12" />
    </template>
    <template v-else>
      <g transform="rotate(-38 12 12)">
        <rect x="2.500" y="7.500" width="19" height="9" rx="4.500" />
        <path d="M8.500 7.500v9M15.500 7.500v9M12 10.500v.01M12 13.500v.01" />
      </g>
    </template>
  </svg>
</template>

<script setup>
defineProps({
  kind: { type: String, default: 'boarding' },
})
</script>
