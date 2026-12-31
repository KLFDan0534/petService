<template>
  <router-link v-if="href && !external" :to="href"><slot /></router-link>
  <a v-else-if="href" :href="href" target="_blank" rel="noopener noreferrer"><slot /></a>
  <span v-else><slot /></span>
</template>

<script setup>
defineProps({
  href: { type: [String, Object], default: undefined },
  external: { type: Boolean, default: false },
})
</script>
