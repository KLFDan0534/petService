<template>
  <div class="page-shell merchants-page">
    <PageHeader
      title="门店"
      description="查看门店资质、营业状态与服务信息，再决定是否预约。"
    />

    <div class="stat-grid merchants-stats" aria-label="门店概览">
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : merchants.length }}</p>
        <p class="stat-label">门店总数</p>
      </div>
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : openCount }}</p>
        <p class="stat-label">营业中</p>
      </div>
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : visible.length }}</p>
        <p class="stat-label">当前筛选结果</p>
      </div>
    </div>

    <div class="toolbar">
      <div class="toolbar__group filter-group">
        <label class="search-field">
          <span class="sr-only">搜索门店</span>
          <input
            v-model="keyword"
            type="search"
            placeholder="搜索门店名称、地址或描述"
            aria-label="搜索门店"
          >
        </label>
        <div class="filter-chips" role="group" aria-label="筛选方式">
          <button
            type="button"
            class="btn btn-sm"
            :class="{ 'is-selected': openOnly }"
            :aria-pressed="openOnly"
            @click="openOnly = !openOnly"
          >
            只看营业中
          </button>
        </div>
      </div>

      <div class="toolbar__group merchant-actions">
        <button type="button" class="btn btn-sm btn-outline" :disabled="openingMyMerchant" @click="openMyMerchant">
          {{ openingMyMerchant ? '查询中…' : '我的商家' }}
        </button>
      </div>
    </div>

    <section aria-labelledby="merchant-list-title">
      <div class="section-heading">
        <div>
          <h2 id="merchant-list-title">全部门店</h2>
          <p>支持按名称、地址或描述搜索，营业中的门店排在前面，同状态按距离由近到远。</p>
        </div>
      </div>

      <div v-if="loading" class="loading" role="status">
        <LoadingSpinner />
        <span>正在加载门店</span>
      </div>

      <EmptyState
        v-else-if="errorMsg"
        icon="!"
        title="门店加载失败"
        :description="errorMsg"
      >
        <button type="button" class="btn btn-primary" @click="loadMerchants">重试</button>
      </EmptyState>

      <template v-else-if="visible.length">
        <div class="merchant-grid">
          <article
            v-for="merchant in pagedMerchants"
            :key="merchant.id_wsh"
            class="card merchant-card"
            role="button"
            tabindex="0"
            :aria-label="`查看 ${merchant.name_wsh || '门店'} 详情`"
            @click="viewMerchant(merchant.id_wsh)"
            @keydown.enter.self="viewMerchant(merchant.id_wsh)"
            @keydown.space.self.prevent="viewMerchant(merchant.id_wsh)"
          >
            <div class="merchant-media">
              <MediaWithFallback
                :src="merchant.business_license_wsh"
                :alt="`${merchant.name_wsh || '门店'}的照片`"
                :placeholder="merchant.name_wsh"
              />
              <span
                :class="[
                  'badge',
                  Number(merchant.store_status_wsh) === 1 ? 'badge-success' : 'badge-secondary',
                  'store-badge',
                ]"
              >
                {{ getStatusLabel(MerchantStoreStatus, merchant.store_status_wsh) }}
              </span>
            </div>

            <div class="merchant-body">
              <div class="merchant-title-row">
                <h3>{{ merchant.name_wsh || merchant.username_wsh || '未命名门店' }}</h3>
                <span :class="['badge', getStatusBadge(MerchantStatus, merchant.status_wsh)]">
                  {{ getStatusLabel(MerchantStatus, merchant.status_wsh) }}
                </span>
              </div>

              <div class="merchant-meta">
                <span v-if="merchant.rating_wsh != null">★ {{ merchant.rating_wsh }} 分</span>
                <span v-if="merchant.distance_wsh">{{ formatDistanceKm(merchant.distance_wsh) }}</span>
                <span v-if="merchant.address_wsh" class="merchant-address">{{ merchant.address_wsh }}</span>
              </div>

              <p v-if="merchant.description_wsh" class="merchant-description">{{ merchant.description_wsh }}</p>

              <div v-if="(merchant.qualifications_wsh || []).length" class="qualification-tags">
                <span
                  v-for="qualification in merchant.qualifications_wsh"
                  :key="qualification.id_wsh"
                  class="badge"
                >
                  {{ qualification.status_wsh === 'approved' ? '已认证' : '资质待审' }}
                </span>
              </div>

              <div class="merchant-foot">
                <span>查看门店详情</span>
                <span aria-hidden="true">→</span>
              </div>
            </div>
          </article>
        </div>

        <PaginationBar
          :page="safePage"
          :page-size="pageSize"
          :total="visible.length"
          :show-page-size="false"
          label="门店列表分页"
          @update:page="page = $event"
        />
      </template>

      <EmptyState
        v-else
        icon="店"
        title="没有符合条件的门店"
        description="试试清空搜索词，或关闭“只看营业中”。"
      >
        <button type="button" class="btn btn-outline" @click="resetFilter">清空筛选</button>
      </EmptyState>
    </section>

  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAppStore } from '@/stores/app'
import { getMerchants, getMyMerchant } from '@/api/merchant'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { useServiceDistance, formatDistanceKm } from '@/composables/useServiceDistance'
import { haversineMeters } from '@/utils/geo'
import {
  MerchantStatus,
  MerchantStoreStatus,
  getStatusBadge,
  getStatusLabel,
} from '@/constants/statusMaps'

const PAGE_SIZE = 9

const router = useRouter()
const appStore = useAppStore()
const { locateUser } = useServiceDistance()

const merchants = ref([])
const loading = ref(true)
const errorMsg = ref('')
const keyword = ref('')
const openOnly = ref(false)
const page = ref(1)
const pageSize = PAGE_SIZE

const openingMyMerchant = ref(false)
let listRequestVersion = 0

const openCount = computed(() => merchants.value.filter(item => Number(item.store_status_wsh) === 1).length)

const filtered = computed(() => {
  let list = merchants.value
  const normalizedKeyword = keyword.value.trim().toLowerCase()
  if (normalizedKeyword) {
    list = list.filter((merchant) => {
      const haystack = [merchant.name_wsh, merchant.address_wsh, merchant.description_wsh]
        .filter(Boolean)
        .join(' ')
        .toLowerCase()
      return haystack.includes(normalizedKeyword)
    })
  }
  if (openOnly.value) list = list.filter(item => Number(item.store_status_wsh) === 1)
  return list
})

const visible = computed(() => {
  const isOpen = item => Number(item.store_status_wsh) === 1
  return [...filtered.value].sort((a, b) =>
    Number(isOpen(b)) - Number(isOpen(a))
    || (a.distance_wsh ?? Number.POSITIVE_INFINITY) - (b.distance_wsh ?? Number.POSITIVE_INFINITY))
})

const pageCount = computed(() => Math.max(1, Math.ceil(visible.value.length / pageSize)))
const safePage = computed(() => Math.min(Math.max(1, page.value), pageCount.value))
const pagedMerchants = computed(() => {
  const start = (safePage.value - 1) * pageSize
  return visible.value.slice(start, start + pageSize)
})

watch([keyword, openOnly], () => {
  page.value = 1
})

watch(pageCount, (count) => {
  if (page.value > count) page.value = count
})

onMounted(loadMerchants)

// 距离由前端按商家经纬度算，定位失败时仅失去距离排序，不影响列表
function withDistance(merchant, user) {
  if (merchant.latitude_wsh == null || merchant.longitude_wsh == null) return merchant
  const meters = haversineMeters(user.latitude_wsh, user.longitude_wsh, merchant.latitude_wsh, merchant.longitude_wsh)
  return { ...merchant, distance_wsh: meters / 1000 }
}

async function loadMerchants() {
  const version = ++listRequestVersion
  loading.value = true
  errorMsg.value = ''
  try {
    const [response, user] = await Promise.all([getMerchants(), locateUser()])
    if (version !== listRequestVersion) return
    if (response.code !== 200) {
      throw new Error(response.message || response.msg || '门店加载失败')
    }
    const list = Array.isArray(response.data) ? response.data : []
    merchants.value = user ? list.map(merchant => withDistance(merchant, user)) : list
  } catch (error) {
    if (version !== listRequestVersion) return
    errorMsg.value = error?.response?.data?.message || error?.message || '门店服务暂时无法连接'
  } finally {
    if (version === listRequestVersion) loading.value = false
  }
}

function resetFilter() {
  keyword.value = ''
  openOnly.value = false
  page.value = 1
}

async function openMyMerchant() {
  if (openingMyMerchant.value) return
  openingMyMerchant.value = true
  try {
    const response = await getMyMerchant()
    if (response.code === 200 && response.data?.id_wsh) {
      router.push(`/merchants/${response.data.id_wsh}`)
      return
    }
    appStore.addToast(response.message || '您还没有注册商家', 'info')
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '商家信息查询失败', 'error')
  } finally {
    openingMyMerchant.value = false
  }
}

function viewMerchant(id) {
  if (id == null) return
  router.push(`/merchants/${id}`)
}
</script>

<style scoped>
.merchants-page {
  padding: var(--space-4) 0 var(--space-12);
}

.merchants-stats {
  margin-bottom: var(--space-6);
}

.filter-group {
  flex: 1 1 520px;
}

.search-field {
  min-width: 220px;
  flex: 1 1 260px;
  max-width: 380px;
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.btn.is-selected {
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border-color: var(--ref-brand);
}

.merchant-actions {
  justify-content: flex-end;
}

.section-heading {
  margin-bottom: var(--space-4);
}

.section-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 700;
}

.section-heading p {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.merchant-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-4);
}

.merchant-card {
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  box-shadow: none;
  transition: border-color var(--transition-fast);
}

.merchant-card:hover,
.merchant-card:focus-visible {
  border-color: color-mix(in srgb, var(--ref-brand) 45%, var(--ref-line));
}

.merchant-media {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  background: var(--ref-sand);
}

.merchant-media :deep(.media-image),
.merchant-media :deep(.media-placeholder) {
  width: 100%;
  height: 100%;
}

.merchant-media :deep(.media-image) {
  object-fit: cover;
}

.store-badge {
  position: absolute;
  top: var(--space-3);
  left: var(--space-3);
}

.merchant-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  padding: var(--space-4);
}

.merchant-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
}

.merchant-title-row h3 {
  min-width: 0;
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 700;
  line-height: var(--leading-tight);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.merchant-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2) var(--space-3);
  margin-top: var(--space-3);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.merchant-address {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.merchant-description {
  display: -webkit-box;
  margin-top: var(--space-3);
  overflow: hidden;
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.qualification-tags {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-3);
}

.merchant-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  margin-top: auto;
  padding-top: var(--space-4);
  color: var(--ref-brand-deep);
  font-size: var(--text-xs);
  font-weight: 600;
}

@media (max-width: 900px) {
  .merchant-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .merchant-grid {
    grid-template-columns: 1fr;
  }

  .merchant-actions {
    justify-content: flex-start;
  }
}
</style>
