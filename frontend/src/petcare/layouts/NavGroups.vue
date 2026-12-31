<template>
  <div class="space-y-5">
    <section v-for="group in groups" :key="group.title" :aria-label="group.title">
      <p class="px-3 pb-1 text-note font-bold text-ink-2">{{ group.title }}</p>
      <ul>
        <li v-for="item in group.items" :key="item.href">
          <NavLink :item="item" :active="item.href === current" />
        </li>
      </ul>
    </section>
  </div>
</template>

<script setup>
import NavLink from './NavLink.vue'

defineProps({
  groups: { type: Array, default: () => [] },
  current: { type: String, default: undefined },
})
</script>
