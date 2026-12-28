<template>
  <section class="merchant-attendance">
    <div class="panel-header">
      <div>
        <h2>寄养员考勤</h2>
        <p>今日打卡记录</p>
      </div>
      <button class="btn btn-outline btn-sm" :disabled="loading" @click="loadData">刷新</button>
    </div>

    <div class="summary-grid">
      <div class="summary-item">
        <span>今日打卡</span>
        <strong>{{ attendanceRecords.length }}</strong>
      </div>
      <div class="summary-item">
        <span>上班中</span>
        <strong>{{ activeCount }}</strong>
      </div>
    </div>

    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>寄养员</th>
            <th>上班</th>
            <th>下班</th>
            <th>距离</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="attendanceRecords.length === 0">
            <td colspan="4" class="empty-cell">今日暂无打卡</td>
          </tr>
          <tr v-for="item in attendanceRecords" :key="item.id_wsh">
            <td>{{ item.keeper_name_wsh || `#${item.keeper_id_wsh}` }}</td>
            <td>{{ formatDateTime(item.check_in_at_wsh) }}</td>
            <td>{{ item.check_out_at_wsh ? formatDateTime(item.check_out_at_wsh) : '上班中' }}</td>
            <td>{{ formatMeters(item.check_in_distance_wsh) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useAppStore } from '@/stores/app'
import { formatDateTime as utilFormatDateTime } from '@/utils/format'
import { getMerchantTodayAttendance } from '@/api/attendance'

const appStore = useAppStore()
const attendanceRecords = ref([])
const loading = ref(false)
// 没有下班时间的，就说明人还在班上
const activeCount = computed(() => attendanceRecords.value.filter(item => !item.check_out_at_wsh).length)
onMounted(loadData)

async function loadData() {
  loading.value = true
  try {
    const attendanceRes = await getMerchantTodayAttendance()
    if (attendanceRes.code === 200) attendanceRecords.value = attendanceRes.data || []
  } catch (error) {
    appStore.addToast(error.message || '考勤数据加载失败', 'warning')
  } finally {
    loading.value = false
  }
}

function formatDateTime(value) {
  return utilFormatDateTime(value, { fallback: '-' })
}

// 距离取整再加个单位，万一不是数字就显示一根横杠
function formatMeters(value) {
  const number = Number(value)
  if (!Number.isFinite(number)) return '-'
  return `${Math.round(number)}m`
}
</script>

<style scoped>
.merchant-attendance {
  display: grid;
  gap: var(--space-3);
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}

.panel-header h2 {
  margin: 0 0 var(--space-1);
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-section);
  font-weight: 400;
  line-height: 1.33;
}

.panel-header p {
  margin: 0;
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}

.summary-item {
  display: grid;
  gap: var(--space-1);
  padding: var(--space-3) var(--space-4);
  background: var(--ref-surface);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble);
}

.summary-item span {
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}

.summary-item strong {
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-price);
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

.table-wrap {
  overflow-x: auto;
  background: var(--ref-surface);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble);
}

table {
  width: 100%;
  min-width: 560px;
  border-collapse: collapse;
}

th,
td {
  padding: var(--space-3) var(--space-4);
  border-bottom: 2px solid var(--ref-line);
  text-align: left;
  font-size: var(--text-note);
}

th {
  color: var(--ref-ink);
  background: var(--ref-sand);
  border-bottom: 2px solid var(--ink-outline);
  font-weight: 700;
}

.empty-cell {
  color: var(--ref-ink-soft);
  text-align: center;
}

tbody tr:last-child td {
  border-bottom: 0;
}

@media (max-width: 900px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }

  .panel-header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
