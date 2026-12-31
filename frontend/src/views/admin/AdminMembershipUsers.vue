<template>
  <div class="page-shell membership-user-page">
    <PageHeader title="会员用户" description="查看会员开通情况与有效期，可刷新过期状态。">
      <select v-model="statusFilter" class="filter-select" @change="loadAll">
        <option value="">全部状态</option>
        <option value="active">生效中</option>
        <option value="inactive">未开通</option>
        <option value="expired">已过期</option>
        <option value="cancelled">已取消</option>
      </select>
      <button class="btn btn-outline icon-btn" type="button" :disabled="loading" @click="expireNow">
        <AppIcon><Clock /></AppIcon>
        <span>刷新过期</span>
      </button>
      <button class="btn btn-outline icon-btn" type="button" :disabled="loading" @click="loadAll">
        <AppIcon><Refresh /></AppIcon>
        <span>{{ loading ? '刷新中…' : '刷新' }}</span>
      </button>
    </PageHeader>

    <section>
      <div class="section-title">
        <h3>会员列表</h3>
        <span>{{ users.length }} 条记录</span>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-else class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>用户ID</th>
              <th>套餐</th>
              <th>等级</th>
              <th>状态</th>
              <th>有效期</th>
              <th>剩余天数</th>
              <th>来源</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in pagedUsers" :key="item.id_wsh || item.user_id_wsh">
              <td>{{ item.user_id_wsh }}</td>
              <td>
                <div class="plan-cell">
                  <strong>{{ item.plan_name_wsh || item.plan_code_wsh || '-' }}</strong>
                  <small>{{ item.plan_code_wsh || '-' }}</small>
                </div>
              </td>
              <td>Lv{{ item.level_wsh || 0 }}</td>
              <td>
                <span :class="['status-badge', statusClass(item.status_wsh)]">
                  {{ statusText(item.status_wsh) }}
                </span>
              </td>
              <td>{{ periodText(item.started_at_wsh, item.expires_at_wsh) }}</td>
              <td>{{ item.remaining_days_wsh || 0 }}</td>
              <td>{{ item.source_wsh || '-' }}</td>
            </tr>
            <tr v-if="users.length === 0">
              <td colspan="7" class="empty-cell">暂无会员用户</td>
            </tr>
          </tbody>
        </table>
      </div>
    <PaginationBar
      :page="currentPage"
      :page-size="pageSize"
      :total="total"
      :page-sizes="pageSizes"
      label="会员用户列表分页"
      @update:page="setPage"
      @update:page-size="setPageSize"
    />
    </section>

  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { Clock, Refresh } from '@element-plus/icons-vue'
import PageHeader from '@/components/common/PageHeader.vue'
import {
  expireMembershipsForAdmin,
  getAdminMembershipUsers,
} from '@/api/membership'
import { useAppStore } from '@/stores/app'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

// 这几个管理页都是同一套路：顶部筛选 → 请求列表 → 表格渲染 → 操作完再拉一遍
const appStore = useAppStore()
const loading = ref(false)
const statusFilter = ref('')
const users = ref([])
const { currentPage, pageSize, pageSizes, total, paged: pagedUsers, setPage, setPageSize } = usePagination(users)
onMounted(loadAll)

async function loadAll() {
  loading.value = true
  try {
    const params = statusFilter.value ? { status_wsh: statusFilter.value } : {}
    const res = await getAdminMembershipUsers(params)
    if (res.code === 200) {
      users.value = Array.isArray(res.data) ? res.data : []
    } else {
      appStore.addToast(res.message || '会员用户加载失败', 'error')
    }
  } catch (e) {
    appStore.addToast(e?.message || '会员用户加载失败', 'error')
  } finally {
    loading.value = false
  }
}

// 手动让后端把已经到期的会员标成过期，刷完再重新读一遍列表
async function expireNow() {
  try {
    const res = await expireMembershipsForAdmin()
    if (res.code === 200) {
      appStore.addToast(`已刷新 ${res.data || 0} 条过期会员`, 'success')
      await loadAll()
    } else {
      appStore.addToast(res.message || '过期会员刷新失败', 'error')
    }
  } catch (e) {
    appStore.addToast(e?.message || '过期会员刷新失败', 'error')
  }
}

// 状态码翻成中文，碰到没见过的值就原样显示
function statusText(status) {
  return {
    active: '生效中',
    inactive: '未开通',
    expired: '已过期',
    cancelled: '已取消',
  }[status] || status || '-'
}

// 只有生效中给绿灯，其他状态都按灰色处理
function statusClass(status) {
  return {
    active: 'is-on',
    inactive: 'is-off',
    expired: 'is-off',
    cancelled: 'is-off',
  }[status] || 'is-off'
}

// 起止时间拼成一段，两头都空就显示横杠
function periodText(startValue, endValue) {
  const start = dateText(startValue)
  const end = dateText(endValue)
  return start === '-' && end === '-' ? '-' : `${start} 至 ${end}`
}

// 后端返回的时间带个 T，去掉 T 再截到分钟就够了
function dateText(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

</script>

<style scoped>
.membership-user-page {
  display: grid;
  gap: 24px;
}

.membership-user-toolbar,
.toolbar-actions,
.section-title {
  align-items: center;
  display: flex;
  gap: 12px;
  min-width: 0;
}

.membership-user-toolbar,
.section-title {
  justify-content: space-between;
  flex-wrap: wrap;
}

.membership-user-toolbar h2,
.section-title h3 {
  margin: 0;
  min-width: 0;
}

.membership-user-toolbar h2 {
  font-size: 22px;
}

.toolbar-actions {
  flex-wrap: wrap;
}

.section-title {
  margin-bottom: 12px;
}

.section-title span,
.plan-cell small,
.empty-cell {
  color: var(--color-muted-foreground);
  font-size: 13px;
}

.filter-select,
.filter-input {
  min-height: 36px;
  padding: 8px 12px;
}

.filter-select {
  width: 120px;
}

.filter-input {
  min-width: 180px;
}

.plan-cell {
  display: grid;
  gap: 3px;
}

.status-badge {
  align-items: center;
  border-radius: var(--radius-pill);
  display: inline-flex;
  font-size: 12px;
  justify-content: center;
  min-width: 58px;
  padding: 4px 8px;
}

.status-badge.is-on {
  background: color-mix(in srgb, var(--ref-success) 14%, transparent);
  color: var(--ref-success);
}

.status-badge.is-wait {
  background: color-mix(in srgb, var(--ref-warning) 14%, transparent);
  color: var(--ref-warning);
}

.status-badge.is-off {
  background: color-mix(in srgb, var(--ref-muted) 14%, transparent);
  color: var(--ref-muted);
}

.empty-cell {
  padding: 32px;
  text-align: center;
}

@media (max-width: 720px) {
  .membership-user-toolbar,
  .toolbar-actions,
  .section-title {
    align-items: stretch;
    flex-direction: column;
  }

  .filter-select,
  .filter-input,
  .toolbar-actions .btn {
    width: 100%;
  }
}
</style>
