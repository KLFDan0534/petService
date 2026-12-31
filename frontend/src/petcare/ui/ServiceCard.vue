<template>
  <li class="grid grid-cols-[112px_minmax(0,1fr)] gap-x-4 sm:flex sm:h-full sm:flex-col">
    <div class="relative self-start sm:w-full">
      <AppLink
        :href="detail"
        :label="name"
        tabindex="-1"
        aria-hidden="true"
        class="wobble block aspect-square overflow-hidden border-2 border-outline sm:aspect-[3/2]"
      >
        <Photo :src="coverForService(service)" :fallback="photoForServiceType(service.type_wsh)" />
      </AppLink>
      <div v-if="canFavorite && hasId" class="absolute -bottom-3 right-1 sm:right-4">
        <FavoriteButton :id="service.id_wsh" :name="name" type="service" />
      </div>
    </div>

    <div class="flex min-w-0 flex-1 flex-col sm:pt-4">
      <h3 class="text-item font-bold sm:truncate">
        <AppLink :href="detail" :label="name" class="hover:underline hover:decoration-2 hover:underline-offset-4">
          {{ name }}
        </AppLink>
      </h3>
      <div class="flex flex-wrap items-center gap-x-3 text-note text-ink-2">
        <span>
          {{ categoryLabel(service, categories) }}
          <template v-if="service.merchant_name_wsh"> · {{ service.merchant_name_wsh }}</template>
        </span>
        <span
          v-if="distanceText"
          class="inline-flex items-center gap-1 whitespace-nowrap text-body font-bold tabular-nums text-ink"
        >
          <MapPinIcon :size="16" :stroke-width="2.500" aria-hidden="true" />
          <span class="sr-only">距离</span>
          {{ distanceText }}
        </span>
      </div>
      <p class="mb-3 mt-1.5 line-clamp-2 text-ink-2">
        {{ service.description_wsh || '点进来看看，适不适合你家那位。' }}
      </p>
      <div class="mt-auto flex flex-wrap items-center justify-between gap-2">
        <p class="tabular-nums">
          <span class="block whitespace-nowrap text-price font-extrabold">
            <span class="mr-0.5 text-body">¥</span>
            {{ formatPrice(service.price_wsh) }}
          </span>
          <span class="block text-note text-ink-2">{{ unitLabel(service.unit_wsh) }}</span>
        </p>
        <AppLink
          :href="hasId ? `${detail}?book=1` : undefined"
          :label="`预约${name}`"
          :aria-label="`立即预约：${name}`"
          :class="buttonClass('primary')"
        >
          立即预约
        </AppLink>
      </div>
    </div>
  </li>
</template>

<script setup>
import { computed } from 'vue'
import { MapPinIcon } from 'lucide-vue-next'
import { categoryLabel, formatDistance, formatPrice, unitLabel } from '../lib/format'
import { coverForService, photoForServiceType } from '../lib/media'
import AppLink from './AppLink.vue'
import FavoriteButton from './FavoriteButton.vue'
import Photo from './Photo.vue'
import { buttonClass } from './buttonClass'

const props = defineProps({
  service: { type: Object, required: true },
  categories: { type: Array, default: () => [] },
  distance: { type: Number, default: undefined },
  canFavorite: { type: Boolean, default: false },
})

const name = computed(() => props.service.name_wsh)
const hasId = computed(() => props.service.id_wsh != null && props.service.id_wsh !== '')
const detail = computed(() => (hasId.value ? `/services/${props.service.id_wsh}` : undefined))
const distanceText = computed(() => formatDistance(props.distance))
</script>
