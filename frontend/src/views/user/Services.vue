<template>
  <div class="services-page">
    <!-- 顶部横幅：标题 + 搜索 + 主插画（页面里的广告位已移除） -->
    <div class="overflow-hidden border-b-2 border-outline bg-sun">
      <div class="mx-auto grid max-w-page px-gutter md:grid-cols-[minmax(0,1fr)_minmax(0,1.1fr)] md:gap-6">
        <div class="flex flex-col justify-center gap-5 pt-8 md:py-10">
          <h1 class="font-cute text-title text-on-tint">今天想给它约点什么？</h1>
          <SearchBox :value="searchQuery" @search="onSearch" />
        </div>
        <img
          :src="ART.hero"
          alt="柯基、布偶猫、金毛、仓鼠和鹦鹉挤成一排看着你"
          class="aspect-[2/1] w-full self-end object-cover object-bottom"
        >
      </div>
    </div>

    <main class="mx-auto max-w-page px-gutter pb-20">
      <section
        aria-label="筛选预约服务"
        class="sticky top-0 z-sticky -mx-gutter flex flex-col border-b-2 border-outline bg-page px-gutter lg:mx-0 lg:flex-row lg:items-center lg:justify-between lg:gap-6 lg:px-0"
      >
        <!-- 分类色块标签：只显示一级分类，选中有子类的分类后再展开子分类 -->
        <div class="flex min-w-0 flex-col gap-1 py-2.5">
          <div
            role="group"
            aria-label="服务分类"
            class="category-chips -mx-4 flex min-w-0 gap-1.5 overflow-x-auto px-4 md:mx-0 md:px-1"
          >
            <button
              type="button"
              :aria-pressed="selectedCategoryId == null"
              :class="[
                'wobble-sm flex h-control shrink-0 items-center gap-1.5 whitespace-nowrap border-2 px-3 transition-colors duration-150 ease-out',
                selectedCategoryId == null
                  ? 'border-outline bg-surface font-bold text-ink'
                  : 'border-transparent text-ink-2 hover:bg-sunken hover:text-ink',
              ]"
              :disabled="loading"
              @click="selectCategory(null)"
            >
              <Paw class-name="size-5" />全部
            </button>
            <button
              v-for="category in primaryCategories"
              :key="category.id_wsh"
              type="button"
              :aria-pressed="selectedPrimaryCategory?.id_wsh === category.id_wsh"
              :class="[
                'wobble-sm flex h-control shrink-0 items-center gap-1.5 whitespace-nowrap border-2 px-3 transition-colors duration-150 ease-out',
                selectedPrimaryCategory?.id_wsh === category.id_wsh
                  ? `border-outline font-bold text-on-tint ${KIND_TINT[kindOf(category.code_wsh)]}`
                  : 'border-transparent text-ink-2 hover:bg-sunken hover:text-ink',
              ]"
              :disabled="loading"
              @click="selectCategory(category.id_wsh)"
            >
              <KindIcon :kind="kindOf(category.code_wsh)" />
              {{ category.name_wsh }}
            </button>
          </div>

          <div
            v-if="subCategories.length"
            role="group"
            aria-label="细分分类"
            class="category-chips -mx-4 flex min-w-0 gap-1.5 overflow-x-auto px-4 pb-0.5 md:mx-0 md:px-1"
          >
            <button
              v-for="sub in subCategories"
              :key="sub.id_wsh"
              type="button"
              :aria-pressed="selectedCategoryId === sub.id_wsh"
              :class="[
                'wobble-sm flex h-control-sm shrink-0 items-center gap-1.5 whitespace-nowrap border-2 px-3 text-note transition-colors duration-150 ease-out',
                selectedCategoryId === sub.id_wsh
                  ? `border-outline font-bold text-on-tint ${KIND_TINT[kindOf(sub.code_wsh)]}`
                  : 'border-line bg-surface text-ink-2 hover:border-outline hover:text-ink',
              ]"
              :disabled="loading"
              @click="selectCategory(sub.id_wsh)"
            >
              {{ sub.name_wsh }}
            </button>
          </div>
        </div>

        <!-- 排序：下划线标签 -->
        <div
          role="group"
          aria-label="排序方式"
          class="flex shrink-0 items-center gap-1 border-t-2 border-line py-1 lg:border-t-0"
        >
          <button
            v-for="option in SORT_OPTIONS"
            :key="option.key"
            type="button"
            :aria-pressed="sortMode === option.key"
            :class="[
              'h-control whitespace-nowrap px-2 underline-offset-8 transition-colors duration-150 ease-out',
              sortMode === option.key
                ? 'font-bold text-ink underline decoration-action decoration-[3px]'
                : 'text-ink-2 hover:text-ink',
            ]"
            :disabled="loading"
            @click="setSortMode(option.key)"
          >
            {{ option.label }}
          </button>
        </div>
      </section>

      <section ref="resultsRef" aria-labelledby="results-title">
        <div class="flex min-h-16 flex-wrap items-center gap-x-3 gap-y-1 py-4">
          <h2 id="results-title" class="font-cute text-section">
            {{ selectedCategoryLabel || '全部服务' }}
          </h2>
          <p aria-live="polite" class="tabular-nums text-ink-2">{{ summaryText }}</p>
          <button
            v-if="hasFilters"
            type="button"
            class="ml-auto py-1 underline decoration-2 underline-offset-4"
            :disabled="loading"
            @click="resetFilters"
          >
            重置筛选
          </button>
        </div>

        <!-- 加载失败 -->
        <StatePanel v-if="loadError && !services.length" art="error" title="哎呀，线被它叼走了">
          <template #action>
            <Button @click="loadServices">重新加载</Button>
          </template>
          服务列表没有加载出来。{{ loadError }}
        </StatePanel>

        <!-- 首次加载：小爪印 + 骨架屏 -->
        <template v-else-if="loading && !services.length">
          <div class="mb-6">
            <PawTrail label="小伙伴们正在跑过来" />
          </div>
          <div aria-hidden="true" :class="LIST_GRID">
            <div
              v-for="(tint, index) in SKELETON_TINTS"
              :key="index"
              class="grid grid-cols-[112px_minmax(0,1fr)] gap-4 sm:block"
            >
              <div :class="`wobble grid aspect-square place-items-center text-on-tint/25 sm:aspect-[3/2] ${tint}`">
                <Paw class-name="size-12" />
              </div>
              <div class="space-y-3 sm:pt-5">
                <div class="h-5 w-3/5 rounded-full bg-sunken" />
                <div class="h-4 w-11/12 rounded-full bg-sunken" />
                <div class="h-4 w-2/5 rounded-full bg-sunken" />
              </div>
            </div>
          </div>
        </template>

        <!-- 空结果 -->
        <StatePanel v-else-if="!services.length" art="empty" title="箱子里没有找到">
          <template #action>
            <Button v-if="hasFilters" variant="secondary" @click="resetFilters">看看全部服务</Button>
          </template>
          {{ hasFilters ? '没有匹配的服务。换个关键词，或者选别的分类试试。' : '现在还没有可以预约的服务。' }}
        </StatePanel>

        <template v-else>
          <ul
            :aria-busy="loading"
            :class="[
              LIST_GRID,
              'transition-opacity duration-150 ease-out motion-reduce:transition-none',
              loading ? 'opacity-45' : '',
            ]"
          >
            <ServiceCard
              v-for="service in services"
              :key="service.id_wsh"
              :service="service"
              :categories="categories"
              :distance="service.distance_m_wsh"
              :can-favorite="session.signedIn"
            />
          </ul>
          <Pagination
            label="服务列表分页"
            :page="currentPage"
            :page-size="pageSize"
            :page-sizes="PAGE_SIZES"
            :total="total"
            :loading="loading"
            @page="changePage"
            @page-size="changePageSize"
          />
        </template>
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getMerchants } from '@/api/merchant'
import { getPublicServices } from '@/api/service'
import { useServiceDistance } from '@/composables/useServiceDistance'
import { useAppStore } from '@/stores/app'
import { useCategoryStore } from '@/stores/category'
import { ART } from '@/petcare/art'
import { KIND_TINT, kindOf } from '@/petcare/lib/kind'
import { normalizeList, readTotal } from '@/petcare/lib/list'
import { useSession } from '@/petcare/lib/session'
import Button from '@/petcare/ui/Button.vue'
import KindIcon from '@/petcare/ui/KindIcon.vue'
import Pagination from '@/petcare/ui/Pagination.vue'
import Paw from '@/petcare/ui/Paw.vue'
import PawTrail from '@/petcare/ui/PawTrail.vue'
import SearchBox from '@/petcare/ui/SearchBox.vue'
import ServiceCard from '@/petcare/ui/ServiceCard.vue'
import StatePanel from '@/petcare/ui/StatePanel.vue'

const SORT_OPTIONS = [
  { key: 'default', label: '综合优先' },
  { key: 'nearby', label: '附近优先' },
]
const PAGE_SIZES = [12, 24, 48]
const LIST_GRID = 'grid gap-x-7 gap-y-9 sm:grid-cols-2 sm:gap-y-12 lg:grid-cols-3'
const SKELETON_TINTS = ['bg-sun', 'bg-blush', 'bg-sky', 'bg-leaf', 'bg-clay', 'bg-sun']

const appStore = useAppStore()
const categoryStore = useCategoryStore()
const route = useRoute()
const router = useRouter()
const session = useSession()
const { attachDistances, locateUser } = useServiceDistance()

const services = ref([])
const total = ref(0)
const loading = ref(true)
const locating = ref(false)
const loadError = ref('')
const searchQuery = ref('')
const selectedCategoryId = ref(null)
const sortMode = ref('default')
const currentPage = ref(1)
const pageSize = ref(12)
const resultsRef = ref(null)

let requestSequence = 0

const categories = computed(() => [...categoryStore.categories].sort((a, b) => {
  const orderDiff = Number(a.sort_order_wsh || 0) - Number(b.sort_order_wsh || 0)
  return orderDiff || Number(a.id_wsh || 0) - Number(b.id_wsh || 0)
}))

// 一级分类：主标签只显示这些，避免 17 个分类挤成一条长横滑
const primaryCategories = computed(() => categories.value.filter(category => !category.parent_id_wsh))

// 当前选中分类所属的一级分类：选中子分类时也要高亮对应父分类并展开子分类行
const selectedPrimaryCategory = computed(() => {
  if (selectedCategoryId.value == null) return null
  const selected = categories.value.find(category => category.id_wsh === selectedCategoryId.value)
  if (!selected) return null
  if (!selected.parent_id_wsh) return selected
  return categories.value.find(category => category.id_wsh === selected.parent_id_wsh) || null
})

const subCategories = computed(() => {
  const primary = selectedPrimaryCategory.value
  if (!primary) return []
  return categories.value.filter(category => category.parent_id_wsh === primary.id_wsh)
})

const selectedCategoryLabel = computed(() => (
  categories.value.find(category => category.id_wsh === selectedCategoryId.value)?.name_wsh || ''
))

const hasFilters = computed(() => (
  Boolean(searchQuery.value)
  || selectedCategoryId.value != null
  || sortMode.value !== 'default'
))

// 列表头部的计数：定位中 / 加载中 / 出错 / 空结果 都各有说法
const summaryText = computed(() => {
  if (locating.value) return '正在看你在哪儿…'
  if (loading.value) return '正在找…'
  if (loadError.value) return ''
  if (!total.value) return '没有符合条件的服务'
  const start = (currentPage.value - 1) * pageSize.value + 1
  return `共 ${total.value} 项，当前第 ${start}–${Math.min(start + pageSize.value - 1, total.value)} 项`
})

function errorMessage(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback
}

async function loadServices() {
  const requestId = ++requestSequence
  loading.value = true
  locating.value = false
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
      locating.value = true
      const location = await locateUser()
      if (requestId !== requestSequence) return
      locating.value = false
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
    const count = readTotal(payload, list.length)
    // 数据变少导致当前页越界：退回最后一页重新取，避免停在空页
    const lastPage = Math.max(1, Math.ceil(count / pageSize.value))
    if (currentPage.value > lastPage) {
      currentPage.value = lastPage
      void loadServices()
      return
    }
    services.value = list
    total.value = count

    const merchantList = merchantResult.status === 'fulfilled' && merchantResult.value?.code === 200
      ? normalizeList(merchantResult.value.data)
      : []
    if (list.length) {
      // 距离是原地写进每个服务的，算完再换一次数组引用，卡片上的距离才会刷新
      void attachDistances(list, merchantList).then(() => {
        if (requestId === requestSequence) services.value = [...services.value]
      })
    }
  } catch (error) {
    if (requestId !== requestSequence) return
    services.value = []
    total.value = 0
    loadError.value = errorMessage(error, '预约服务加载失败，请稍后重试')
  } finally {
    if (requestId === requestSequence) {
      loading.value = false
      locating.value = false
    }
  }
}

function setSortMode(mode) {
  if (mode === sortMode.value || loading.value) return
  sortMode.value = mode
  currentPage.value = 1
  syncUrl()
  void loadServices()
}

function selectCategory(categoryId) {
  if (categoryId === selectedCategoryId.value || loading.value) return
  selectedCategoryId.value = categoryId
  currentPage.value = 1
  syncUrl()
  void loadServices()
}

// 搜索框自带 300ms 防抖，这里直接落筛选条件
function onSearch(keyword) {
  if (keyword === searchQuery.value) return
  searchQuery.value = keyword
  currentPage.value = 1
  syncUrl()
  void loadServices()
}

function resetFilters() {
  searchQuery.value = ''
  selectedCategoryId.value = null
  sortMode.value = 'default'
  currentPage.value = 1
  syncUrl()
  void loadServices()
}

function changePage(page) {
  if (page === currentPage.value || loading.value) return
  currentPage.value = page
  void loadServices()
  // 翻页后结果区如果已经滚出视口，拉回到结果标题下方
  const top = resultsRef.value?.getBoundingClientRect().top ?? 0
  if (top < 0) window.scrollTo({ top: window.scrollY + top - 72 })
}

function changePageSize(size) {
  if (size === pageSize.value || loading.value) return
  pageSize.value = size
  currentPage.value = 1
  void loadServices()
}

function queryValue(value) {
  const raw = Array.isArray(value) ? value[0] : value
  return typeof raw === 'string' ? raw.trim() : ''
}

// 查询条件写进地址栏，刷新或从详情返回时不丢；地址栏已经是这组条件就不动
function syncUrl() {
  const next = {}
  if (searchQuery.value) next.keyword = searchQuery.value
  if (selectedCategoryId.value != null) next.category = String(selectedCategoryId.value)
  if (sortMode.value !== 'default') next.sort = sortMode.value
  const same = (next.keyword || '') === queryValue(route.query.keyword)
    && (next.category || '') === queryValue(route.query.category)
    && (next.sort || '') === queryValue(route.query.sort)
  if (same) return
  router.replace({ path: '/services', query: next }).catch(() => {})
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
    loadServices(),
  ])
})

watch(() => route.query, (query) => {
  if (!applyRouteQuery(query)) return
  currentPage.value = 1
  void loadServices()
})

onBeforeUnmount(() => {
  requestSequence += 1
})

defineExpose({ loadServices })
</script>

<style scoped>
.services-page {
  width: 100%;
  min-width: 0;
}

/* 分类标签横向滑动时隐藏滚动条 */
.category-chips {
  scrollbar-width: none;
}

.category-chips::-webkit-scrollbar {
  display: none;
}
</style>
