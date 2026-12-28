<template>
  <div class="business-hours-page">
    <PageHeader title="营业时间" description="停业期间不会派新单，已经接的订单照常进行。" />

    <LoadingSpinner v-if="loading" text="正在取数据..." />

    <EmptyState
      v-else-if="!merchant"
      icon="店"
      title="还没有门店资料"
      description="当前账号尚未绑定商家资料，暂不能设置营业时间。"
    />

    <div v-else class="settings-grid">
      <section class="mode-panel" aria-label="营业方式">
        <h2 class="block-title">营业方式</h2>
        <div
          v-for="mode in storeModes"
          :key="mode.value"
          class="mode-row"
          :class="{ 'is-active': merchant.store_mode_wsh === mode.value }"
        >
          <label class="mode-option">
            <input
              type="radio"
              name="store-mode"
              :checked="merchant.store_mode_wsh === mode.value"
              :disabled="modeSaving"
              @change="changeStoreMode(mode.value)"
            >
            <span class="mode-label">{{ mode.label }}</span>
          </label>
          <p class="mode-note">{{ mode.note }}</p>
        </div>
        <p class="store-status">
          当前：<span :class="['badge', storeStatusBadge]">{{ storeStatusLabel }}</span>
        </p>
      </section>

      <section class="hours-panel" aria-label="每周营业时间">
        <h2 class="block-title">每周营业时间</h2>
        <p class="hours-note">勾选休息后，该日不会参与自动营业判断。</p>

        <div class="hours-list">
          <div v-for="row in scheduleRows" :key="row.day" class="hour-row">
            <div class="hour-day">{{ row.label }}</div>
            <label class="closed-toggle">
              <input v-model="row.form.is_closed_wsh" type="checkbox" :true-value="1" :false-value="0">
              <span>休息</span>
            </label>
            <input
              v-model="row.form.open_time_wsh"
              class="time-input"
              type="time"
              aria-label="开门时间"
              :disabled="Number(row.form.is_closed_wsh) === 1"
            >
            <span class="dash">-</span>
            <input
              v-model="row.form.close_time_wsh"
              class="time-input"
              type="time"
              aria-label="关门时间"
              :disabled="Number(row.form.is_closed_wsh) === 1"
            >
            <button
              class="btn btn-primary btn-sm"
              type="button"
              :disabled="savingDay === row.day"
              @click="saveDay(row.day)"
            >
              {{ savingDay === row.day ? '保存中...' : '保存' }}
            </button>
            <button
              v-if="row.form.id_wsh"
              class="btn btn-outline btn-sm"
              type="button"
              :disabled="deletingDay === row.day"
              @click="deleteDay(row.day)"
            >
              {{ deletingDay === row.day ? '删除中...' : '删除' }}
            </button>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useAppStore } from '@/stores/app'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import { getMy, updateStoreMode, getBusinessHours, upsertBusinessHours, deleteBusinessHour } from '@/services/merchantService'
import { MerchantStoreStatus, getStatusLabel, getStatusBadge } from '@/constants/statusMaps'

const appStore = useAppStore()
const loading = ref(true)
const modeSaving = ref(false)
const savingDay = ref(null)
const deletingDay = ref(null)
const merchant = ref(null)

// 一周七天固定用 1~7 代表周一到周日，跟后端的 day_of_week_wsh 对齐
const weekDays = [1, 2, 3, 4, 5, 6, 7]
const dayLabels = {
  1: '周一',
  2: '周二',
  3: '周三',
  4: '周四',
  5: '周五',
  6: '周六',
  7: '周日',
}

const storeModes = [
  { value: 0, label: '自动', note: '按右边的时间表开门和关门。' },
  { value: 1, label: '开店', note: '一直营业，不看时间表。' },
  { value: 2, label: '关店', note: '一直停业，直到你改回来。' },
]

// 七天的设置都挂在这张表里，key 是星期几，值是那天的营业情况
const scheduleMap = reactive({})

const storeStatusLabel = computed(() => getStatusLabel(MerchantStoreStatus, merchant.value?.store_status_wsh))
const storeStatusBadge = computed(() => getStatusBadge(MerchantStoreStatus, merchant.value?.store_status_wsh))

// 这天还没存过记录时用这套默认值顶上，营业时间默认朝九晚六
function createDefaultDay(day) {
  return {
    id_wsh: null,
    merchant_id_wsh: merchant.value?.id_wsh ?? null,
    day_of_week_wsh: day,
    open_time_wsh: '09:00',
    close_time_wsh: '18:00',
    is_closed_wsh: 0,
  }
}

// 先把七天都铺满，后面拿到接口数据再按星期盖上去，表格就永远是七行
weekDays.forEach(day => {
  scheduleMap[day] = createDefaultDay(day)
})

// 模板要按周一到周日固定顺序渲染，所以把表里的 key 转成数组
const scheduleRows = computed(() => weekDays.map(day => ({
  day,
  label: dayLabels[day],
  form: scheduleMap[day],
})))

// 后端可能给 "09:00:00"，可 input[type=time] 只认 "09:00"，所以把秒砍掉
function normalizeTime(value) {
  if (!value) return '09:00'
  const text = String(value)
  return text.length >= 5 ? text.slice(0, 5) : text
}

// 提交时反过来把秒补回去，后端要的是完整的 时:分:秒
function toPayloadTime(value) {
  if (!value) return null
  const text = String(value)
  return text.length === 5 ? `${text}:00` : text
}

// 七天全清回默认值，没绑定商家或者加载失败时就停在这个样子
function resetSchedule() {
  weekDays.forEach(day => {
    scheduleMap[day] = createDefaultDay(day)
  })
}

// 把接口给的营业时间按星期塞回表里，接口没给的星期就留着默认值
function applyHours(list) {
  resetSchedule()
  ;(list || []).forEach(item => {
    const day = Number(item.day_of_week_wsh)
    if (!scheduleMap[day]) return
    scheduleMap[day] = {
      ...createDefaultDay(day),
      ...item,
      open_time_wsh: normalizeTime(item.open_time_wsh),
      close_time_wsh: normalizeTime(item.close_time_wsh),
      is_closed_wsh: Number(item.is_closed_wsh ?? 0),
    }
  })
}

// 先取商家资料，再用商家 id 拿这家的营业时间；没有商家就只把七天清成默认
async function reloadPage() {
  const current = await getMy()
  merchant.value = current || null
  if (!current?.id_wsh) {
    resetSchedule()
    return
  }
  const list = await getBusinessHours(current.id_wsh)
  applyHours(list)
}

async function loadPage() {
  loading.value = true
  try {
    await reloadPage()
  } catch (error) {
    appStore.addToast('加载营业时间失败', 'error')
  } finally {
    loading.value = false
  }
}

// 切营业模式：0 按每周时间自动判断，1 强制开店，2 强制关店
async function changeStoreMode(mode) {
  if (!merchant.value?.id_wsh) return
  modeSaving.value = true
  try {
    await updateStoreMode(merchant.value.id_wsh, mode)
    await reloadPage()
    appStore.addToast('营业模式已更新', 'success')
  } catch (error) {
    appStore.addToast('更新营业模式失败', 'error')
  } finally {
    modeSaving.value = false
  }
}

// 一天一天分开存，点哪行的保存就只提交那一天
async function saveDay(day) {
  if (!merchant.value?.id_wsh) return
  const form = scheduleMap[day]
  if (!form) return
  savingDay.value = day
  try {
    // 用 upsert 是因为这天可能还没记录，有就改没有就新建，前端不用分两条路
    await upsertBusinessHours(merchant.value.id_wsh, {
      day_of_week_wsh: day,
      open_time_wsh: toPayloadTime(form.open_time_wsh),
      close_time_wsh: toPayloadTime(form.close_time_wsh),
      is_closed_wsh: Number(form.is_closed_wsh ?? 0),
    })
    await reloadPage()
    appStore.addToast(`${dayLabels[day]}营业时间已保存`, 'success')
  } catch (error) {
    appStore.addToast('保存营业时间失败', 'error')
  } finally {
    savingDay.value = null
  }
}

// 删除只对已经存过的日子开放，删完那天回到默认的朝九晚六
async function deleteDay(day) {
  if (!merchant.value?.id_wsh) return
  const form = scheduleMap[day]
  if (!form?.id_wsh) return
  deletingDay.value = day
  try {
    await deleteBusinessHour(merchant.value.id_wsh, form.id_wsh)
    await reloadPage()
    appStore.addToast(`${dayLabels[day]}营业时间已删除`, 'success')
  } catch (error) {
    appStore.addToast('删除营业时间失败', 'error')
  } finally {
    deletingDay.value = null
  }
}

onMounted(loadPage)
</script>

<style scoped>
.business-hours-page {
  display: flex;
  flex-direction: column;
}

.settings-grid {
  display: grid;
  gap: var(--space-10);
  align-items: start;
}

@media (min-width: 1024px) {
  .settings-grid {
    grid-template-columns: 280px minmax(0, 1fr);
  }
}

.block-title {
  margin-bottom: var(--space-3);
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-section);
  font-weight: 400;
  line-height: 1.33;
}

.mode-row {
  padding: var(--space-2) 0;
  border-top: 2px solid var(--ref-line);
}

.mode-row:last-of-type {
  border-bottom: 2px solid var(--ref-line);
}

.mode-option {
  display: flex;
  min-height: var(--control-height);
  align-items: center;
  gap: var(--space-3);
  cursor: pointer;
}

.mode-option input {
  width: 20px;
  height: 20px;
  accent-color: var(--ref-brand);
}

.mode-label {
  color: var(--ref-ink);
  font-size: var(--text-body);
  font-weight: 700;
}

.mode-row.is-active .mode-label {
  color: var(--ref-brand-deep);
}

.mode-note {
  padding-left: calc(20px + var(--space-3));
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}

.store-status {
  margin-top: var(--space-4);
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}

.hours-note {
  margin-bottom: var(--space-3);
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}

.hours-list {
  display: grid;
  gap: var(--space-2);
}

.hour-row {
  display: grid;
  grid-template-columns: 64px 76px 132px 12px 132px min-content min-content;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble-sm);
}

.hour-day {
  color: var(--ref-ink);
  font-weight: 700;
}

.closed-toggle {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
  white-space: nowrap;
}

.closed-toggle input {
  width: 18px;
  height: 18px;
}

.time-input {
  width: 100%;
  min-width: 0;
}

.dash {
  color: var(--ref-ink-soft);
  text-align: center;
}

@media (max-width: 900px) {
  .hour-row {
    grid-template-columns: 1fr;
    align-items: stretch;
  }

  .dash {
    display: none;
  }
}
</style>
