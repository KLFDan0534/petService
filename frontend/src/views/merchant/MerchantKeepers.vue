<template>
  <div class="merchant-keepers-page">
    <PageHeader title="人员管理" description="查看本店全部寄养员与客服人员，以及今日打卡情况。" />

    <MerchantAttendancePanel />

    <section class="review-section" aria-label="本店寄养员">
      <div class="section-head">
        <h2 class="section-title">寄养员（{{ keepers.length }}）</h2>
        <div class="section-tools">
          <label class="attendance-switch" title="每人同时可接待的宠物数。修改后仅对新提交的申请生效，已有人员可在下方单独调整。">
            <span>新申请默认上限</span>
            <input
              class="max-pets-input"
              type="number"
              min="1"
              :key="merchant.default_max_pets_wsh"
              :defaultValue="merchant.default_max_pets_wsh"
              :disabled="loading || !merchantId || savingMaxPets.has(null)"
              @change="saveMaxPets($event.target)"
            >
            <span>只</span>
          </label>
          <label class="attendance-switch" title="关闭后寄养员不打卡也可以接单">
            <input
              type="checkbox"
              :checked="attendanceRequired"
              :disabled="savingAttendanceSetting || !merchantId"
              @change="toggleAttendanceRequired($event.target.checked)"
            >
            <span>打卡后才能接单</span>
          </label>
          <button class="btn btn-outline btn-sm" type="button" :disabled="loading || savingMaxPets.size > 0" @click="loadAll">刷新</button>
        </div>
      </div>

      <LoadingSpinner v-if="loading && !keepers.length" text="正在加载人员…" />

      <EmptyState
        v-else-if="keepers.length === 0"
        icon="师"
        title="本店暂无寄养员"
        description="审核通过的寄养员会出现在这里；如刚有人打卡却看不到，请确认打卡所属门店与当前账号是否为同一家。"
      />

      <div v-else class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>寄养员</th>
              <th>联系电话</th>
              <th>从业年限</th>
              <th>最大接待</th>
              <th>状态</th>
              <th>今日打卡</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="k in pagedKeepers" :key="k.id_wsh">
              <td>
                <strong class="keeper-name">{{ k.name_wsh || `#${k.id_wsh}` }}</strong>
              </td>
              <td>{{ k.phone_wsh || '—' }}</td>
              <td>{{ k.experience_years_wsh || 0 }} 年</td>
              <td>
                <input
                  class="max-pets-input"
                  type="number"
                  min="1"
                  :aria-label="(k.name_wsh || '#' + k.id_wsh) + '的接待上限（只）'"
                  :key="k.max_pets_wsh"
                  :defaultValue="k.max_pets_wsh"
                  :disabled="loading || savingMaxPets.has(k)"
                  @change="saveMaxPets($event.target, k)"
                >
                <span> 只</span>
              </td>
              <td>
                <span class="badge" :class="keeperStatus(k).badge">{{ keeperStatus(k).label }}</span>
              </td>
              <td>
                <template v-if="attendanceByKeeper[k.id_wsh]">
                  <span class="checkin-time">{{ formatDateTime(attendanceByKeeper[k.id_wsh].check_in_at_wsh) }}</span>
                  <span
                    class="badge"
                    :class="attendanceByKeeper[k.id_wsh].check_out_at_wsh ? 'badge-secondary' : 'badge-success'"
                  >
                    {{ attendanceByKeeper[k.id_wsh].check_out_at_wsh ? '已下班' : '上班中' }}
                  </span>
                </template>
                <span v-else class="muted">今日未打卡</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <PaginationBar
        :page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="pageSizes"
        label="寄养员列表分页"
        @update:page="setPage"
        @update:page-size="setPageSize"
      />
    </section>

    <section class="review-section" aria-label="本店客服人员">
      <h2 class="section-title">客服人员（{{ csStaff.length }}）</h2>

      <EmptyState
        v-if="!csStaff.length"
        icon="客"
        title="本店暂无客服人员"
        description="客服申请审核通过后会出现在这里。"
      />

      <div v-else class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>客服人员</th>
              <th>用户名</th>
              <th>状态</th>
              <th>加入时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="c in pagedCsStaff" :key="c.id_wsh || c.user_id_wsh">
              <td><strong class="keeper-name">{{ c.nickname_wsh || c.username_wsh || `#${c.user_id_wsh}` }}</strong></td>
              <td>{{ c.username_wsh || '—' }}</td>
              <td><span class="badge badge-success">已通过</span></td>
              <td>{{ formatDateTime(c.reviewed_at_wsh || c.created_at_wsh) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <PaginationBar
        :page="csPage"
        :page-size="csPageSize"
        :total="csTotal"
        :page-sizes="csPageSizes"
        label="客服人员列表分页"
        @update:page="setCsPage"
        @update:page-size="setCsPageSize"
      />
    </section>

    <section class="review-section" aria-label="待审核的照护师申请">
      <h2 class="section-title">待审核的申请（{{ pendingKeepers.length }}）</h2>

      <LoadingSpinner v-if="loading && !pendingKeepers.length" text="正在取数据..." />

      <EmptyState
        v-else-if="pendingKeepers.length === 0"
        icon="师"
        title="暂无待审核的照护师申请"
        description="有新的申请时，会出现在这里。"
      />

      <template v-else>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>照护师</th>
                <th>联系电话</th>
                <th>从业年限</th>
                <th>最大接待</th>
                <th>简介</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="k in pendingKeepers" :key="k.id_wsh">
                <td>
                  <strong class="keeper-name">{{ k.name_wsh }}</strong>
                </td>
                <td>{{ k.phone_wsh || '—' }}</td>
                <td>{{ k.experience_years_wsh || 0 }} 年</td>
                <td>{{ k.max_pets_wsh ?? '—' }} 只</td>
                <td class="keeper-bio">{{ k.bio_wsh || '—' }}</td>
                <td>
                  <div class="row-actions">
                    <button
                      class="btn btn-success btn-sm"
                      type="button"
                      :disabled="operating === k.id_wsh"
                      @click="approve(k.id_wsh)"
                    >审核通过</button>
                    <button
                      class="btn btn-danger btn-sm"
                      type="button"
                      :disabled="operating === k.id_wsh"
                      @click="reject(k.id_wsh)"
                    >驳回</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useAppStore } from '@/stores/app'
import { KeeperOnlineStatus } from '@/constants/statusMaps'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MerchantAttendancePanel from '@/components/merchant/MerchantAttendancePanel.vue'
import { getMyMerchant, updateMerchant } from '@/api/merchant'
import { getMerchantCustomerServiceStaff } from '@/api/merchantCustomerService'
import { getMerchantTodayAttendance } from '@/api/attendance'
import {
  getKeepersByMerchant,
  getMerchantPendingKeepers,
  merchantApproveKeeper,
  merchantRejectKeeper,
  updateKeeperMaxPets,
} from '@/api/keeper'
import { formatDateTime as utilFormatDateTime } from '@/utils/format'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

const appStore = useAppStore()

const loading = ref(true)
const merchantId = ref(null)
const merchant = ref({})
const savingAttendanceSetting = ref(false)
const savingMaxPets = reactive(new Set())
const keepers = ref([])
const csStaff = ref([])
const pendingKeepers = ref([])
const { currentPage, pageSize, pageSizes, total, paged: pagedKeepers, setPage, setPageSize } = usePagination(keepers)
const { currentPage: csPage, pageSize: csPageSize, pageSizes: csPageSizes, total: csTotal, paged: pagedCsStaff, setPage: setCsPage, setPageSize: setCsPageSize } = usePagination(csStaff)
const attendanceRecords = ref([])
const operating = ref(null)   // 正在处理的那条 id

const attendanceByKeeper = computed(() => {
  const map = {}
  for (const record of attendanceRecords.value) {
    if (record?.keeper_id_wsh != null) map[record.keeper_id_wsh] ??= record
  }
  return map
})

const attendanceRequired = computed(() => Number(merchant.value?.attendance_required_wsh ?? 1) === 1)

function keeperStatus(keeper) {
  const shift = attendanceByKeeper.value[keeper.id_wsh]
  if (attendanceRequired.value && (!shift || shift.check_out_at_wsh)) {
    return { label: shift ? '已下班不可接单' : '未打卡不可接单', badge: 'badge-warning' }
  }
  return KeeperOnlineStatus[keeper.status_wsh] || { label: '—', badge: 'badge-secondary' }
}

async function toggleAttendanceRequired(checked) {
  if (!merchantId.value || savingAttendanceSetting.value) return
  savingAttendanceSetting.value = true
  try {
    const res = await updateMerchant(merchantId.value, { attendance_required_wsh: checked ? 1 : 0 })
    if (res.code === 200) {
      merchant.value = { ...merchant.value, attendance_required_wsh: checked ? 1 : 0 }
      appStore.addToast(checked ? '已开启：打卡后才能接单' : '已关闭：不打卡也可以接单', 'success')
    } else {
      appStore.addToast(res.message || '保存失败', 'error')
    }
  } catch (e) {
    appStore.addToast(e?.response?.data?.message || e?.message || '保存失败', 'error')
  } finally {
    savingAttendanceSetting.value = false
  }
}

async function saveMaxPets(input, keeper = null) {
  // defaultValue 保留上次保存的值，其他行更新时不会覆盖正在输入的数字。
  const n = input.valueAsNumber
  if (!Number.isInteger(n) || n < 1) {
    input.value = input.defaultValue
    appStore.addToast('接待上限必须为正整数', 'warning')
    return
  }
  if (input.value === input.defaultValue || savingMaxPets.has(keeper)) return
  savingMaxPets.add(keeper)
  try {
    const res = keeper
      ? await updateKeeperMaxPets(keeper.id_wsh, n)
      : await updateMerchant(merchantId.value, { default_max_pets_wsh: n })
    if (res.code !== 200) throw new Error(res.message || '保存失败')
    if (keeper) Object.assign(keeper, { max_pets_wsh: n }, res.data)
    else merchant.value.default_max_pets_wsh = n
    appStore.addToast(keeper ? '已更新该寄养员的接待上限' : '已保存，仅对新提交的申请生效', 'success')
  } catch (e) {
    input.value = input.defaultValue
    appStore.addToast(e?.response?.data?.message || e?.message || '保存失败', 'error')
  } finally {
    savingMaxPets.delete(keeper)
  }
}

function formatDateTime(value) {
  return utilFormatDateTime(value, { fallback: '-' })
}

onMounted(loadAll)

async function loadAll() {
  loading.value = true
  try {
    const [merchantRes, pendingRes, attendanceRes, staffRes] = await Promise.allSettled([
      getMyMerchant(),
      getMerchantPendingKeepers(),
      getMerchantTodayAttendance(),
      getMerchantCustomerServiceStaff(),
    ])

    if (merchantRes.status === 'fulfilled' && merchantRes.value?.code === 200) {
      merchant.value = merchantRes.value.data || {}
      merchantId.value = merchant.value.id_wsh || null
    }
    if (pendingRes.status === 'fulfilled' && pendingRes.value?.code === 200) {
      pendingKeepers.value = pendingRes.value.data || []
    }
    if (attendanceRes.status === 'fulfilled' && attendanceRes.value?.code === 200) {
      attendanceRecords.value = attendanceRes.value.data || []
    }
    if (staffRes.status === 'fulfilled' && staffRes.value?.code === 200) {
      csStaff.value = staffRes.value.data || []
    }

    if (merchantId.value) {
      const keepersRes = await getKeepersByMerchant(merchantId.value)
      if (keepersRes.code === 200) keepers.value = keepersRes.data || []
    } else {
      keepers.value = []
    }
  } catch (e) {
    appStore.addToast(e?.message || '获取人员列表失败', 'error')
  } finally {
    loading.value = false
  }
}

// 通过之后这条就从待审核里拿掉，并刷新本店寄养员列表
async function approve(id) {
  operating.value = id
  try {
    const r = await merchantApproveKeeper(id)
    if (r.code === 200) {
      pendingKeepers.value = pendingKeepers.value.filter(k => k.id_wsh !== id)
      appStore.addToast('已审核通过', 'success')
      await loadAll()
    } else {
      appStore.addToast(r.message || '操作失败', 'error')
    }
  } catch (e) {
    appStore.addToast('操作失败', 'error')
  } finally {
    operating.value = null
  }
}

// 驳回也是从待审核里拿掉，但不会进已通过列表
async function reject(id) {
  operating.value = id
  try {
    const r = await merchantRejectKeeper(id)
    if (r.code === 200) {
      pendingKeepers.value = pendingKeepers.value.filter(k => k.id_wsh !== id)
      appStore.addToast('已驳回', 'success')
    } else {
      appStore.addToast(r.message || '操作失败', 'error')
    }
  } catch (e) {
    appStore.addToast('操作失败', 'error')
  } finally {
    operating.value = null
  }
}
</script>

<style scoped>
.merchant-keepers-page {
  display: flex;
  flex-direction: column;
  gap: var(--space-8);
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-bottom: var(--space-3);
}

.section-tools {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.attendance-switch {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
  font-weight: 600;
  cursor: pointer;
}

.attendance-switch input {
  width: 16px;
  min-height: 16px;
  accent-color: var(--ref-brand);
}

input.max-pets-input {
  width: 72px;
  min-height: 32px;
  padding: 2px 8px;
  text-align: center;
}

.section-head .section-title {
  margin-bottom: 0;
}

.section-title {
  margin-bottom: var(--space-3);
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-section);
  font-weight: 400;
  line-height: 1.33;
}

.table-wrap {
  max-width: 100%;
  overflow-x: auto;
  background: var(--ref-surface);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble);
}

.table-wrap table {
  min-width: 760px;
}

.keeper-name {
  color: var(--ref-ink);
}

.keeper-bio {
  max-width: 280px;
  color: var(--ref-ink-soft);
}

.muted {
  color: var(--ref-muted);
}

.checkin-time {
  margin-right: var(--space-2);
  color: var(--ref-ink-soft);
  font-variant-numeric: tabular-nums;
}

.row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
</style>
