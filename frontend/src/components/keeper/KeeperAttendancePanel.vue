<template>
  <section class="attendance-panel">
    <div class="attendance-main">
      <div>
        <h3>今日考勤</h3>
        <p v-if="currentAttendance" class="attendance-meta">
          已打卡上班 · 上班 {{ formatDateTime(currentAttendance.check_in_at_wsh) }}
          <span v-if="currentAttendance.check_in_distance_wsh != null">
            · 距店 {{ formatMeters(currentAttendance.check_in_distance_wsh) }}
          </span>
        </p>
        <p v-else class="attendance-meta">未打卡 · 点击右侧按钮完成上班打卡</p>
      </div>
      <button
        class="btn btn-primary btn-sm"
        :disabled="submitting || loading"
        @click="currentAttendance ? submitCheckOut() : submitCheckIn()"
      >
        <span>{{ currentAttendance ? '下班打卡' : '上班打卡' }}</span>
      </button>
    </div>

    <div v-if="currentAttendance?.check_in_address_wsh" class="attendance-address">
      {{ currentAttendance.check_in_address_wsh }}
    </div>

    <div v-if="records.length" class="attendance-records">
      <div v-for="item in records" :key="item.id_wsh" class="attendance-record">
        <span>{{ formatDateTime(item.check_in_at_wsh) }}</span>
        <span>{{ item.check_out_at_wsh ? formatDateTime(item.check_out_at_wsh) : '上班中' }}</span>
        <span>{{ formatMeters(item.check_in_distance_wsh) }}</span>
      </div>
    </div>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useAppStore } from '@/stores/app'
import { getCurrentAddress, isHandoverDebugSkip } from '@/composables/useAmapLocation'
import { formatDateTime as utilFormatDateTime } from '@/utils/format'
import { checkIn, checkOut, getCurrentAttendance, getTodayAttendance } from '@/api/attendance'

const appStore = useAppStore()
// 把最新的「当前班次」状态回传给父组件，页头按钮文案才不会陈旧
const emit = defineEmits(['status-change'])

// currentAttendance 是今天还没下班的那条，records 是今天全部的打卡流水
const currentAttendance = ref(null)
const records = ref([])
const loading = ref(false)
const submitting = ref(false)

onMounted(loadAttendance)

async function loadAttendance() {
  loading.value = true
  try {
    // 两个接口互不依赖，一起发出去，不用等第一个回来再发第二个
    const [currentRes, todayRes] = await Promise.all([
      getCurrentAttendance(),
      getTodayAttendance(),
    ])
    if (currentRes.code === 200) {
      currentAttendance.value = currentRes.data || null
      emit('status-change', currentAttendance.value)
    }
    if (todayRes.code === 200) records.value = todayRes.data || []
  } catch (error) {
    appStore.addToast(error.message || '考勤记录加载失败', 'warning')
  } finally {
    loading.value = false
  }
}

// 上班和下班走同一套提交逻辑，只是调的接口和成功提示不一样
async function submitCheckIn() {
  await submitAttendance(checkIn, '上班打卡成功')
}

async function submitCheckOut() {
  await submitAttendance(checkOut, '下班打卡成功')
}

async function submitAttendance(action, successText) {
  if (submitting.value) return
  submitting.value = true
  try {
    // 调试开关打开：不校验距离，无条件打卡（不取定位，坐标填 0）
    if (await isHandoverDebugSkip()) {
      const res = await action({
        latitude_wsh: 0,
        longitude_wsh: 0,
        address_wsh: '调试模式（未定位）',
        accuracy_wsh: null,
        location_source_wsh: 'debug_skip',
      })
      if (res.code === 200) {
        appStore.addToast(successText, 'success')
        await loadAttendance()
      }
      return
    }
    // 为什么打卡前要先拿定位？后端要靠经纬度算出离店多远，顺便记下地址
    const location = await getCurrentAddress()
    const res = await action({
      latitude_wsh: location.latitude_wsh,
      longitude_wsh: location.longitude_wsh,
      address_wsh: location.address_wsh,
      accuracy_wsh: location.accuracy_wsh,
      location_source_wsh: location.location_source_wsh,
    })
    if (res.code === 200) {
      appStore.addToast(successText, 'success')
      await loadAttendance()
    }
  } catch (error) {
    appStore.addToast(error.message || '打卡失败，请确认已允许定位', 'warning')
  } finally {
    submitting.value = false
  }
}

function formatDateTime(value) {
  return utilFormatDateTime(value, { fallback: '-' })
}

// 后端给的距离是带小数的米数，界面上取整再加个单位就够了
function formatMeters(value) {
  const number = Number(value)
  if (!Number.isFinite(number)) return '-'
  return `${Math.round(number)}m`
}
</script>

<style scoped>
.attendance-panel {
  display: grid;
  gap: 10px;
  padding: 14px 16px;
  margin-bottom: 16px;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-inline);
}
.attendance-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.attendance-main h3 {
  margin: 0 0 4px;
  font-size: 15px;
  font-weight: 600;
  color: var(--ref-ink);
}
.attendance-meta,
.attendance-address {
  margin: 0;
  font-size: 12px;
  color: var(--ref-muted);
}
.attendance-records {
  display: grid;
  gap: 6px;
  padding-top: 8px;
  border-top: 1px solid var(--ref-line);
}
.attendance-record {
  display: grid;
  grid-template-columns: 1fr 1fr 72px;
  gap: 8px;
  font-size: 12px;
  color: var(--ref-muted);
}
@media (max-width: 640px) {
  .attendance-main {
    align-items: flex-start;
    flex-direction: column;
  }
  .attendance-record {
    grid-template-columns: 1fr;
  }
}
</style>
