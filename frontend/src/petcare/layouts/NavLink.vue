<template>
  <AppLink
    :href="item.href"
    :label="item.label"
    :aria-current="active ? 'page' : undefined"
    :class="`wobble-sm flex h-control items-center whitespace-nowrap border-2 px-3 transition-colors duration-150 ease-out ${
      active ? 'border-outline bg-sun font-bold text-on-tint' : 'border-transparent hover:bg-sunken'
    } ${className}`"
  >
    {{ item.label }}
  </AppLink>
</template>

<script setup>
import AppLink from '../ui/AppLink.vue'

defineProps({
  item: { type: Object, required: true },
  active: { type: Boolean, default: false },
  className: { type: String, default: '' },
})
</script>
