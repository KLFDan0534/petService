<template>
  <div class="merchant-keepers-page">
    <PageHeader title="照护师" description="通过审核的照护师，接单时才能指派。" />

    <MerchantAttendancePanel />

    <section class="review-section" aria-label="待审核的照护师申请">
      <h2 class="section-title">待审核的申请</h2>

      <LoadingSpinner v-if="loading" text="正在取数据..." />

      <EmptyState
        v-else-if="keepers.length === 0"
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
              <tr v-for="k in keepers" :key="k.id_wsh">
                <td>
                  <strong class="keeper-name">{{ k.name_wsh }}</strong>
                </td>
                <td>{{ k.phone_wsh || '—' }}</td>
                <td>{{ k.experience_years_wsh || 0 }} 年</td>
                <td>{{ k.max_pets_wsh || 0 }} 只</td>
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
import { onMounted, ref } from 'vue'
import { useAppStore } from '@/stores/app'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MerchantAttendancePanel from '@/components/merchant/MerchantAttendancePanel.vue'
import {
  getMerchantPendingKeepers,
  merchantApproveKeeper,
  merchantRejectKeeper,
} from '@/api/keeper'

const appStore = useAppStore()

const loading = ref(true)
const keepers = ref([])
const operating = ref(null)   // 正在处理的那条 id

onMounted(async () => {
  try {
    await loadPendingKeepers()
  } catch (e) {
    appStore.addToast('获取待审核列表失败', 'error')
  } finally {
    loading.value = false
  }
})

// 待审核的申请，接口按当前登录的商家给，不用自己传 id
async function loadPendingKeepers() {
  const r = await getMerchantPendingKeepers()
  if (r.code === 200) keepers.value = r.data || []
}

// 通过之后这条就从待审核里拿掉
async function approve(id) {
  operating.value = id
  try {
    const r = await merchantApproveKeeper(id)
    if (r.code === 200) {
      // 先在本地删掉，列表立刻少一条，不用干等重新请求
      keepers.value = keepers.value.filter(k => k.id_wsh !== id)
      appStore.addToast('已审核通过', 'success')
    } else {
      appStore.addToast(r.message || '操作失败', 'error')
    }
  } catch (e) {
    appStore.addToast('操作失败', 'error')
  } finally {
    operating.value = null
  }
}

// 驳回也是从待审核里拿掉，但不会进已通过列表，所以那边不用刷
async function reject(id) {
  operating.value = id
  try {
    const r = await merchantRejectKeeper(id)
    if (r.code === 200) {
      // 驳回的这条直接没了，不用去刷已通过列表
      keepers.value = keepers.value.filter(k => k.id_wsh !== id)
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

.row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
</style>
