<template>
  <p v-if="showEmpty && !items.length" class="daily-empty"><slot>还没有照护动态</slot></p>
  <article v-for="record in items" :key="record.id_wsh" class="timeline-item">
    <header>
      <strong>{{ recordTypes[record.type_wsh] || extraTypes[record.type_wsh] || '照护记录' }}</strong>
      <time>{{ formatDateTime(record.record_time_wsh || record.created_at_wsh, { format: 'compact' }) }}</time>
    </header>
    <p v-if="record.content_wsh?.trim()">{{ record.content_wsh }}</p>
    <div v-if="record.photos.length" class="care-gallery">
      <button v-for="(url, index) in record.photos" :key="index" type="button"
        :aria-label="`查看第 ${index + 1} 张照片`" @click="preview = url">
        <img :src="url" loading="lazy" alt="照护照片">
      </button>
    </div>
  </article>
  <AppDialog v-if="preview" visible size="xl" title="照护照片" @close="preview = ''">
    <img class="photo-full" :src="preview" alt="照护照片原图">
  </AppDialog>
</template>

<script>
export const anomalyTypes = { health_issue: '健康异常', diet: '饮食异常', behavior: '行为异常', emergency: '紧急情况' }
export const recordTypes = { feed: '喂食', activity: '活动', medication: '用药', health: '健康', note: '日志' }
</script>

<script setup>
import { computed, ref } from 'vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { formatDateTime } from '@/utils/format'
import { normalizeMediaUrl } from '@/utils/media'

const props = defineProps({ records: { type: Array, required: true }, showEmpty: { type: Boolean, default: true } })
const extraTypes = { ...anomalyTypes, photo: '照片' }
const preview = ref('')
const items = computed(() => props.records.map(record => ({
  ...record, photos: String(record.images_wsh || '').split(',').map(normalizeMediaUrl).filter(Boolean),
})).filter(record => record.content_wsh?.trim() || record.photos.length))
</script>

<style scoped>
.daily-empty { margin: 42px auto; text-align: center; color: var(--ref-muted); font-size: 14px; }
.timeline-item header { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; }
.timeline-item:first-child { margin-top: 0; padding-top: 0; border: 0; }
.timeline-item { margin-top: 26px; padding-top: 26px; border-top: 1px solid var(--ref-line); }
.timeline-item strong { font-size: 17px; font-weight: 600; }
.timeline-item time { font-size: 13px; color: var(--ref-muted); }
.timeline-item p { margin: 12px 0 18px; color: var(--ref-ink-soft); font-size: 15px; line-height: 1.8; white-space: pre-wrap; overflow-wrap: anywhere; }
.care-gallery { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.care-gallery button { padding: 0; border: 0; background: var(--ref-sand); border-radius: 14px; overflow: hidden; cursor: zoom-in; aspect-ratio: 4/3; }
.care-gallery img { display: block; width: 100%; height: 100%; object-fit: cover; }

.care-gallery button:only-child { grid-column: 1 / -1; aspect-ratio: 2/1; }
/* 三张照片时，左边的主图占两行，右边两张等高。 */
.care-gallery:has(> :nth-child(3):last-child) { grid-template-columns: 2fr 1fr; }
.care-gallery > :first-child:nth-last-child(3) { grid-row: span 2; aspect-ratio: auto; min-height: 0; position: relative; }
.care-gallery > :first-child:nth-last-child(3) img { position: absolute; inset: 0; }
.photo-full { display: block; width: 100%; max-height: min(70vh, 590px); object-fit: contain; }
</style>
