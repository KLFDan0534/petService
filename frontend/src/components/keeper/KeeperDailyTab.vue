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
        <button v-if="canWrite" type="button" class="btn btn-sm btn-primary" :aria-expanded="editing" @click="editing = !editing">
          <EditPen v-if="!editing" width="16" aria-hidden="true" />{{ editing ? '收起编辑' : anomaly ? '上报异常' : '写动态' }}
        </button>
      </header>
      <details v-if="!anomaly && canWrite && dailyStatus?.missing_days_wsh?.length" class="missing-days">
        <summary>还有 {{ dailyStatus.missing_days_wsh.length }} 天未上传</summary>
        {{ dailyStatus.missing_days_wsh.join('、') }}
      </details>

      <form v-if="canWrite && editing" class="daily-editor" :inert="recordUploading" @submit.prevent="submitRecord">
        <div class="record-tabs" role="group" aria-label="动态类型">
          <button v-for="(label, type) in types" :key="type" type="button"
            :aria-pressed="recordType === type" @click="recordType = type">{{ label }}</button>
        </div>
        <textarea v-model="content" class="form-control" rows="4" aria-label="动态内容" :placeholder="anomaly ? '请描述发现的问题和已采取的措施' : placeholders[recordType]"></textarea>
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
          <button class="btn btn-primary" :disabled="!canSubmit">{{ recordUploading ? '上传中…' : anomaly ? '提交上报' : '提交动态' }}</button>
        </div>
      </form>

      <CareTimeline :records="records" :show-empty="!editing">{{ anomaly ? '暂无异常记录' : '还没有照护动态' }}</CareTimeline>
    </main>
  </section>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { Camera, EditPen } from '@element-plus/icons-vue'
import CareTimeline, { anomalyTypes, recordTypes } from '@/components/order/CareTimeline.vue'
import { getStatusLabel, OrderStatus } from '@/constants/statusMaps'

const props = defineProps({
  orderId: { type: String, default: '' },
  myOrders: { type: Array, default: () => [] },
  dailyStatus: { type: Object, default: null },
  careRecords: { type: Array, default: () => [] },
  recordUploading: Boolean,
  submitKey: { type: Number, default: 0 },
  orderLocked: Boolean,
  anomaly: Boolean,
  canWrite: { type: Boolean, default: true },
})
const emit = defineEmits(['update:orderId', 'upload-timeline', 'refresh'])
const editing = ref(false)
const types = props.anomaly ? anomalyTypes : recordTypes
const recordType = ref(Object.keys(types)[0])
const records = computed(() => props.anomaly ? props.careRecords.filter(r => Object.hasOwn(anomalyTypes, r.type_wsh)) : props.careRecords)
const content = ref('')
const fileInput = ref(null)
const photos = ref([])
const progress = computed(() => {
  const total = props.dailyStatus?.required_days_wsh?.length
  return total ? `已上传 ${props.dailyStatus.uploaded_days_wsh?.length || 0} / ${total} 天` : '暂无上传计划'
})
const canSubmit = computed(() => props.canWrite && !props.recordUploading && props.orderId && content.value.trim() && photos.value.length > 0)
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
  editing.value = false
}

// 上传成功或切换订单才清稿，收起编辑时保留选好的照片。
watch([() => props.submitKey, () => props.orderId, () => props.canWrite], resetDraft)
onBeforeUnmount(resetDraft)

function submitRecord() {
  if (!canSubmit.value) return
  emit('upload-timeline', {
    orderId: props.orderId, type: recordType.value, content: content.value.trim(),
    files: photos.value.map(photo => photo.file),
  })
}

</script>

<style scoped>
.records-grid { display: grid; grid-template-columns: minmax(240px, 320px) minmax(0, 1fr); gap: 16px; align-items: start; }
.records-grid > * { min-width: 0; }
.records-grid--locked { grid-template-columns: minmax(0, 1fr); }
.section-card { padding: 22px; display: grid; gap: 14px; }
.daily-tools { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; }
.daily-tools span { margin-right: auto; font-size: 14px; color: var(--ref-ink-soft); }
.missing-days { margin-top: 6px; font-size: 13px; line-height: 1.8; color: var(--ref-muted); }
.missing-days summary { cursor: pointer; width: fit-content; }
.daily-editor { display: grid; gap: 18px; padding: 24px 0 8px; }
.record-tabs { display: flex; flex-wrap: wrap; gap: 24px; }
.record-tabs button { padding: 6px 2px; background: none; border: 0; border-bottom: 2px solid transparent; color: var(--ref-muted); cursor: pointer; }
.record-tabs [aria-pressed=true] { color: var(--ref-brand-deep); border-color: currentColor; font-weight: 600; }
.draft-photos { display: grid; grid-template-columns: repeat(auto-fill, minmax(136px, 1fr)); gap: 14px; }
.draft-photos > div { position: relative; }
.remove-photo { position: absolute; top: 7px; right: 7px; width: 26px; height: 26px; border: 0; background: #211910bd; color: white; border-radius: 50%; font-size: 19px; cursor: pointer; }
.draft-photos img { display: block; width: 100%; object-fit: cover; aspect-ratio: 4/3; border-radius: 12px; }
@media (max-width: 760px) {
  .records-grid { grid-template-columns: minmax(0, 1fr); }
}
</style>
