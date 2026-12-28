<template>
  <div class="db">
    <!-- HERO：日头色块通栏，左边招呼 + 搜索，右边一张寄养实拍 -->
    <section class="db-hero">
      <div class="db-hero__inner">
        <div class="db-hero__copy">
          <div class="db-hero__headline">
            <h1 class="db-hero__title">{{ heroTitle }}</h1>
            <p class="db-hero__desc">寄养、洗澡、遛弯、上课、看医生，都在这条街上。</p>
          </div>

          <form class="db-search" role="search" @submit.prevent="submitSearch">
            <AppIcon class="db-search__icon" aria-hidden="true"><Search /></AppIcon>
            <input
              v-model="keyword"
              class="db-search__input"
              type="search"
              placeholder="搜搜看，比如“洗澡”“猫”"
              aria-label="搜索服务名称或内容"
              autocomplete="off"
              enterkeyhint="search"
              @input="scheduleSearch"
              @compositionstart="composing = true"
              @compositionend="onCompositionEnd"
            >
            <button
              v-if="keyword"
              class="db-search__clear"
              type="button"
              aria-label="清除搜索"
              @click="clearSearch"
            >
              <AppIcon aria-hidden="true"><Close /></AppIcon>
            </button>
          </form>
        </div>

        <img
          class="db-hero__art"
          :src="HERO_IMAGE"
          alt="寄养套房里趴在软垫上休息的狗"
          loading="eager"
          decoding="async"
        >
      </div>
    </section>

    <div class="db-body">
      <!-- 它今天需要什么：五个大类，一类一块颜色 -->
      <section v-if="kindCategories.length" class="db-section" aria-labelledby="db-kinds">
        <h2 id="db-kinds" class="db-section__title">它今天需要什么</h2>
        <ul class="db-kinds">
          <li v-for="category in kindCategories" :key="category.id_wsh">
            <router-link
              :to="`/services?category=${category.id_wsh}`"
              class="db-kind"
              :class="tintClass(category.code_wsh)"
            >
              <ServiceKindIcon :kind="kindOf(category.code_wsh)" />
              <span class="db-kind__label">{{ category.name_wsh }}</span>
            </router-link>
          </li>
        </ul>
      </section>

      <!-- 平台广告：悬停或聚焦时暂停，也尊重「减少动态效果」 -->
      <section
        v-if="currentBanner"
        class="db-banner"
        aria-label="平台广告"
        @mouseenter="pauseBanner"
        @mouseleave="resumeBanner"
        @focusin="pauseBanner"
        @focusout="resumeBanner"
      >
        <div class="db-banner__media">
          <MediaWithFallback
            :key="currentBanner.id_wsh"
            :src="currentBanner.image_url_wsh"
            alt=""
            loading="eager"
          />
        </div>
        <div class="db-banner__body">
          <p class="db-banner__title">
            <a
              v-if="currentBannerHref"
              :href="currentBannerHref"
              class="db-banner__link"
              target="_blank"
              rel="noopener noreferrer"
            >{{ currentBanner.title_wsh || '平台精选活动' }}</a>
            <template v-else>{{ currentBanner.title_wsh || '平台精选活动' }}</template>
          </p>

          <div class="db-banner__meta">
            <span class="db-banner__tag">广告</span>
            <template v-if="banners.length > 1">
              <button class="db-banner__arrow" type="button" aria-label="上一条广告" @click="shiftBanner(-1)">
                <AppIcon aria-hidden="true"><ArrowLeft /></AppIcon>
              </button>
              <span class="db-banner__index">{{ bannerIndex + 1 }}/{{ banners.length }}</span>
              <button class="db-banner__arrow" type="button" aria-label="下一条广告" @click="shiftBanner(1)">
                <AppIcon aria-hidden="true"><ArrowRight /></AppIcon>
              </button>
            </template>
          </div>
        </div>
      </section>

      <!-- 先看看这几样 -->
      <section class="db-section" aria-labelledby="db-picks">
        <div class="db-section__head">
          <h2 id="db-picks" class="db-section__title">先看看这几样</h2>
          <router-link class="db-more" to="/services">看全部服务</router-link>
        </div>

        <LoadingSpinner v-if="loading" text="正在挨家敲门" />

        <EmptyState
          v-else-if="loadError"
          tone="error"
          icon="!"
          title="服务没有加载出来"
          :description="loadError"
        >
          <button class="btn btn-primary" type="button" @click="loadServices">重新加载</button>
        </EmptyState>

        <EmptyState
          v-else-if="!featured.length"
          title="还没有可预约的服务"
          description="换个时间再来看看，或者先按门店逛逛。"
        />

        <ul v-else class="db-grid">
          <li v-for="service in featured" :key="service.id_wsh" class="db-card">
            <div class="db-card__media">
              <router-link
                :to="`/services/${service.id_wsh}`"
                class="db-card__cover"
                tabindex="-1"
                aria-hidden="true"
              >
                <MediaWithFallback
                  :src="service.cover"
                  :fallback-src="service.fallback"
                  :alt="service.name_wsh"
                />
              </router-link>
              <div v-if="authStore.isLoggedIn && service.id_wsh" class="db-card__fav">
                <FavoriteToggleButton
                  :target-id="service.id_wsh"
                  :target-type="FAVORITE_TARGET_TYPES.SERVICE"
                  :show-text="false"
                  :favorited-label="`取消收藏：${service.name_wsh}`"
                  :unfavorited-label="`收藏：${service.name_wsh}`"
                />
              </div>
            </div>

            <div class="db-card__body">
              <h3 class="db-card__name">
                <router-link :to="`/services/${service.id_wsh}`">{{ service.name_wsh }}</router-link>
              </h3>

              <p class="db-card__meta">
                <span>
                  {{ service.categoryLabel }}<template v-if="service.merchant_name_wsh"> · {{ service.merchant_name_wsh }}</template>
                </span>
                <span v-if="service.distanceText" class="db-card__distance">
                  <AppIcon aria-hidden="true"><Location /></AppIcon>
                  <span class="sr-only">距离</span>{{ service.distanceText }}
                </span>
              </p>

              <p class="db-card__desc">{{ service.description_wsh || '点进来看看，适不适合你家那位。' }}</p>

              <div class="db-card__foot">
                <p class="db-card__price">
                  <span class="db-card__amount"><span class="db-card__yuan">¥</span>{{ service.priceText }}</span>
                  <span class="db-card__unit">{{ service.unitText }}</span>
                </p>
                <button
                  class="btn btn-primary db-card__book"
                  type="button"
                  :aria-label="`立即预约：${service.name_wsh}`"
                  @click="book(service)"
                >
                  立即预约
                </button>
              </div>
            </div>
          </li>
        </ul>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, ArrowRight, Close, Location, Search } from '@element-plus/icons-vue'
import { getActiveNotices } from '@/api/notice'
import { getMerchants } from '@/api/merchant'
import { getPublicServices } from '@/api/service'
import { useAuthStore } from '@/stores/auth'
import { useCategoryStore } from '@/stores/category'
import AppIcon from '@/components/common/AppIcon.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import FavoriteToggleButton from '@/components/common/FavoriteToggleButton.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import ServiceKindIcon from '@/components/dashboard/ServiceKindIcon.vue'
import { FAVORITE_TARGET_TYPES } from '@/constants/favorite'
import { HERO_IMAGE, coverForService, localFallbackForService } from '@/data/localPhotos'
import { unitLabel } from '@/domain/BookingUnit'
import { formatServiceDistance, useServiceDistance } from '@/composables/useServiceDistance'

// 五个服务大类：一类一块底色，对应界面9 的色板
const KINDS = ['boarding', 'grooming', 'walk', 'training', 'medical']
const KIND_TINT = {
  boarding: 'is-sun',
  grooming: 'is-blush',
  walk: 'is-leaf',
  training: 'is-sky',
  medical: 'is-clay',
}

const SEARCH_DEBOUNCE = 300
const BANNER_INTERVAL = 6000
const CARD_COUNT = 6

const router = useRouter()
const authStore = useAuthStore()
const categoryStore = useCategoryStore()
const { attachDistances } = useServiceDistance()

const services = ref([])
const banners = ref([])
const bannerIndex = ref(0)
const loading = ref(true)
const loadError = ref('')
const keyword = ref('')
const composing = ref(false)
const bannerPaused = ref(false)

let searchTimer = null
let bannerTimer = null
// 上一次已经搜过的词，避免同一个词重复跳转
let sentKeyword = ''

// 登录了就喊昵称，没登录就打个招呼
const heroTitle = computed(() => {
  if (!authStore.isLoggedIn) return '你出门，它有地方去'
  const name = authStore.user?.nickname_wsh || authStore.user?.username_wsh || ''
  return name ? `${name}，今天带它去哪儿？` : '今天带它去哪儿？'
})

// 首页只要一级分类；二级分类留给服务列表页做筛选
const kindCategories = computed(() => [...categoryStore.categories]
  .filter(category => !category.parent_id_wsh)
  .sort((a, b) => (
    Number(a.sort_order_wsh || 0) - Number(b.sort_order_wsh || 0)
    || Number(a.id_wsh || 0) - Number(b.id_wsh || 0)
  ))
  .slice(0, 5))

// 卡片要用的展示字段：距离是异步补的，所以放 computed 里现算
const featured = computed(() => services.value.slice(0, CARD_COUNT).map(service => ({
  ...service,
  cover: coverForService(service),
  fallback: localFallbackForService(service),
  categoryLabel: service.category_name_wsh
    || (service.category_id_wsh ? categoryStore.getCategoryName(service.category_id_wsh) : '')
    || '宠物服务',
  priceText: formatPrice(service.price_wsh),
  unitText: unitLabel(service.unit_wsh),
  distanceText: formatServiceDistance(service.distance_m_wsh),
})))

const currentBanner = computed(() => banners.value[bannerIndex.value] || null)
const currentBannerHref = computed(() => safeHref(currentBanner.value?.link_url_wsh))

onMounted(() => {
  void categoryStore.loadCategories()
  void loadBanners()
  void loadServices()
})

onBeforeUnmount(() => {
  if (searchTimer) window.clearTimeout(searchTimer)
  stopBannerTimer()
})

function formatPrice(value) {
  if (value == null || value === '') return '--'
  const amount = Number(value)
  if (!Number.isFinite(amount)) return '--'
  return amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function normalizeList(data) {
  if (Array.isArray(data)) return data
  if (Array.isArray(data?.items_wsh)) return data.items_wsh
  if (Array.isArray(data?.list_wsh)) return data.list_wsh
  if (Array.isArray(data?.list)) return data.list
  return []
}

// 分类编码 → 五个大类之一，BOARDING_VIP 这种写法也认得
function kindOf(code) {
  const raw = String(code || '').toLowerCase()
  return KINDS.find(kind => raw.startsWith(kind)) || 'boarding'
}

function tintClass(code) {
  return KIND_TINT[kindOf(code)]
}

// 只放行 http / https，拦住 javascript: 之类的地址
function safeHref(value) {
  const raw = String(value || '').trim()
  if (!raw) return ''
  try {
    const url = new URL(raw, window.location.href)
    return ['http:', 'https:'].includes(url.protocol) ? raw : ''
  } catch {
    return ''
  }
}

async function loadServices() {
  loading.value = true
  loadError.value = ''
  try {
    const [serviceResult, merchantResult] = await Promise.all([
      getPublicServices({ page_wsh: 1, size_wsh: CARD_COUNT, sort_wsh: 'default' }),
      getMerchants().catch(() => null),
    ])
    if (serviceResult?.code !== 200) {
      throw new Error(serviceResult?.message || '服务没有加载出来')
    }

    services.value = normalizeList(serviceResult.data)

    // 有门店地址才算距离；定位失败就不显示距离，不影响列表
    const merchants = merchantResult?.code === 200 ? normalizeList(merchantResult.data) : []
    if (services.value.length && merchants.length) void attachDistances(services.value, merchants)
  } catch (error) {
    services.value = []
    loadError.value = error?.response?.data?.message || error?.message || '服务没有加载出来，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function loadBanners() {
  try {
    const response = await getActiveNotices({ type: 'banner' })
    if (response?.code !== 200) return
    banners.value = normalizeList(response.data).filter(item => item?.id_wsh && Number(item.status_wsh) !== 0)
    bannerIndex.value = 0
  } catch {
    banners.value = []
  } finally {
    startBannerTimer()
  }
}

function prefersReducedMotion() {
  return window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
}

function stopBannerTimer() {
  if (bannerTimer) window.clearInterval(bannerTimer)
  bannerTimer = null
}

// 多条广告、没被悬停、也没开「减少动态效果」时才自己往下翻
function startBannerTimer() {
  stopBannerTimer()
  if (banners.value.length < 2 || bannerPaused.value || prefersReducedMotion()) return
  bannerTimer = window.setInterval(() => {
    bannerIndex.value = (bannerIndex.value + 1) % banners.value.length
  }, BANNER_INTERVAL)
}

function shiftBanner(step) {
  const count = banners.value.length
  if (!count) return
  bannerIndex.value = (bannerIndex.value + step + count) % count
  startBannerTimer()
}

function pauseBanner() {
  bannerPaused.value = true
  stopBannerTimer()
}

function resumeBanner() {
  bannerPaused.value = false
  startBannerTimer()
}

function goSearch() {
  if (searchTimer) window.clearTimeout(searchTimer)
  searchTimer = null
  const text = keyword.value.trim()
  if (text === sentKeyword) return
  sentKeyword = text
  router.push(text ? { path: '/services', query: { keyword: text } } : { path: '/services' })
}

function scheduleSearch() {
  if (searchTimer) window.clearTimeout(searchTimer)
  // 中文选字过程中先不跳，选完再说
  if (composing.value) return
  searchTimer = window.setTimeout(goSearch, SEARCH_DEBOUNCE)
}

function onCompositionEnd() {
  composing.value = false
  scheduleSearch()
}

function submitSearch() {
  goSearch()
}

function clearSearch() {
  keyword.value = ''
  goSearch()
}

// 首页只有「去详情页下单」这一条路，统一带上 book=1
function book(service) {
  if (!service?.id_wsh) return
  router.push({ path: `/services/${service.id_wsh}`, query: { book: '1' } })
}
</script>

<style scoped>
.db {
  min-width: 0;
}

/* ── HERO：破出内容区做成通栏色块 ── */
.db-hero {
  margin: calc(var(--space-6) * -1) calc(var(--content-gutter) * -1) 0;
  overflow: hidden;
  background: var(--tint-sun);
  border-bottom: 2px solid var(--ink-outline);
}

.db-hero__inner {
  display: grid;
  width: min(100%, var(--layout-max));
  gap: var(--space-6);
  margin-inline: auto;
  padding: var(--space-8) var(--content-gutter) 0;
}

.db-hero__copy {
  display: grid;
  gap: var(--space-5);
  min-width: 0;
  color: var(--on-tint);
}

.db-hero__title {
  margin: 0;
  font-family: var(--font-cute);
  font-size: var(--text-title);
  font-weight: 400;
  line-height: 1.24;
}

.db-hero__desc {
  margin: var(--space-1) 0 0;
  font-size: var(--text-body);
  line-height: var(--leading-relaxed);
}

.db-hero__art {
  display: block;
  width: 100%;
  aspect-ratio: 3 / 2;
  object-fit: cover;
  background: var(--ref-sand);
}

/* ── 搜索框：52 高、粗描边，和界面9 输入框一致 ── */
.db-search {
  position: relative;
  width: 100%;
  max-width: 520px;
  min-width: 0;
}

.db-search__icon {
  position: absolute;
  top: 50%;
  left: var(--space-3);
  color: var(--ref-ink);
  font-size: 20px;
  transform: translateY(-50%);
  pointer-events: none;
}

.db-search__input {
  width: 100%;
  height: var(--control-height-lg);
  padding: 0 var(--space-12) 0 var(--space-10);
  color: var(--ref-ink);
  background: var(--ref-surface);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble-sm);
  font-size: var(--text-item);
  -webkit-appearance: none;
  appearance: none;
}

.db-search__input::placeholder {
  color: var(--ref-muted);
}

.db-search__clear {
  position: absolute;
  top: 50%;
  right: var(--space-1);
  display: grid;
  width: var(--control-height);
  height: var(--control-height);
  place-items: center;
  color: var(--ref-ink-soft);
  background: transparent;
  border: 0;
  border-radius: var(--radius-full);
  cursor: pointer;
  transform: translateY(-50%);
}

.db-search__clear:hover {
  color: var(--ref-ink);
}

/* ── 正文 ── */
.db-body {
  display: grid;
  gap: var(--space-8);
  padding-top: var(--space-8);
}

.db-section {
  min-width: 0;
}

.db-section__title {
  margin: 0;
  font-family: var(--font-cute);
  font-size: var(--text-section);
  font-weight: 400;
  line-height: 1.3;
}

.db-section__head {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: var(--space-3);
  margin-bottom: var(--space-5);
}

.db-more {
  color: var(--ref-ink);
  font-size: var(--text-body);
  font-weight: 700;
  text-decoration: underline;
  text-decoration-thickness: 2px;
  text-underline-offset: 4px;
}

.db-more:hover {
  color: var(--ref-brand-deep);
}

/* ── 分类色块 ── */
.db-kinds {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: var(--space-4) 0 0;
  padding: 0;
  list-style: none;
}

.db-kind {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-height: 64px;
  min-width: 0;
  padding: 0 var(--space-4);
  color: var(--on-tint);
  background: var(--tint-sun);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble-sm);
  font-size: var(--text-item);
  font-weight: 700;
  text-decoration: none;
}

.db-kind:hover {
  text-decoration: underline;
  text-decoration-thickness: 2px;
  text-underline-offset: 4px;
}

.db-kind.is-sun {
  background: var(--tint-sun);
}

.db-kind.is-blush {
  background: var(--tint-blush);
}

.db-kind.is-leaf {
  background: var(--tint-leaf);
}

.db-kind.is-sky {
  background: var(--tint-sky);
}

.db-kind.is-clay {
  background: var(--tint-clay);
}

.db-kind__label {
  min-width: 0;
  overflow-wrap: anywhere;
}

/* ── 广告条 ── */
.db-banner {
  display: flex;
  height: 96px;
  min-width: 0;
  overflow: hidden;
  background: var(--ref-surface);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble);
}

.db-banner__media {
  width: 112px;
  flex-shrink: 0;
  border-right: 2px solid var(--ink-outline);
}

.db-banner__body {
  display: flex;
  flex: 1;
  flex-direction: column;
  justify-content: space-between;
  gap: var(--space-1);
  min-width: 0;
  padding: var(--space-2) var(--space-3) var(--space-2) var(--space-4);
}

.db-banner__title {
  display: -webkit-box;
  min-width: 0;
  margin: 0;
  overflow: hidden;
  font-size: var(--text-body);
  font-weight: 700;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.db-banner__link {
  color: var(--ref-ink);
  text-underline-offset: 4px;
}

.db-banner__link:hover {
  text-decoration: underline;
  text-decoration-thickness: 2px;
}

.db-banner__meta {
  display: flex;
  height: 32px;
  flex-shrink: 0;
  align-items: center;
  gap: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-note);
}

.db-banner__tag {
  margin-right: auto;
}

.db-banner__arrow {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  color: inherit;
  background: transparent;
  border: 0;
  border-radius: var(--radius-full);
  cursor: pointer;
}

.db-banner__arrow:hover {
  color: var(--ref-ink);
}

.db-banner__index {
  font-variant-numeric: tabular-nums;
}

/* ── 服务卡：窄屏图文左右排，宽屏图上文下 ── */
.db-grid {
  display: grid;
  gap: 36px 28px;
  margin: var(--space-6) 0 0;
  padding: 0;
  list-style: none;
}

.db-card {
  display: grid;
  min-width: 0;
  grid-template-columns: 112px minmax(0, 1fr);
  column-gap: var(--space-4);
}

.db-card__media {
  position: relative;
  min-width: 0;
  align-self: start;
}

.db-card__cover {
  display: block;
  width: 100%;
  aspect-ratio: 1;
  overflow: hidden;
  background: var(--ref-sand);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble-sm);
}

.db-card__fav {
  position: absolute;
  right: var(--space-1);
  bottom: calc(var(--space-3) * -1);
  display: grid;
  place-items: center;
}

.db-card__body {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}

.db-card__name {
  margin: 0;
  overflow-wrap: anywhere;
  font-size: var(--text-item);
  font-weight: 700;
}

.db-card__name a {
  color: var(--ref-ink);
  text-decoration: none;
}

.db-card__name a:hover {
  text-decoration: underline;
  text-decoration-thickness: 2px;
  text-underline-offset: 4px;
}

.db-card__meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  column-gap: var(--space-3);
  row-gap: var(--space-1);
  margin: var(--space-1) 0 0;
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}

.db-card__distance {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  color: var(--ref-ink);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.db-card__desc {
  display: -webkit-box;
  margin: var(--space-2) 0 var(--space-3);
  overflow: hidden;
  color: var(--ref-ink-soft);
  font-size: var(--text-body);
  line-height: var(--leading-relaxed);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.db-card__foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  margin-top: auto;
}

.db-card__price {
  margin: 0;
  min-width: 0;
}

.db-card__amount {
  display: block;
  white-space: nowrap;
  font-size: var(--text-price);
  font-weight: 800;
  font-variant-numeric: tabular-nums;
}

.db-card__yuan {
  margin-right: 2px;
  font-size: var(--text-body);
}

.db-card__unit {
  display: block;
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}

.db-card__book {
  flex-shrink: 0;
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

@media (min-width: 40rem) {
  .db-kinds {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .db-banner__media {
    width: 144px;
  }

  .db-banner__body {
    flex-direction: row;
    align-items: center;
    gap: var(--space-4);
  }

  .db-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .db-card {
    display: flex;
    height: 100%;
    flex-direction: column;
  }

  .db-card__cover {
    aspect-ratio: 3 / 2;
  }

  .db-card__fav {
    right: var(--space-4);
  }

  .db-card__body {
    padding-top: var(--space-4);
  }
}

@media (min-width: 48rem) {
  .db-hero__inner {
    grid-template-columns: minmax(0, 1fr) minmax(0, 1.2fr);
    align-items: center;
    padding: var(--space-12) var(--content-gutter);
  }

  .db-hero__copy {
    padding-block: var(--space-2);
  }
}

@media (min-width: 64rem) {
  .db-kinds {
    grid-template-columns: repeat(5, minmax(0, 1fr));
  }

  .db-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
</style>
