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
  gap: 16px;
  margin-bottom: 24px;
}
.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.panel-header h2 {
  margin: 0 0 4px;
  font-size: 18px;
  font-weight: 600;
  color: #1f2329;
}
.panel-header p {
  margin: 0;
  font-size: 13px;
  color: #8f959e;
}
.summary-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.summary-item {
  display: grid;
  gap: 4px;
  padding: 12px;
  border: 1px solid #dee0e3;
  border-radius: var(--radius-inline);
  background: #fff;
}
.summary-item span {
  font-size: 12px;
  color: #8f959e;
}
.summary-item strong {
  font-size: 20px;
  color: #1f2329;
}
.table-wrap {
  overflow-x: auto;
  border: 1px solid #dee0e3;
  border-radius: var(--radius-inline);
  background: #fff;
}
table {
  width: 100%;
  border-collapse: collapse;
  min-width: 560px;
}
th,
td {
  padding: 10px 12px;
  border-bottom: 1px solid #eff0f2;
  text-align: left;
  font-size: 13px;
}
th {
  color: #646a73;
  background: #fafafa;
  font-weight: 600;
}
.empty-cell {
  color: #8f959e;
  text-align: center;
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
