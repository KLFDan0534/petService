<template>
  <section v-if="orderId">
      <header class="daily-tools">
        <span>{{ anomaly ? '异常记录' : '照护记录' }} {{ records.length }} 条</span>
        <button type="button" class="btn btn-sm btn-outline" @click="$emit('refresh')">刷新</button>
        <button v-if="canWrite" type="button" class="btn btn-sm btn-primary" :aria-expanded="editing" @click="editing = !editing">
          <EditPen v-if="!editing" width="16" aria-hidden="true" />{{ editing ? '收起编辑' : anomaly ? '上报异常' : '写动态' }}
        </button>
      </header>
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
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useDraftPhotos } from '@/composables/useDraftPhotos'
import { Camera, EditPen } from '@element-plus/icons-vue'
import CareTimeline, { anomalyTypes, recordTypes } from '@/components/order/CareTimeline.vue'

const props = defineProps({
  orderId: { type: String, default: '' },
  careRecords: { type: Array, default: () => [] },
  recordUploading: Boolean,
  submitKey: { type: Number, default: 0 },
  anomaly: Boolean,
  canWrite: { type: Boolean, default: true },
})
const emit = defineEmits(['upload-timeline', 'refresh'])
const editing = ref(false)
const types = props.anomaly ? anomalyTypes : recordTypes
const recordType = ref(Object.keys(types)[0])
const records = computed(() => props.anomaly ? props.careRecords.filter(r => Object.hasOwn(anomalyTypes, r.type_wsh)) : props.careRecords)
const content = ref('')
const { fileInput, photos, addPhotos, removePhoto, clearPhotos } = useDraftPhotos()
const canSubmit = computed(() => props.canWrite && !props.recordUploading && props.orderId && content.value.trim() && photos.value.length > 0)
const placeholders = {
  feed: '例如：上午 8 点喂食 100g，食欲正常',
  activity: '例如：下午散步 40 分钟，精神状态良好',
  medication: '例如：已按主人要求服药',
  health: '例如：体温正常，无异常情况',
  note: '记录今天的照护情况',
}

function resetDraft() {
  clearPhotos()
  content.value = ''
  editing.value = false
}

// 上传成功或切换订单才清稿，收起编辑时保留选好的照片。
watch([() => props.submitKey, () => props.orderId, () => props.canWrite], resetDraft)

function submitRecord() {
  if (!canSubmit.value) return
  emit('upload-timeline', {
    orderId: props.orderId, type: recordType.value, content: content.value.trim(),
    files: photos.value.map(photo => photo.file),
  })
}

</script>

<style scoped>
.daily-tools { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; }
.daily-tools span { margin-right: auto; font-size: 14px; color: var(--ref-ink-soft); }
.daily-editor { display: grid; gap: var(--space-md); padding: 24px 0 8px; }
.record-tabs { display: flex; flex-wrap: wrap; gap: 24px; }
.record-tabs button { padding: 6px 2px; background: none; border: 0; border-bottom: 2px solid transparent; color: var(--ref-muted); cursor: pointer; }
.record-tabs [aria-pressed=true] { color: var(--ref-brand-deep); border-color: currentColor; font-weight: 600; }
.draft-photos { display: grid; grid-template-columns: repeat(auto-fill, minmax(136px, 1fr)); gap: var(--space-sm); }
.draft-photos > div { position: relative; }
.remove-photo { position: absolute; top: 7px; right: 7px; width: 26px; height: 26px; border: 0; background: #211910bd; color: white; border-radius: 50%; font-size: 19px; cursor: pointer; }
.draft-photos img { display: block; width: 100%; object-fit: cover; aspect-ratio: 4/3; border-radius: 12px; }
</style>
