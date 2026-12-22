<template>
  <AppDialog visible title="评价这次服务" :description="`订单 ${order.order_no_wsh || order.id_wsh}`" size="lg" @close="!saving && emit('close')">
    <p v-if="loading">正在读取评价…</p>
    <section v-for="item in items" :key="item.type" class="review-row" :data-type="item.type">
      <div class="review-head">
        <strong>{{ item.label }} · {{ item.name }} <small v-if="item.done">已评价</small></strong>
        <StarRating v-model="item.score" :label="`评价${item.label}`" :disabled="saving || item.done" />
      </div>
      <textarea v-if="!item.done" v-model="item.content" class="form-control" :disabled="saving" rows="3" maxlength="200"
        :aria-label="`${item.label}评价`" :placeholder="item.type === 'service' ? '服务内容、环境和体验如何？（选填）' : '照护和沟通有哪些细节让你印象深刻？（选填）'" />
      <p v-else-if="item.content">{{ item.content }}</p>
    </section>
    <p v-if="error" class="review-error" role="alert">{{ error }}</p>
    <template #footer>
      <AppButton variant="quiet" :disabled="saving" @click="emit('close')">关闭</AppButton>
      <AppButton v-if="!loading && !items.length" @click="load">重新加载</AppButton>
      <AppButton v-else-if="items.some(item => !item.done)" variant="primary" :loading="saving" @click="submit">提交评价</AppButton>
    </template>
  </AppDialog>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import AppDialog from '@/components/common/AppDialog.vue'
import AppButton from '@/components/ui/AppButton.vue'
import StarRating from '@/components/ui/StarRating.vue'
import { createRating, getMyRatingsByOrder } from '@/api/rating'

const props = defineProps({ order: { type: Object, required: true } })
const emit = defineEmits(['close', 'reviewed'])
const items = ref([])
const saving = ref(false)
const loading = ref(false)
const error = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    const order = props.order
    const result = await getMyRatingsByOrder(order.id_wsh)
    if (result.code !== 200) throw new Error()
    items.value = [
      { type: 'service', label: '服务', id: order.service_id_wsh, name: order.service_name_wsh || '本次服务' },
      { type: 'keeper', label: '照护师', id: order.keeper_id_wsh, name: order.keeper_name_wsh || '本单照护师' },
    ].filter(item => item.id).map(item => {
      const old = result.data?.find(r => r.target_type_wsh === item.type)
      return { ...item, done: !!old, score: Number(old?.score_wsh || 0), content: old?.content_wsh || '' }
    })
    if (!items.value.length) error.value = '订单缺少可评价的服务信息'
  } catch { error.value = '评价加载失败，请重试' }
  finally { loading.value = false }
}
onMounted(load)

async function submit() {
  if (saving.value) return
  const pending = items.value.filter(item => !item.done)
  const missing = pending.find(item => !item.score && item.content.trim())
  if (missing || !pending.some(item => item.score)) {
    error.value = `请先为${missing?.label || '本次体验'}打星`
    return
  }
  saving.value = true
  error.value = ''
  try {
    // 每一项提交成功就锁定，另一项失败时只重试剩余的评价。
    for (const item of pending.filter(item => item.score)) {
      const result = await createRating({ order_id_wsh: props.order.id_wsh, target_id_wsh: item.id,
        target_type_wsh: item.type, score_wsh: item.score, content_wsh: item.content.trim() })
      if (result.code !== 200) throw new Error(result.message || '评价提交失败')
      item.done = true
    }
    emit('reviewed')
    emit('close')
  } catch (e) { error.value = e?.response?.data?.message || e?.message || '评价提交失败，请重试' }
  finally { saving.value = false }
}
</script>

<style scoped>
.review-row { display: grid; gap: 14px; }
.review-row + .review-row { border-top: 1px solid var(--ref-line); margin-top: 22px; padding-top: 22px; }
.review-head { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 12px; }
.review-row small { color: var(--ref-muted); font-weight: 400; }
.review-row p { white-space: pre-wrap; overflow-wrap: anywhere; }
.review-error { margin-top: 12px; color: var(--color-destructive); }
</style>
