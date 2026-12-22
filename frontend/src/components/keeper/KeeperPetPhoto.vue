<template>
  <span class="pet-photo" aria-hidden="true">
    <img v-if="src && !failed" :src="src" alt="" loading="lazy" @error="failed = true">
    <template v-else>{{ order.pet_name_wsh?.[0] || '宠' }}</template>
  </span>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { normalizeMediaUrl } from '@/utils/media'
const props = defineProps({ order: { type: Object, required: true } })
const src = computed(() => normalizeMediaUrl(props.order.pet_avatar_wsh))
const failed = ref(false)
watch(src, () => { failed.value = false })
</script>

<style scoped>
.pet-photo { display: grid; place-items: center; width: 40px; height: 40px; overflow: hidden; border-radius: var(--radius-sm); background: var(--ref-sand); color: var(--ref-brand-deep); }
.pet-photo img { width: 100%; height: 100%; object-fit: cover; }
</style>
