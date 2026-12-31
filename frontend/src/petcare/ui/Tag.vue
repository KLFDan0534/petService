<template>
  <span :class="`wobble-sm inline-flex h-7 items-center whitespace-nowrap px-2.5 text-note font-bold ${TONE[tone] || TONE.ended}`">
    <slot />
  </span>
</template>

<script setup>
const TONE = {
  wait: 'bg-sun text-on-tint',
  active: 'bg-sky text-on-tint',
  done: 'bg-leaf text-on-tint',
  problem: 'bg-blush text-on-tint',
  ended: 'bg-sunken text-ink-2',
}

defineProps({
  tone: { type: String, default: 'ended' },
})
</script>
