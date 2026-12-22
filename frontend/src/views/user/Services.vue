<template>
  <div class="svc-page">
    <div class="svc-shell">
      <nav class="s-crumb" aria-label="面包屑">
        <router-link to="/dashboard" class="s-crumb-link">首页</router-link>
        <span class="s-crumb-sep" aria-hidden="true">›</span>
        <span class="s-crumb-here">全部服务</span>
      </nav>

      <header class="s-intro" :class="{ 'has-banner': banners.length }">
        <div class="s-intro-copy">
          <div class="s-eyebrow" aria-hidden="true">
            <span class="s-eyebrow-line" />
            <span>服务</span>
          </div>
          <h1 class="s-title">为你的爱宠，找到合适的照护服务</h1>
          <p class="s-sub">从日常洗护、遛宠陪伴到寄养与行为训练，按分类浏览门店在售方案，价格与档期实时同步，选定后可直接进入预约。</p>
          <dl class="s-stats" aria-label="服务概览">
            <div>
              <dd>{{ loading ? '--' : services.length }}</dd>
              <dt>可预约方案</dt>
            </div>
            <div class="s-stat-bordered">
              <dd>{{ loading ? '--' : categories.length }}</dd>
              <dt>服务分类</dt>
            </div>
            <div class="s-stat-bordered">
              <dd>{{ loading ? '--' : merchantCount }}</dd>
              <dt>覆盖门店</dt>
            </div>
          </dl>
        </div>

        <BannerCarousel v-if="banners.length" class="s-banner" :banners="banners" />
      </header>

      <section class="s-catalogue" aria-labelledby="catalogue-title">
        <div class="s-catalogue-bar">
          <header class="s-cat-head">
            <div class="s-eyebrow" aria-hidden="true">
              <span class="s-eyebrow-line" />
              <span>服务目录</span>
            </div>
            <h2 id="catalogue-title" class="s-cat-title">按分类浏览</h2>
            <p class="s-cat-note">搜索或选择分类，下方方案实时更新</p>
          </header>

          <!-- 搜索框：和下面的分类按钮一起生效，两个条件都要满足才显示 -->
          <div class="s-toolbar" role="search" aria-label="筛选预约服务">
            <div class="s-search">
              <AppIcon class="s-search-icon" aria-hidden="true"><Search /></AppIcon>
              <input
                v-model.trim="searchQuery"
                type="search"
                placeholder="搜索服务名称或内容"
                aria-label="搜索服务"
                autocomplete="off"
              >
              <button v-if="searchQuery" type="button" class="s-clear" aria-label="清除搜索" @click="searchQuery = ''">✕</button>
            </div>

            <!-- 排序方式：默认「综合优先」；点「附近优先」会按当前位置的距离从近到远排 -->
            <div class="s-sort-group" role="group" aria-label="排序方式">
              <button
                type="button"
                class="s-chip"
                :class="{ active: sortMode === 'default' }"
                :aria-pressed="sortMode === 'default'"
                @click="setSortMode('default')"
              >
                综合优先
              </button>
              <button
                type="button"
                class="s-chip"
                :class="{ active: sortMode === 'nearby' }"
                :aria-pressed="sortMode === 'nearby'"
                @click="setSortMode('nearby')"
              >
                附近优先
              </button>
            </div>
          </div>
        </div>

        <!-- 分类按钮：分类是从服务列表里整理出来的，不是另外请求的
             「全部」用空字符串表示不筛选，点其他按钮就把分类名记下来，列表跟着变 -->
        <div class="s-rail" role="group" aria-label="服务分类">
          <button
            type="button"
            class="s-chip"
            :class="{ active: selectedCategory === '' }"
            @click="selectedCategory = ''"
          >
            全部 <span class="s-chip-count">{{ loading ? '--' : services.length }}</span>
          </button>
          <button
            v-for="category in categories"
            :key="category"
            type="button"
            class="s-chip"
            :class="{ active: selectedCategory === category }"
            @click="selectedCategory = category"
          >
            {{ category }} <span class="s-chip-count">{{ categoryCounts[category] ?? 0 }}</span>
          </button>
        </div>

        <div class="s-results-head">
          <div>
            <h2 id="service-results-title" class="s-cat-title">
              {{ selectedCategory || '全部照护方案' }}
            </h2>
            <p class="s-results-note" aria-live="polite">
              {{ loading ? '正在加载方案' : `共 ${filteredServices.length} 套方案 · 价格与档期实时同步门店` }}
            </p>
          </div>
        </div>

        <!-- 卡片列表：这里只给筛好的结果，卡片组件自己不做筛选 -->
        <ServiceGrid :services="filteredServices" :loading="loading" />
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { getActiveNotices } from '@/api/notice'
import { getPublicServices } from '@/api/service'
import { getMerchants } from '@/api/merchant'
import { useAppStore } from '@/stores/app'
import { useCategoryStore } from '@/stores/category'
import BannerCarousel from '@/components/dashboard/BannerCarousel.vue'
import ServiceGrid from '@/components/dashboard/ServiceGrid.vue'
import { useServiceDistance } from '@/composables/useServiceDistance'

const appStore = useAppStore()
const categoryStore = useCategoryStore()
const { attachDistances, locateUser } = useServiceDistance()

// ---------- 页面用到的数据 ----------
// services：这一页要展示的全部服务，一次取回来，分类和搜索都在本地做
// banners：顶部广告轮播，单独请求，取不到也不影响下面的服务列表
// merchants：商家列表，只用来数「覆盖门店」，顺便给卡片补距离
const services = ref([])
const banners = ref([])
const merchants = ref([])
const loading = ref(true)
const searchQuery = ref('')
const selectedCategory = ref('')
// 排序方式：default = 综合优先（默认），nearby = 附近优先（按距离从近到远）
const sortMode = ref('default')

// 接口有时候直接给一个数组，有时候把数组装在 list 里面，这里统一成数组再往下用
function normalizeList(data) {
  if (Array.isArray(data)) return data
  if (Array.isArray(data?.list)) return data.list
  return []
}

// 取一个服务的分类名，按顺序找：
// 1. 服务自己带的 category_name_wsh，是后端连表查出来的，最准
// 2. 服务只给了分类 id，就去本地分类表里按 id 查名字
// 如果两处都查不到，第 2 步会返回「服务」两个字
function categoryLabel(service) {
  return service.category_name_wsh || categoryStore.getCategoryName(service.category_id_wsh)
}

// ---------- 分类按钮：从服务列表里整理出来 ----------
// 重点：这些分类不是从分类接口拿的，是从已经查回来的服务里，把分类名挑出来去重得到的。
// 所以后端某个分类下一个服务都没有，这个分类按钮就不会出现。
const categories = computed(() => {
  // 分类按钮、按钮上的数字、点击后的筛选，用的都是服务自己的 category_name_wsh（和参考设计一致）
  const seen = new Set()
  const list = [] //
  for (const service of services.value) {
    const label = categoryLabel(service) // 从服务里取分类名
    // 跳过空的、跳过「服务」（代表这个服务没匹配到分类）、跳过已经加过的
    if (!label || label === '服务' || seen.has(label)) continue
    seen.add(label)
    list.push(label)
  }
  return list.sort((a, b) => a.localeCompare(b, 'zh-CN'))
})
// 每个分类各有多少个服务，显示在按钮右边的数字
// 注意：这里数的是全部服务，搜索框里输入什么都改不了这些数字
const categoryCounts = computed(() => {
  const map = {}
  for (const service of services.value) {
    const key = categoryLabel(service) // 从服务里取分类名
    map[key] = (map[key] || 0) + 1
  }
  return map
})
// 有没有在筛选（页面上暂时没用到，留给以后的重置按钮）
const hasFilters = computed(() => Boolean(searchQuery.value || selectedCategory.value))
// 覆盖门店数：就是商家列表有几条，没有再筛掉「没有服务在卖」的店
const merchantCount = computed(() => merchants.value.length)
// ---------- 最后要显示的服务列表 ----------
// 服务列表、搜索词、选中的分类，这三个里任何一个变了，都会重新筛一遍
const filteredServices = computed(() => {
  const keyword = searchQuery.value.toLocaleLowerCase('zh-CN')
  return services.value.filter(service => {
    const category = categoryLabel(service) // 从服务里取分类名
    // 搜索词会去比名称、描述、分类名，命中一个就算匹配
    const searchableText = [service.name_wsh, service.description_wsh, category]
      .filter(Boolean)
      .join(' ')
      .toLocaleLowerCase('zh-CN')
    const matchesSearch = !keyword || searchableText.includes(keyword)
    // 没选分类时（空字符串）直接算通过，也就是「全部」；选了就要求分类名完全一样
    const matchesCategory = !selectedCategory.value || category === selectedCategory.value
    return matchesSearch && matchesCategory
  })
})

// 清空全部筛选条件（供重置按钮调用）
function resetFilters() {
  searchQuery.value = ''
  selectedCategory.value = ''
}

// 同时去拿服务列表和商家列表，两个请求一起发，谁先回来都行
// 服务一次最多拿 100 条，超出的不会报错、直接没有，上面的数字也会跟着少
async function loadServices() {
  loading.value = true
  try {
    // 综合优先用默认顺序；附近优先要先拿用户坐标，后端距离排序要求经纬度成对提供
    const params = { page: 1, size: 100 }
    if (sortMode.value === 'nearby') {
      const location = await locateUser()
      if (!location) {
        // 定位失败：自动退回综合优先，不打扰用户
        sortMode.value = 'default'
        appStore.addToast('定位失败，已切换为综合优先')
      } else {
        params.sort = 'distance_asc'
        params.latitude_wsh = location.latitude_wsh
        params.longitude_wsh = location.longitude_wsh
      }
    }
    // 用公开的分页接口，一次要 100 条，因为这一页要把服务全列出来
    const [serviceResponse, merchantResponse] = await Promise.all([
      getPublicServices(params),
      getMerchants(),
    ])
    // 分页接口把数据放在 items_wsh 里
    if (serviceResponse.code === 200) services.value = normalizeList(serviceResponse.data?.items_wsh)
    const merchantList = merchantResponse.code === 200 ? normalizeList(merchantResponse.data) : []
    merchants.value = merchantList
    // 算卡片上的距离，用高德接口算，不靠本地存的经纬度
    // 这里不等它算完，距离出不来也不影响列表显示
    void attachDistances(services.value, merchantList)
  } catch (_) {
    // 只要有一个请求出错，就清空列表并弹提示，不让页面一直转圈
    services.value = []
    merchants.value = []
    appStore.addToast('加载预约服务失败，请稍后重试', 'error')
  } finally {
    loading.value = false
  }
}

// 切换排序方式：重新拉取列表；分类和搜索条件保留（它们都是本地筛选）
function setSortMode(mode) {
  if (mode === sortMode.value) return
  sortMode.value = mode
  void loadServices()
}

// 顶部广告轮播，单独发请求；失败就不显示，不打扰用户
async function loadBanners() {
  try {
    const response = await getActiveNotices({ type: 'banner' })
    if (response.code === 200) banners.value = normalizeList(response.data)
  } catch (_) {
    banners.value = []
  }
}

// 三个请求同时发出，互不影响：
// - loadServices 决定分类按钮和卡片列表
// - loadBanners 只管顶部广告
// - loadCategories 拿的是分类对照表，服务没带分类名时用它按 id 查名字
onMounted(() => {
  void Promise.all([loadServices(), loadBanners(), categoryStore.loadCategories()])
})
</script>

<style scoped>
.svc-page {
  width: 100%;
  padding: 6px 0 72px;
}

.svc-shell {
  max-width: 1180px;
  margin: 0 auto;
  padding: 0 24px;
}

/* Breadcrumb */
.s-crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 0;
  font-size: 12.5px;
  color: var(--ref-muted);
}
.s-crumb-link {
  color: var(--ref-muted);
}
.s-crumb-link:hover {
  color: var(--ref-ink);
}
.s-crumb-sep {
  color: var(--ref-line);
}
.s-crumb-here {
  color: var(--ref-ink-soft);
}

/* Eyebrow */
.s-eyebrow {
  display: flex;
  align-items: center;
  gap: 10px;
}
.s-eyebrow-line {
  width: 32px;
  height: 1px;
  background: var(--ref-line);
}
.s-eyebrow > span:last-child {
  font-size: 9.5px;
  letter-spacing: 0.28em;
  text-transform: uppercase;
  color: var(--ref-muted);
}

/* 紧凑页头与广告位 */
.s-intro {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 24px;
  align-items: center;
  padding: 12px 0 18px;
  border-bottom: 1px solid var(--ref-line);
}
.s-intro.has-banner {
  grid-template-columns: minmax(0, 1fr) minmax(340px, 480px);
}
.s-intro-copy { min-width: 0; }
.s-title {
  margin: 10px 0 0;
  font-family: var(--ref-font-display);
  font-size: clamp(28px, 3vw, 38px);
  line-height: 1.18;
  letter-spacing: -0.01em;
  font-weight: 500;
  color: var(--ref-ink);
  text-wrap: balance;
}
.s-sub {
  margin: 10px 0 0;
  max-width: 640px;
  font-size: 14px;
  line-height: 1.65;
  color: color-mix(in srgb, var(--ref-ink-soft) 82%, transparent);
}
.s-stats {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 0 22px;
  margin: 16px 0 0;
}
.s-stats div {
  display: flex;
  align-items: baseline;
  gap: 6px;
}
.s-stat-bordered {
  border-left: 1px solid var(--ref-line);
  padding-left: 22px;
}
.s-stats dd {
  margin: 0;
  font-family: var(--ref-font-display);
  font-size: 22px;
  line-height: 1;
  letter-spacing: -0.01em;
  color: var(--ref-ink);
  font-variant-numeric: tabular-nums;
}
.s-stats dt {
  margin: 0;
  font-size: 12px;
  color: var(--ref-muted);
}

/* 保留 4:1 比例，在页头右侧作为紧凑广告位 */
.s-banner { margin-top: 0; max-width: 480px; max-height: 120px; }
.s-intro :deep(.campaign-banner) {
  min-height: 0;
  aspect-ratio: 4 / 1;
  border-radius: var(--radius-card);
  box-shadow: none;
}
.s-intro :deep(.campaign-copy) {
  bottom: 12px;
  left: 18px;
  gap: 3px;
  max-width: calc(100% - 86px);
}
.s-intro :deep(.campaign-label) {
  padding: 2px 6px;
  font-size: 9px;
}
.s-intro :deep(.campaign-copy strong) {
  font-size: clamp(16px, 1.6vw, 20px);
}
.s-intro :deep(.campaign-action) {
  min-height: 0;
  gap: 3px;
  font-size: 11px;
}
.s-intro :deep(.campaign-action .el-icon) { font-size: 11px; }
.s-intro :deep(.campaign-arrow) {
  width: 30px;
  height: 30px;
}
.s-intro :deep(.campaign-arrow .el-icon) { font-size: 12px; }
.s-intro :deep(.campaign-prev) { left: 8px; }
.s-intro :deep(.campaign-next) { right: 8px; }
.s-intro :deep(.campaign-dots) {
  top: 10px;
  right: 10px;
  bottom: auto;
  gap: 4px;
}
.s-intro :deep(.campaign-dots button) {
  width: 14px;
  height: 4px;
}
.s-intro :deep(.campaign-dots button.active) { width: 22px; }

/* 服务目录 */
.s-catalogue {
  margin-top: 18px;
}
.s-catalogue-bar {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px 24px;
}
.s-cat-head {
  flex: 0 0 auto;
  padding-bottom: 0;
}
.s-cat-title {
  margin: 4px 0 0;
  font-family: var(--ref-font-display);
  font-size: clamp(22px, 2.5vw, 28px);
  line-height: 1.15;
  letter-spacing: -0.01em;
  font-weight: 500;
  color: var(--ref-ink);
}
.s-cat-note {
  margin-top: 5px;
  font-size: 13px;
  color: var(--ref-muted);
}

/* Category rail */
.s-rail {
  display: flex;
  gap: 8px;
  margin-top: 14px;
  overflow-x: auto;
  padding-bottom: 4px;
  scrollbar-width: none;
}
.s-rail::-webkit-scrollbar {
  display: none;
}
.s-chip {
  display: inline-flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 6px;
  height: var(--control-height);
  padding: 0 16px;
  border-radius: var(--radius-control);
  border: 1px solid var(--ref-line);
  background: var(--ref-surface);
  color: var(--ref-ink-soft);
  font-size: 13.5px;
  font-weight: 500;
  cursor: pointer;
  transition: background 150ms ease, border-color 150ms ease, color 150ms ease;
}
.s-chip:hover {
  border-color: color-mix(in srgb, var(--ref-ink) 30%, transparent);
  background: var(--ref-sand);
}
.s-chip.active {
  background: var(--ref-ink);
  border-color: var(--ref-ink);
  color: var(--ref-cream);
}
.s-chip-count {
  font-size: 11px;
  opacity: 0.6;
  font-variant-numeric: tabular-nums;
}

/* Toolbar */
.s-toolbar {
  display: flex;
  flex: 1 1 560px;
  flex-wrap: nowrap;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 0;
}
.s-sort-group {
  display: flex;
  flex: 0 0 auto;
  gap: 8px;
  margin-left: 0;
}
.s-search {
  position: relative;
  flex: 1 1 260px;
  min-width: 200px;
  max-width: 420px;
}
.s-search-icon {
  position: absolute;
  left: 14px;
  top: 50%;
  transform: translateY(-50%);
  color: var(--ref-muted);
  font-size: 15px;
}
.s-search input {
  width: 100%;
  height: var(--control-height);
  padding: 0 40px;
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  background: var(--ref-surface);
  color: var(--ref-ink);
  font-size: 13.5px;
  transition: border-color 150ms ease, box-shadow 150ms ease;
}
.s-search input::placeholder {
  color: var(--ref-muted);
}
.s-search input:hover {
  border-color: color-mix(in srgb, var(--ref-ink) 25%, transparent);
}

.s-search input::-webkit-search-cancel-button {
  display: none;
}

.s-search input:focus {
  border-color: color-mix(in srgb, var(--ref-ink) 35%, transparent);
  outline: none;
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--ref-brand) 12%, transparent);
}
.s-clear {
  position: absolute;
  right: 8px;
  top: 50%;
  transform: translateY(-50%);
  width: 28px;
  height: 28px;
  border-radius: 8px;
  color: var(--ref-muted);
  background: transparent;
  font-size: 12px;
  cursor: pointer;
}
.s-clear:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}
.s-reset {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: var(--control-height);
  padding: 0 12px;
  border-radius: var(--radius-control);
  background: transparent;
  color: var(--ref-ink-soft);
  font-size: 13px;
  cursor: pointer;
}
.s-reset:hover {
  color: var(--ref-brand);
}

/* Results heading */
.s-results-head {
  margin: 14px 0 16px;
  padding-top: 14px;
  border-top: 1px solid var(--ref-line);
}
.s-results-head .s-cat-title {
  font-size: clamp(20px, 2.6vw, 26px);
}
.s-results-note {
  margin-top: 8px;
  font-size: 13px;
  color: var(--ref-muted);
}

/* 服务卡片（覆盖共享 ServiceGrid 的外观，保持功能不变） */
:deep(.service-card) {
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
  box-shadow: none;
  transition: transform 200ms ease, border-color 200ms ease, box-shadow 200ms ease;
}
:deep(.service-card:hover) {
  border-color: color-mix(in srgb, var(--ref-ink) 16%, transparent);
  box-shadow: 0 28px 60px -44px color-mix(in srgb, var(--ref-ink) 60%, transparent);
  transform: translateY(-4px);
}
:deep(.service-card .service-media-button) {
  aspect-ratio: 4 / 3;
  background: var(--ref-sand);
}
:deep(.service-card .service-media-button .media-image) {
  transition: transform 300ms ease;
}
:deep(.service-card .service-media-button:hover .media-image) {
  transform: scale(1.06);
}
:deep(.service-card .service-card-body) {
  padding: 20px;
}
:deep(.service-card .service-category) {
  color: var(--ref-brand);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}
:deep(.service-card .service-heading h3) {
  margin-top: 6px;
  font-family: var(--ref-font-display);
  font-size: 20px;
  line-height: 1.3;
  letter-spacing: -0.01em;
  font-weight: 500;
  color: var(--ref-ink);
  text-wrap: balance;
}
:deep(.service-card .service-card-body > p) {
  color: var(--ref-ink-soft);
  font-size: 13.5px;
  line-height: 1.7;
}
:deep(.service-card .service-price strong) {
  color: var(--ref-ink);
  font-size: 22px;
  font-family: var(--ref-font-display);
  font-weight: 600;
}
:deep(.service-card .service-price span) {
  color: var(--ref-muted);
}
:deep(.service-card .service-actions) {
  border-top: 1px solid var(--ref-line);
}
:deep(.service-card .detail-link) {
  color: var(--ref-ink);
}
:deep(.service-card .detail-link:hover) {
  color: var(--ref-brand);
}
:deep(.service-card .service-actions .btn-primary) {
  background: var(--ref-brand);
  border-radius: var(--radius-control);
  color: #fff;
}
:deep(.service-card .service-actions .btn-primary:hover) {
  background: var(--ref-brand-deep);
  opacity: 1;
}
:deep(.service-card .service-merchant) {
  color: var(--ref-muted);
}
:deep(.service-card .service-distance) {
  background: color-mix(in srgb, var(--ref-brand) 12%, transparent);
  color: var(--ref-brand);
}
:deep(.empty-services) {
  background: var(--ref-surface);
  border: 1px dashed var(--ref-line);
  border-radius: var(--radius-card);
  color: var(--ref-muted);
}
:deep(.empty-services h3) {
  color: var(--ref-ink);
  font-family: var(--ref-font-display);
}
:deep(.empty-services .el-icon) {
  color: var(--ref-brand);
}
:deep(.service-skeleton .skeleton-media),
:deep(.service-skeleton .skeleton-body span) {
  background: linear-gradient(90deg, var(--ref-sand) 25%, var(--ref-surface) 50%, var(--ref-sand) 75%);
  background-size: 200% 100%;
}

@keyframes ref-shimmer {
  to { background-position: -200% 0; }
}

@media (max-width: 1050px) {
  .s-intro.has-banner {
    grid-template-columns: 1fr;
  }
  .s-catalogue-bar {
    align-items: stretch;
    flex-wrap: wrap;
  }
  .s-toolbar {
    flex-basis: 100%;
  }
}

@media (max-width: 900px) {
  .s-toolbar {
    flex-wrap: wrap;
  }
  .s-sort-group {
    margin-left: auto;
  }
}

@media (max-width: 560px) {
  .svc-shell {
    padding: 0 16px;
  }
  .s-sub {
    font-size: 14px;
  }
  .s-stats {
    gap: 0 20px;
  }
  .s-stat-bordered {
    padding-left: 20px;
  }
  .s-stats dd {
    font-size: 20px;
  }
  .s-catalogue {
    margin-top: 14px;
  }
  .s-toolbar {
    flex-direction: column;
    align-items: stretch;
    flex-basis: auto;
  }
  .s-search {
    flex: 0 0 auto;
    max-width: none;
  }
  .s-sort-group {
    margin-left: 0;
  }
  .s-reset {
    justify-content: center;
  }
}
</style>
