<template>
  <div class="services-page section-stack">
    <PageHeader
      title="预约服务"
      description="比较服务内容与价格，选择可预约时段。"
    >
      <router-link to="/merchants" class="header-link">按门店浏览</router-link>
    </PageHeader>

    <BannerCarousel v-if="banners.length" :banners="banners" />

    <section class="service-filters" aria-label="筛选预约服务">
      <div class="filter-toolbar">
        <label class="search-field">
          <AppIcon aria-hidden="true"><Search /></AppIcon>
          <span class="sr-only">搜索服务名称或内容</span>
          <input
            v-model.trim="searchQuery"
            type="search"
            placeholder="搜索服务名称或内容"
            autocomplete="off"
            :disabled="loading"
            @input="scheduleSearch"
          >
          <button
            v-if="searchQuery"
            type="button"
            aria-label="清除搜索"
            :disabled="loading"
            @click="clearSearch"
          >
            <AppIcon aria-hidden="true"><Close /></AppIcon>
          </button>
        </label>

        <div class="sort-switch" role="group" aria-label="排序方式">
          <button
            v-for="option in SORT_OPTIONS"
            :key="option.key"
            type="button"
            class="sort-link"
            :class="{ 'is-active': sortMode === option.key }"
            :aria-pressed="sortMode === option.key"
            :disabled="loading"
            @click="setSortMode(option.key)"
          >
            {{ option.label }}
          </button>
        </div>

        <button
          v-if="hasFilters"
          type="button"
          class="filter-reset"
          :disabled="loading"
          @click="resetFilters"
        >
          重置筛选
        </button>
      </div>

      <div class="category-row">
        <span class="category-row__label">服务分类</span>
        <div class="category-filter" role="group" aria-label="服务分类">
          <button
            type="button"
            class="category-link"
            :class="{ 'is-active': selectedCategoryId == null }"
            :aria-pressed="selectedCategoryId == null"
            :disabled="loading"
            @click="selectCategory(null)"
          >
            全部
          </button>
          <button
            v-for="category in categories"
            :key="category.id_wsh"
            type="button"
            class="category-link"
            :class="{ 'is-active': selectedCategoryId === category.id_wsh }"
            :aria-pressed="selectedCategoryId === category.id_wsh"
            :disabled="loading"
            @click="selectCategory(category.id_wsh)"
          >
            {{ category.name_wsh }}
          </button>
        </div>
      </div>
    </section>

    <section class="service-results" aria-labelledby="service-results-title">
      <div class="toolbar service-results-bar">
        <div>
          <h2 id="service-results-title">{{ selectedCategoryLabel || '全部照护方案' }}</h2>
          <p aria-live="polite">{{ summaryText }}</p>
        </div>
      </div>

      <LoadingSpinner v-if="loading && !services.length" text="正在加载服务…" />

      <EmptyState
        v-else-if="loadError && !services.length"
        icon="!"
        title="服务列表加载失败"
        :description="loadError"
      >
        <button class="btn btn-primary" type="button" @click="loadServices">重新加载</button>
      </EmptyState>

      <template v-else>
        <ServiceGrid :services="services" :loading="loading" />
        <PaginationBar
          :page="currentPage"
          :page-size="pageSize"
          :total="total"
          :page-sizes="[12, 24, 48]"
          :loading="loading"
          label="服务列表分页"
          @update:page="changePage"
          @update:page-size="changePageSize"
        />
      </template>
    </section>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Close, Search } from '@element-plus/icons-vue'
import { getActiveNotices } from '@/api/notice'
import { getPublicServices } from '@/api/service'
import { getMerchants } from '@/api/merchant'
import { useAppStore } from '@/stores/app'
import { useCategoryStore } from '@/stores/category'
import AppIcon from '@/components/common/AppIcon.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import BannerCarousel from '@/components/dashboard/BannerCarousel.vue'
import ServiceGrid from '@/components/dashboard/ServiceGrid.vue'
import { useServiceDistance } from '@/composables/useServiceDistance'

const SORT_OPTIONS = [
  { key: 'default', label: '综合优先' },
  { key: 'nearby', label: '附近优先' },
]

const appStore = useAppStore()
const categoryStore = useCategoryStore()
const route = useRoute()
const { attachDistances, locateUser } = useServiceDistance()

const services = ref([])
const banners = ref([])
const total = ref(0)
const loading = ref(true)
const loadError = ref('')
const searchQuery = ref('')
const selectedCategoryId = ref(null)
const sortMode = ref('default')
const currentPage = ref(1)
const pageSize = ref(12)

let requestSequence = 0
let searchTimer = null

const categories = computed(() => [...categoryStore.categories].sort((a, b) => {
  const orderDiff = Number(a.sort_order_wsh || 0) - Number(b.sort_order_wsh || 0)
  return orderDiff || Number(a.id_wsh || 0) - Number(b.id_wsh || 0)
}))

const selectedCategoryLabel = computed(() => (
  categories.value.find(category => category.id_wsh === selectedCategoryId.value)?.name_wsh || ''
))

const hasFilters = computed(() => (
  Boolean(searchQuery.value)
  || selectedCategoryId.value != null
  || sortMode.value !== 'default'
))

const summaryText = computed(() => {
  if (loading.value) return '正在加载服务…'
  if (loadError.value) return loadError.value
  if (!total.value) return '没有符合条件的服务'
  const start = (currentPage.value - 1) * pageSize.value + 1
  const end = Math.min(currentPage.value * pageSize.value, total.value)
  return `共 ${total.value} 套方案，当前显示第 ${start}–${end} 套`
})

function normalizeList(data) {
  if (Array.isArray(data)) return data
  if (Array.isArray(data?.items_wsh)) return data.items_wsh
  if (Array.isArray(data?.list_wsh)) return data.list_wsh
  if (Array.isArray(data?.list)) return data.list
  return []
}

function errorMessage(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback
}

async function loadServices() {
  const requestId = ++requestSequence
  loading.value = true
  loadError.value = ''
  services.value = []
  total.value = 0

  try {
    const params = {
      page_wsh: currentPage.value,
      size_wsh: pageSize.value,
      sort_wsh: sortMode.value === 'nearby' ? 'distance_asc' : 'default',
    }
    if (searchQuery.value) params.keyword_wsh = searchQuery.value
    if (selectedCategoryId.value != null) params.category_id_wsh = selectedCategoryId.value

    if (sortMode.value === 'nearby') {
      const location = await locateUser()
      if (requestId !== requestSequence) return
      if (!location) {
        sortMode.value = 'default'
        appStore.addToast('定位失败，已切换为综合优先')
        await loadServices()
        return
      }
      params.latitude_wsh = location.latitude_wsh
      params.longitude_wsh = location.longitude_wsh
    }

    const [serviceResult, merchantResult] = await Promise.allSettled([
      getPublicServices(params),
      getMerchants(),
    ])
    if (requestId !== requestSequence) return

    if (serviceResult.status !== 'fulfilled') {
      throw serviceResult.reason
    }
    const response = serviceResult.value
    if (response?.code !== 200) {
      throw new Error(response?.message || '预约服务加载失败')
    }

    const payload = response.data || {}
    const list = normalizeList(payload)
    services.value = list
    total.value = Number(payload.total_wsh ?? list.length) || 0

    const merchantList = merchantResult.status === 'fulfilled' && merchantResult.value?.code === 200
      ? normalizeList(merchantResult.value.data)
      : []
    if (list.length) void attachDistances(list, merchantList)
  } catch (error) {
    if (requestId !== requestSequence) return
    services.value = []
    total.value = 0
    loadError.value = errorMessage(error, '预约服务加载失败，请稍后重试')
  } finally {
    if (requestId === requestSequence) loading.value = false
  }
}

function setSortMode(mode) {
  if (mode === sortMode.value || loading.value) return
  sortMode.value = mode
  currentPage.value = 1
  void loadServices()
}

function selectCategory(categoryId) {
  if (categoryId === selectedCategoryId.value || loading.value) return
  selectedCategoryId.value = categoryId
  currentPage.value = 1
  void loadServices()
}

function scheduleSearch() {
  if (searchTimer) window.clearTimeout(searchTimer)
  searchTimer = window.setTimeout(() => {
    if (loading.value) return
    currentPage.value = 1
    void loadServices()
  }, 300)
}

function clearSearch() {
  if (searchTimer) window.clearTimeout(searchTimer)
  searchQuery.value = ''
  currentPage.value = 1
  void loadServices()
}

function resetFilters() {
  if (searchTimer) window.clearTimeout(searchTimer)
  searchQuery.value = ''
  selectedCategoryId.value = null
  sortMode.value = 'default'
  currentPage.value = 1
  void loadServices()
}

function changePage(page) {
  if (page === currentPage.value || loading.value) return
  currentPage.value = page
  void loadServices()
}

function changePageSize(size) {
  if (size === pageSize.value || loading.value) return
  pageSize.value = size
  currentPage.value = 1
  void loadServices()
}

async function loadBanners() {
  try {
    const response = await getActiveNotices({ type: 'banner' })
    if (response.code === 200) banners.value = normalizeList(response.data)
  } catch {
    banners.value = []
  }
}

function queryValue(value) {
  const raw = Array.isArray(value) ? value[0] : value
  return typeof raw === 'string' ? raw.trim() : ''
}

// 首页的分类色块与搜索框会带 ?category= / ?keyword= 跳进来，这里把查询参数落成筛选状态
function applyRouteQuery(query) {
  const keyword = queryValue(query?.keyword)
  const rawCategory = queryValue(query?.category)
  const parsedCategory = rawCategory === '' ? NaN : Number(rawCategory)
  const nextCategory = Number.isFinite(parsedCategory) ? parsedCategory : null
  const nextSort = queryValue(query?.sort) === 'nearby' ? 'nearby' : 'default'
  const changed = keyword !== searchQuery.value
    || nextCategory !== selectedCategoryId.value
    || nextSort !== sortMode.value
  searchQuery.value = keyword
  selectedCategoryId.value = nextCategory
  sortMode.value = nextSort
  return changed
}

onMounted(() => {
  applyRouteQuery(route.query)
  void Promise.all([
    categoryStore.loadCategories(),
    loadBanners(),
    loadServices(),
  ])
})

watch(() => route.query, (query) => {
  if (searchTimer) window.clearTimeout(searchTimer)
  if (!applyRouteQuery(query)) return
  currentPage.value = 1
  void loadServices()
})

onBeforeUnmount(() => {
  if (searchTimer) window.clearTimeout(searchTimer)
  requestSequence += 1
})
</script>

<style scoped>
.services-page {
  width: 100%;
  min-width: 0;
}

.services-page :deep(.page-header) {
  margin-bottom: 0;
}

.header-link {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  font-weight: 500;
  text-decoration: none;
}

.header-link:hover {
  color: var(--ref-brand-deep);
  text-decoration: underline;
}

.service-filters {
  display: grid;
  gap: var(--space-4);
  padding-block: var(--space-4);
  border-block: 1px solid var(--ref-line);
}

.filter-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-4);
}

.search-field {
  position: relative;
  display: flex;
  width: min(100%, 320px);
  align-items: center;
}

.search-field > :first-child {
  position: absolute;
  left: var(--space-3);
  color: var(--ref-muted);
  pointer-events: none;
}

.search-field input {
  width: 100%;
  padding-inline: var(--space-10) var(--space-10);
  background: var(--ref-surface);
  border-color: var(--ref-line);
  border-radius: var(--radius-control);
}

.search-field button {
  position: absolute;
  right: var(--space-2);
  display: grid;
  width: var(--control-height-xs);
  height: var(--control-height-xs);
  place-items: center;
  color: var(--ref-muted);
  background: transparent;
  border: 0;
  border-radius: var(--radius-inline);
}

.search-field button:hover:not(:disabled) {
  color: var(--ref-ink);
  background: var(--ref-cream);
}

.sort-switch {
  display: inline-flex;
  align-items: center;
  gap: var(--space-4);
}

.sort-link {
  height: var(--control-height-xs);
  padding: 0 0 var(--space-1);
  color: var(--ref-muted);
  background: transparent;
  border: 0;
  border-bottom: 1px solid transparent;
  font-size: var(--text-sm);
  font-weight: 500;
  white-space: nowrap;
}

.sort-link:hover:not(:disabled) {
  color: var(--ref-ink);
}

.sort-link.is-active {
  color: var(--ref-ink);
  border-bottom-color: var(--ref-brand);
  font-weight: 600;
}

.sort-link:disabled,
.filter-reset:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.filter-reset {
  margin-left: auto;
  padding: 0;
  color: var(--ref-muted);
  background: transparent;
  border: 0;
  font-size: var(--text-xs);
  font-weight: 500;
  white-space: nowrap;
}

.filter-reset:hover:not(:disabled) {
  color: var(--ref-brand-deep);
  text-decoration: underline;
}

.category-row {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  align-items: start;
  gap: var(--space-4);
}

.category-row__label {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  white-space: nowrap;
}

.category-filter {
  display: flex;
  flex-wrap: wrap;
  column-gap: var(--space-4);
  row-gap: var(--space-1);
}

.category-link {
  height: var(--control-height-xs);
  padding: 0 0 var(--space-1);
  color: var(--ref-muted);
  background: transparent;
  border: 0;
  border-bottom: 1px solid transparent;
  font-size: var(--text-sm);
  font-weight: 500;
  white-space: nowrap;
}

.category-link:hover:not(:disabled) {
  color: var(--ref-ink);
}

.category-link.is-active {
  color: var(--ref-ink);
  border-bottom-color: var(--ref-brand);
  font-weight: 600;
}

.category-link:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.service-results-bar {
  align-items: flex-end;
  margin-bottom: var(--space-4);
}

.service-results-bar h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 600;
  line-height: var(--leading-tight);
}

.service-results-bar p {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

@media (max-width: 720px) {
  .search-field {
    width: 100%;
  }

  .filter-toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .sort-switch {
    justify-content: center;
  }

  .filter-reset {
    margin-left: 0;
  }

  .category-row {
    grid-template-columns: 1fr;
  }
}
</style>