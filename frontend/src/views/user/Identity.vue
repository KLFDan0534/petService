<template>
  <div class="identity-page page-shell section-stack">
    <PageHeader
      title="身份与服务"
      description="商家、照护师、商家客服三类身份都在这里申请与进入，审核状态由平台或所属商家维护。"
    />

    <LoadingSpinner v-if="loading" text="正在加载身份与服务状态…" />

    <EmptyState
      v-else-if="loadError"
      icon="!"
      title="身份状态加载失败"
      :description="loadError"
    >
      <button type="button" class="btn btn-primary" @click="loadIdentity">重新加载</button>
    </EmptyState>

    <section v-else class="identity-list" aria-label="身份列表">
      <article v-for="entry in entries" :key="entry.key" class="card identity-card">
        <span class="identity-icon">
          <AppIcon aria-hidden="true"><component :is="entry.icon" /></AppIcon>
        </span>

        <div class="identity-copy">
          <div class="identity-title">
            <h2>{{ entry.title }}</h2>
            <span v-if="entry.badge" :class="['badge', badgeClass(entry.badge.tone)]">
              {{ entry.badge.label }}
            </span>
          </div>
          <p>{{ entry.desc }}</p>
        </div>

        <router-link v-if="entry.to" :to="entry.to" class="btn btn-secondary">
          {{ entry.cta }}
        </router-link>
        <router-link
          v-if="entry.key === 'cs' && authStore.isCs"
          to="/merchant/support/chat"
          class="btn btn-secondary"
        >
          进入客服会话
        </router-link>
      </article>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Headset, Shop, UserFilled } from '@element-plus/icons-vue'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import { getMyMerchant } from '@/api/merchant'
import { getMyKeeperApplication } from '@/api/keeper'
import { getMyCustomerServiceApplications } from '@/api/merchantCustomerService'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
const loading = ref(true)
const loadError = ref('')
const merchantStatus = ref(null)
const keeperStatus = ref(null)
const customerServiceApplications = ref([])

function merchantEntry(status) {
  if (status === 0) {
    return {
      title: '商家审核中',
      desc: '平台正在核验你的入驻资料，审核通过后即可发布服务。',
      to: '/merchants',
      cta: '查看进度',
      badge: { label: '待审核', tone: 'action' },
    }
  }
  if (status === 1) {
    return {
      title: '商家中心',
      desc: '管理门店信息、照护服务与门店订单。',
      to: '/merchant/dashboard',
      cta: '进入商家中心',
    }
  }
  if (status === 2) {
    return {
      title: '入驻申请被拒绝',
      desc: '可以补充资质资料后重新提交入驻申请。',
      to: '/merchants',
      cta: '重新提交',
      badge: { label: '已拒绝', tone: 'closed' },
    }
  }
  return {
    title: '申请成为商家',
    desc: '入驻平台，发布宠物寄养与照护服务。',
    to: '/merchants',
    cta: '去申请',
  }
}

function keeperEntry(status) {
  if (status === 0) {
    return {
      title: '照护师审核中',
      desc: '所属商户正在审核你的照护师申请。',
      to: '/keeper-apply',
      cta: '查看进度',
      badge: { label: '待审核', tone: 'action' },
    }
  }
  if (status === 1) {
    return {
      title: '照护师工作台',
      desc: '打卡、接单，记录宠物照护情况。',
      to: '/keeper-workflow',
      cta: '进入工作台',
      badge: { label: '在线', tone: 'active' },
    }
  }
  if (status === 3) {
    return {
      title: '照护师工作台',
      desc: '查看订单和考勤记录，离线期间仍可处理已有订单。',
      to: '/keeper-workflow',
      cta: '进入工作台',
      badge: { label: '离线', tone: 'closed' },
    }
  }
  if (status === 4) {
    return {
      title: '照护师工作台',
      desc: '查看正在照护的宠物，联系主人或更新动态。',
      to: '/keeper-workflow',
      cta: '进入工作台',
      badge: { label: '忙碌', tone: 'action' },
    }
  }
  if (status === 2) {
    return {
      title: '照护师申请被拒绝',
      desc: '可以补充资料后重新提交申请。',
      to: '/keeper-apply',
      cta: '重新提交',
      badge: { label: '已拒绝', tone: 'closed' },
    }
  }
  return {
    title: '申请成为照护师',
    desc: '加入商户，在门店为宠物提供寄养与日常照护。',
    to: '/keeper-apply',
    cta: '去申请',
  }
}

function customerServiceEntry(application) {
  if (!application) {
    return {
      title: '申请成为商家客服',
      desc: '选择要服务的商家，由商家负责人审核。',
      to: '/customer-service/apply',
      cta: '去申请',
    }
  }
  const statusMap = {
    pending: { label: '待审核', tone: 'action' },
    approved: { label: '已通过', tone: 'active' },
    rejected: { label: '已拒绝', tone: 'closed' },
    resigned: { label: '已退出', tone: 'closed' },
    terminated: { label: '已终止', tone: 'closed' },
  }
  const merchantName = application.merchant_name_wsh || `商家 #${application.merchant_id_wsh ?? '-'}`
  const status = application.status_wsh
  return {
    title: status === 'approved' ? '商家客服已开通' : '客服申请进度',
    desc: `服务商家：${merchantName}`,
    to: '/customer-service/apply',
    cta: '查看申请',
    badge: statusMap[status],
  }
}

function badgeClass(tone) {
  return {
    action: 'badge-warning',
    active: 'badge-success',
    closed: 'badge-secondary',
  }[tone] || 'badge-secondary'
}

const entries = computed(() => [
  {
    key: 'merchant',
    ...merchantEntry(merchantStatus.value === null ? null : Number(merchantStatus.value)),
    icon: Shop,
  },
  {
    key: 'keeper',
    ...keeperEntry(keeperStatus.value === null ? null : Number(keeperStatus.value)),
    icon: UserFilled,
  },
  {
    key: 'cs',
    ...customerServiceEntry(customerServiceApplications.value[0] || null),
    icon: Headset,
  },
])

async function loadMerchantStatus() {
  const response = await getMyMerchant()
  if (response.code !== 200) throw new Error(response.message || '商家状态加载失败')
  merchantStatus.value = response.data ? response.data.status_wsh : null
}

async function loadKeeperStatus() {
  const response = await getMyKeeperApplication()
  if (response.code !== 200) throw new Error(response.message || '照护师状态加载失败')
  keeperStatus.value = response.data ? response.data.status_wsh : null
}

async function loadCustomerServiceApplications() {
  const response = await getMyCustomerServiceApplications()
  if (response.code !== 200) throw new Error(response.message || '客服申请状态加载失败')
  customerServiceApplications.value = response.data || []
}

async function loadIdentity() {
  loading.value = true
  loadError.value = ''
  try {
    await Promise.all([
      loadMerchantStatus(),
      loadKeeperStatus(),
      loadCustomerServiceApplications(),
    ])
  } catch (error) {
    loadError.value = error?.response?.data?.message || error?.message || '身份状态加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(loadIdentity)
</script>

<style scoped>
.identity-page {
  width: 100%;
}

.identity-list {
  display: grid;
  gap: var(--space-4);
}

.identity-card {
  display: flex;
  align-items: center;
  gap: var(--space-4);
}

.identity-icon {
  display: grid;
  width: var(--space-10);
  height: var(--space-10);
  flex: 0 0 auto;
  place-items: center;
  color: var(--ref-brand-deep);
  background: var(--ref-cream);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  font-size: var(--text-lg);
}

.identity-copy {
  min-width: 0;
  flex: 1;
}

.identity-title {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
}

.identity-title h2 {
  color: var(--ref-ink);
  font-size: var(--text-base);
  line-height: var(--leading-tight);
}

.identity-copy p {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

@media (max-width: 640px) {
  .identity-card {
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .identity-copy {
    flex: 1 1 calc(100% - var(--space-10) - var(--space-4));
  }

  .identity-card > .btn {
    width: 100%;
  }
}
</style>
