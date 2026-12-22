<template>
  <section :class="['records-grid', { 'records-grid--locked': orderLocked }]">
    <aside v-if="!orderLocked" class="card section-card">
      <h3>选择订单</h3>
      <select :value="orderId" class="form-control" @change="$emit('update:orderId', $event.target.value)">
        <option value="">请选择订单</option>
        <option v-for="order in myOrders" :key="order.id_wsh" :value="String(order.id_wsh)">
          {{ order.service_name_wsh || '订单#' + order.id_wsh }} · {{ getStatusLabel(OrderStatus, order.status_wsh) }}
        </option>
      </select>
      <p v-if="dailyStatus">每日上传进度 · {{ progress }}</p>
    </aside>

    <main v-if="orderId">
      <header class="daily-tools">
        <span v-if="orderLocked && dailyStatus">{{ progress }}</span>
        <button type="button" class="btn btn-sm btn-outline" @click="$emit('refresh')">刷新</button>
        <button type="button" class="btn btn-sm btn-primary" :aria-expanded="editing" @click="editing = !editing">
          <EditPen v-if="!editing" width="16" aria-hidden="true" />{{ editing ? '收起编辑' : '写动态' }}
        </button>
      </header>
      <details v-if="dailyStatus?.missing_days_wsh?.length" class="missing-days">
        <summary>还有 {{ dailyStatus.missing_days_wsh.length }} 天未上传</summary>
        {{ dailyStatus.missing_days_wsh.join('、') }}
      </details>

      <form v-if="editing" class="daily-editor" :inert="recordUploading" @submit.prevent="submitRecord">
        <div class="record-tabs" role="group" aria-label="动态类型">
          <button v-for="(label, type) in recordTypes" :key="type" type="button"
            :aria-pressed="recordType === type" @click="recordType = type">{{ label }}</button>
        </div>
        <textarea v-model="content" class="form-control" rows="4" aria-label="动态内容" :placeholder="placeholders[recordType]"></textarea>
        <input ref="fileInput" hidden type="file" accept="image/*" multiple @change="addPhotos">
        <div v-if="photos.length" class="draft-photos">
          <div v-for="(photo, index) in photos" :key="photo.url">
            <img :src="photo.url" alt="动态照片预览">
            <button type="button" class="remove-photo" :aria-label="`移除第 ${index + 1} 张照片`" @click="removePhoto(index)">×</button>
          </div>
        </div>
        <div class="daily-tools">
          <button type="button" class="btn btn-outline btn-sm" @click="fileInput.click()">
            <Camera width="17" aria-hidden="true" />{{ photos.length ? '继续添加' : '选择照片' }}
          </button>
          <span>{{ photos.length ? `已选 ${photos.length} 张` : '至少 1 张' }}</span>
          <button class="btn btn-primary" :disabled="!canSubmit">{{ recordUploading ? '上传中…' : '提交动态' }}</button>
        </div>
      </form>

      <p v-if="!careRecords.length && !editing" class="daily-empty">还没有照护动态，点击「写动态」记录今天的照护情况。</p>
      <article v-for="record in careRecords" :key="record.id_wsh" class="timeline-item">
        <header>
          <strong>{{ recordTypes[record.type_wsh] || record.type_wsh }}</strong>
          <time>{{ formatDateTime(record.record_time_wsh || record.created_at_wsh, { format: 'compact' }) }}</time>
        </header>
        <p>{{ record.content_wsh }}</p>
        <div v-if="record.images_wsh" class="care-gallery">
          <button v-for="(url, index) in parseImageUrls(record.images_wsh)" :key="index" type="button"
            :aria-label="`查看第 ${index + 1} 张照片`" @click="preview = url">
            <img :src="url" loading="lazy" alt="照护照片">
          </button>
        </div>
      </article>
      <AppDialog v-if="preview" visible size="xl" title="照护照片" @close="preview = ''">
        <img class="photo-full" :src="preview" alt="照护照片原图">
      </AppDialog>
    </main>
  </section>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { Camera, EditPen } from '@element-plus/icons-vue'
import AppDialog from '@/components/common/AppDialog.vue'
import { getStatusLabel, OrderStatus } from '@/constants/statusMaps'
import { formatDateTime } from '@/utils/format'

const props = defineProps({
  orderId: { type: String, default: '' },
  myOrders: { type: Array, default: () => [] },
  dailyStatus: { type: Object, default: null },
  careRecords: { type: Array, default: () => [] },
  recordUploading: Boolean,
  submitKey: { type: Number, default: 0 },
  orderLocked: Boolean,
})
const emit = defineEmits(['update:orderId', 'upload-timeline', 'refresh'])
const editing = ref(false)
const recordType = ref('feed')
const content = ref('')
const fileInput = ref(null)
const photos = ref([])
const preview = ref('')
const progress = computed(() => {
  const total = props.dailyStatus?.required_days_wsh?.length
  return total ? `已上传 ${props.dailyStatus.uploaded_days_wsh?.length || 0} / ${total} 天` : '暂无上传计划'
})
const canSubmit = computed(() => !props.recordUploading && props.orderId && content.value.trim() && photos.value.length > 0)
const recordTypes = { feed: '喂食', activity: '活动', medication: '用药', health: '健康', note: '日志' }
const placeholders = {
  feed: '例如：上午 8 点喂食 100g，食欲正常',
  activity: '例如：下午散步 40 分钟，精神状态良好',
  medication: '例如：已按主人要求服药',
  health: '例如：体温正常，无异常情况',
  note: '记录今天的照护情况',
}

function addPhotos(event) {
  for (const file of event.target.files) photos.value.push({ file, url: URL.createObjectURL(file) })
  event.target.value = ''
}

function removePhoto(index) {
  URL.revokeObjectURL(photos.value[index].url)
  photos.value.splice(index, 1)
}

function resetDraft() {
  for (const photo of photos.value) URL.revokeObjectURL(photo.url)
  photos.value = []
  content.value = ''
  preview.value = ''
  editing.value = false
}

// 上传成功或切换订单才清稿，收起编辑时保留选好的照片。
watch([() => props.submitKey, () => props.orderId], resetDraft)
onBeforeUnmount(resetDraft)

function submitRecord() {
  if (!canSubmit.value) return
  emit('upload-timeline', {
    orderId: props.orderId, type: recordType.value, content: content.value.trim(),
    files: photos.value.map(photo => photo.file),
  })
}

function parseImageUrls(value) {
  return String(value || '').split(',').map(url => url.trim()).filter(Boolean)
}
</script>

<style scoped>
.records-grid { display: grid; grid-template-columns: minmax(240px, 320px) minmax(0, 1fr); gap: 16px; align-items: start; }
.records-grid > * { min-width: 0; }
.records-grid--locked { grid-template-columns: minmax(0, 1fr); }
.section-card { padding: 22px; display: grid; gap: 14px; }
.daily-tools, .timeline-item header { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; }
.daily-tools span { margin-right: auto; font-size: 14px; color: var(--ref-ink-soft); }
.missing-days { margin-top: 6px; font-size: 13px; line-height: 1.8; color: var(--ref-muted); }
.missing-days summary { cursor: pointer; width: fit-content; }
.daily-empty { margin: 42px auto; text-align: center; color: var(--ref-muted); font-size: 14px; }
.daily-editor { display: grid; gap: 18px; padding: 24px 0 8px; }
.record-tabs { display: flex; flex-wrap: wrap; gap: 24px; }
.record-tabs button { padding: 6px 2px; background: none; border: 0; border-bottom: 2px solid transparent; color: var(--ref-muted); cursor: pointer; }
.record-tabs [aria-pressed=true] { color: var(--ref-brand-deep); border-color: currentColor; font-weight: 600; }
.draft-photos { display: grid; grid-template-columns: repeat(auto-fill, minmax(136px, 1fr)); gap: 14px; }
.draft-photos > div { position: relative; }
.remove-photo { position: absolute; top: 7px; right: 7px; width: 26px; height: 26px; border: 0; background: #211910bd; color: white; border-radius: 50%; font-size: 19px; cursor: pointer; }
.timeline-item { margin-top: 26px; padding-top: 26px; border-top: 1px solid var(--ref-line); }
.timeline-item strong { font-size: 17px; font-weight: 600; }
.timeline-item time { font-size: 13px; color: var(--ref-muted); }
.timeline-item p { margin: 12px 0 18px; color: var(--ref-ink-soft); font-size: 15px; line-height: 1.8; white-space: pre-wrap; overflow-wrap: anywhere; }
.care-gallery { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.care-gallery button { padding: 0; border: 0; background: var(--ref-sand); border-radius: 14px; overflow: hidden; cursor: zoom-in; aspect-ratio: 4/3; }
.care-gallery img, .draft-photos img { display: block; width: 100%; height: 100%; object-fit: cover; }
.draft-photos img { height: auto; aspect-ratio: 4/3; border-radius: 12px; }
.care-gallery button:only-child { grid-column: 1 / -1; aspect-ratio: 2/1; }
/* 三张照片时，左边的主图占两行，右边两张等高。 */
.care-gallery:has(> :nth-child(3):last-child) { grid-template-columns: 2fr 1fr; }
.care-gallery > :first-child:nth-last-child(3) { grid-row: span 2; aspect-ratio: auto; min-height: 0; position: relative; }
.care-gallery > :first-child:nth-last-child(3) img { position: absolute; inset: 0; }
.photo-full { display: block; width: 100%; max-height: min(70vh, 590px); object-fit: contain; }
@media (max-width: 760px) {
  .records-grid { grid-template-columns: minmax(0, 1fr); }
}
</style>
