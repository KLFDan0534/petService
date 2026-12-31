<template>
  <div class="media-frame" :class="{ 'is-fallback': !displaySrc }">
    <img
      v-if="displaySrc"
      class="media-image"
      :src="displaySrc"
      :alt="alt"
      :loading="loading"
      decoding="async"
      @error="failed++"
    >
    <div
      v-else
      class="media-placeholder"
      :role="alt ? 'img' : undefined"
      :aria-label="alt || undefined"
    >
      <AppIcon aria-hidden="true"><Picture /></AppIcon>
      <span v-if="placeholder">{{ placeholder }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { normalizeMediaUrl } from '@/utils/media'
import { Picture } from '@element-plus/icons-vue'

const props = defineProps({
  src: { type: String, default: '' },
  alt: { type: String, default: '' },
  placeholder: { type: String, default: '' },
  loading: { type: String, default: 'lazy' },
  /** 主图加载失败时改用的备用图（如本地素材图）；备用图也失败才落到占位块。 */
  fallbackSrc: { type: String, default: '' },
})

const sources = computed(() => [...new Set([props.src, props.fallbackSrc].map(normalizeMediaUrl).filter(Boolean))])
const failed = ref(0)
const displaySrc = computed(() => sources.value[failed.value])
watch(sources, () => { failed.value = 0 })
</script>

<style scoped>
.media-frame {
  position: relative;
  width: 100%;
  height: 100%;
  min-width: 0;
  overflow: hidden;
  background: var(--color-muted);
}

.media-image {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.media-placeholder {
  display: flex;
  width: 100%;
  height: 100%;
  min-height: inherit;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 8px;
  padding: 24px;
  color: var(--color-muted-foreground);
  background: color-mix(in srgb, var(--color-primary) 10%, var(--color-card));
  text-align: center;
}

.media-placeholder .el-icon {
  font-size: 36px;
  color: var(--color-primary);
}

.media-placeholder span {
  font-size: 13px;
  font-weight: 700;
}
</style>
