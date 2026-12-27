<template>
  <div class="service-detail section-stack">
    <LoadingSpinner v-if="loading" text="正在加载服务…" />

    <EmptyState
      v-else-if="loadError"
      class="d-empty"
      icon="!"
      :title="loadError.title"
      :description="loadError.description"
    >
      <button v-if="loadError.retryable" type="button" class="btn btn-primary" @click="loadDetail">重新加载</button>
      <button type="button" class="btn btn-secondary" @click="goToCatalog">返回服务列表</button>
    </EmptyState>

    <template v-else-if="service">
      <div class="detail-head">
        <router-link to="/services" class="detail-back">← 返回全部服务</router-link>

        <PageHeader :title="service.name_wsh">
          <div class="d-actions">
            <button ref="bookButtonEl" type="button" class="btn btn-primary btn-lg" @click="createOrder">立即预约</button>
            <FavoriteToggleButton
              class="btn-sm"
              :target-id="service.id_wsh"
              :target-type="FAVORITE_TARGET_TYPES.SERVICE"
            />
          </div>
        </PageHeader>
      </div>

      <section class="card service-overview" aria-label="服务概览">
        <div class="d-media">
          <div class="d-frame">
            <MediaWithFallback
              :src="activeMediaUrl"
              :fallback-src="listFallbackImage"
              :alt="`${service.name_wsh} 主图`"
              placeholder="暂无图片"
            />
          </div>
          <div v-if="mediaList.length > 1" class="d-thumbs" aria-label="服务图册">
            <button
              v-for="(media, index) in mediaList"
              :key="media.url_wsh || index"
              type="button"
              class="d-thumb"
              :class="{ 'is-active': index === activeIndex }"
              :aria-label="`查看第 ${index + 1} 张图片`"
              :aria-current="index === activeIndex ? 'true' : undefined"
              @click="setActive(index)"
              @keydown.enter.prevent="setActive(index)"
              @keydown.space.prevent="setActive(index)"
            >
              <MediaWithFallback
                :src="media.url_wsh"
                :fallback-src="listFallbackImage"
                :alt="`第 ${index + 1} 张图片`"
              />
            </button>
          </div>
        </div>

        <div class="d-info">
          <span class="d-cat">{{ service.category_name_wsh || '未分类' }}</span>
          <p class="d-desc text-break">{{ service.description_wsh || '暂无服务描述' }}</p>

          <div v-if="service.service_rating_count_wsh" class="d-rating">
            ★ {{ Number(service.service_rating_wsh || 0).toFixed(1) }}
            <span>（{{ service.service_rating_count_wsh }} 条评价）</span>
          </div>

          <div class="d-price-row">
            <p class="d-price">
              <span class="d-currency">¥</span>
              <span class="d-amount">{{ money(service.price_wsh) }}</span>
              <span class="d-unit">/ {{ unitLabel(service.unit_wsh) }}</span>
            </p>
          </div>

          <p v-if="bookableReasonText" class="d-notice" role="status">{{ bookableReasonText }}</p>
        </div>
      </section>

      <section v-if="service.merchant_name_wsh" class="card d-card">
        <h2 class="d-card-title">商家信息</h2>
        <button
          type="button"
          class="provider-link d-provider"
          :aria-label="`查看商家 ${service.merchant_name_wsh}`"
          @click="goToMerchant(service.merchant_id_wsh)"
        >
          <span class="d-avatar" aria-hidden="true">{{ service.merchant_name_wsh.charAt(0) }}</span>
          <span class="d-provider-info">
            <strong>{{ service.merchant_name_wsh }}</strong>
            <span>{{ merchant?.address_wsh || '查看门店详情' }}</span>
            <span v-if="service.service_rating_count_wsh">
              ★ {{ Number(service.service_rating_wsh || 0).toFixed(1) }}（{{ service.service_rating_count_wsh }} 条）
            </span>
          </span>
          <span class="d-arrow" aria-hidden="true">›</span>
        </button>

        <div v-if="keepers.length" class="d-keepers">
          <h3>看护员（{{ keepers.length }}）</h3>
          <div class="d-keeper-list">
            <button
              v-for="keeper in keepers"
              :key="keeper.id_wsh"
              type="button"
              class="keeper-link d-keeper"
              :aria-label="`查看看护员 ${keeper.name_wsh}`"
              @click="goToKeeper(keeper.id_wsh)"
            >
              <MediaWithFallback
                class="d-keeper-avatar"
                :src="keeper.avatar_wsh"
                :alt="`${keeper.name_wsh || '看护员'}的头像`"
                :placeholder="keeper.name_wsh?.charAt(0) || '看'"
              />
              <span class="d-keeper-info">
                <strong>{{ keeper.name_wsh }}</strong>
                <span>{{ keeper.experience_years_wsh || 0 }} 年经验</span>
              </span>
              <span class="d-arrow" aria-hidden="true">›</span>
            </button>
          </div>
        </div>
      </section>

      <section class="card d-card" aria-labelledby="service-ratings-title">
        <div class="d-card-heading">
          <h2 id="service-ratings-title" class="d-card-title">用户评价</h2>
          <span v-if="!ratingsLoading && !ratingsError">{{ ratings.length }} 条</span>
        </div>

        <div v-if="ratingsError" class="inline-alert" role="alert">
          <span>{{ ratingsError }}</span>
          <button type="button" class="btn btn-sm btn-secondary" @click="loadRatings()">重试</button>
        </div>
        <p v-else-if="ratingsLoading" class="section-note" role="status">正在加载评价…</p>
        <EmptyState
          v-else-if="!ratings.length"
          class="d-empty-state"
          icon="评"
          title="暂无评价"
          description="服务完成并评价后，会显示在这里。"
        />
        <div v-else class="d-reviews">
          <article v-for="rating in ratings" :key="rating.id_wsh" class="d-review">
            <header>
              <span class="d-review-user">用户 #{{ rating.user_id_wsh }}</span>
              <span class="d-review-stars">★ {{ rating.score_wsh }}</span>
              <time>{{ formatDate(rating.created_at_wsh) }}</time>
            </header>
            <p>{{ rating.content_wsh }}</p>
            <div v-if="rating.reply_wsh" class="d-reply">
              <strong>商家回复：</strong>{{ rating.reply_wsh }}
            </div>
          </article>
        </div>
      </section>
    </template>

    <CreateOrderDialog
      :visible="showBookingDialog"
      :initial-service-id="String(service?.id_wsh || route.params.id || '')"
      @close="closeBookingDialog"
      @created="onBookingCreated"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getServiceDetail } from '@/api/service'
import { getRatings } from '@/api/rating'
import { unitLabel } from '@/domain/BookingUnit'
import { formatLocalDate, formatMoney } from '@/utils/format'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import * as merchantService from '@/services/merchantService'
import * as keeperService from '@/services/keeperService'
import EmptyState from '@/components/common/EmptyState.vue'
import FavoriteToggleButton from '@/components/common/FavoriteToggleButton.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import { FAVORITE_TARGET_TYPES } from '@/constants/favorite'
import { localFallbackForService, serviceGallery } from '@/data/localPhotos'
import { ensureProfileRequirement, PROFILE_ACTIONS } from '@/utils/profileRequirements'
import CreateOrderDialog from '@/components/order/CreateOrderDialog.vue'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()

const service = ref(null)
const loading = ref(true)
const loadError = ref(null)
const showBookingDialog = ref(false)
const bookButtonEl = ref(null)
const mediaList = ref([])
const activeIndex = ref(0)
const ratings = ref([])
const ratingsLoading = ref(false)
const ratingsError = ref('')
const merchant = ref(null)
const keepers = ref([])

let requestSequence = 0
let providerSequence = 0
let ratingsSequence = 0

const activeMediaUrl = computed(() => mediaList.value[activeIndex.value]?.url_wsh || '')
const listFallbackImage = computed(() => localFallbackForService(service.value))

const BOOKABLE_REASON_TEXT = {
  FUTURE_BOOKING_DISABLED: '该商家暂未开放未来预约，暂不支持在线预约',
  UNSUPPORTED_SERVICE_UNIT: '该服务计费方式暂不支持在线预约，请线下联系商家',
}

const bookableReasonText = computed(() => {
  if (service.value?.bookable_wsh === false) {
    return BOOKABLE_REASON_TEXT[service.value.bookable_reason_wsh]
      || service.value.bookable_reason_wsh
      || '该服务暂不支持在线预约'
  }
  return ''
})

function money(value) {
  return formatMoney(value)
}

function formatDate(value) {
  return formatLocalDate(value, '')
}

function setActive(index) {
  if (index >= 0 && index < mediaList.value.length) activeIndex.value = index
}

async function loadDetail() {
  const requestId = ++requestSequence
  providerSequence += 1
  ratingsSequence += 1
  loading.value = true
  loadError.value = null
  service.value = null
  mediaList.value = []
  activeIndex.value = 0
  ratings.value = []
  ratingsLoading.value = false
  ratingsError.value = ''
  merchant.value = null
  keepers.value = []

  try {
    const response = await getServiceDetail(route.params.id)
    if (requestId !== requestSequence) return

    if (response?.code !== 200 || !response.data) {
      loadError.value = {
        title: '服务不可用',
        description: response?.message || '该服务不存在或已下架',
        retryable: false,
      }
      return
    }

    const detail = response.data
    service.value = detail
    mediaList.value = serviceGallery(detail).map((item, index) => ({
      url_wsh: item.url,
      is_cover_wsh: item.isCover ? 1 : 0,
      sort_order_wsh: index,
    }))
    const coverIndex = mediaList.value.findIndex(item => Number(item.is_cover_wsh) === 1)
    activeIndex.value = coverIndex >= 0 ? coverIndex : 0

    if (detail.bookable_wsh === false && bookableReasonText.value) {
      appStore.addToast(bookableReasonText.value, 'warning')
    }
    if (detail.merchant_id_wsh) void loadProviderInfo(detail.merchant_id_wsh)
    void loadRatings(detail.id_wsh)
  } catch {
    if (requestId !== requestSequence) return
    loadError.value = {
      title: '服务加载失败',
      description: '请检查网络连接后重试。',
      retryable: true,
    }
  } finally {
    if (requestId === requestSequence) loading.value = false
  }
}

async function loadProviderInfo(merchantId) {
  const requestId = ++providerSequence
  const [merchantResult, keeperResult] = await Promise.allSettled([
    merchantService.getById(merchantId),
    keeperService.getByMerchant(merchantId),
  ])
  if (requestId !== providerSequence) return

  merchant.value = merchantResult.status === 'fulfilled' ? merchantResult.value : null
  keepers.value = keeperResult.status === 'fulfilled' && Array.isArray(keeperResult.value)
    ? keeperResult.value
    : []
}

async function loadRatings(targetId = service.value?.id_wsh || route.params.id) {
  if (!targetId) return
  const requestId = ++ratingsSequence
  ratingsLoading.value = true
  ratingsError.value = ''

  try {
    const response = await getRatings({ targetId, targetType: 'service' })
    if (requestId !== ratingsSequence) return
    if (response?.code !== 200) throw new Error(response?.message || '评价加载失败')
    ratings.value = Array.isArray(response.data) ? response.data : []
  } catch (error) {
    if (requestId !== ratingsSequence) return
    ratings.value = []
    ratingsError.value = '评价加载失败，请稍后重试'
  } finally {
    if (requestId === ratingsSequence) ratingsLoading.value = false
  }
}

async function createOrder() {
  if (!service.value) return

  if (service.value.bookable_wsh === false) {
    appStore.addToast(bookableReasonText.value || '该服务暂不支持在线预约', 'warning')
    return
  }

  if (!authStore.isLoggedIn) {
    appStore.loginRedirectPath = `/services/${service.value.id_wsh}?book=1`
    appStore.showLoginPrompt = true
    return
  }

  const ok = await ensureProfileRequirement(PROFILE_ACTIONS.CREATE_ORDER, { authStore, appStore, router })
  if (!ok) return
  showBookingDialog.value = true
}

function closeBookingDialog() {
  showBookingDialog.value = false
  bookButtonEl.value?.focus?.()
}

function onBookingCreated(data) {
  if (data?.id_wsh) router.push(`/orders/${data.id_wsh}`)
}

async function handleBookingResume() {
  const query = route.query || {}
  const keys = Object.keys(query)
  const isOneShotBooking = keys.length === 1 && keys[0] === 'book' && query.book === '1'
  if (!isOneShotBooking) return

  if (!authStore.isLoggedIn) {
    appStore.loginRedirectPath = `/services/${route.params.id}?book=1`
    appStore.showLoginPrompt = true
    router.replace({ path: route.path, query: {} })
    return
  }
  if (!service.value) return

  if (service.value.bookable_wsh === false) {
    appStore.addToast(bookableReasonText.value || '该服务暂不支持在线预约', 'warning')
    router.replace({ path: route.path, query: {} })
    return
  }

  const ok = await ensureProfileRequirement(PROFILE_ACTIONS.CREATE_ORDER, { authStore, appStore, router })
  if (!ok) return
  showBookingDialog.value = true
  router.replace({ path: route.path, query: {} })
}

function goToMerchant(merchantId) {
  if (merchantId) router.push(`/merchants/${merchantId}`)
}

function goToKeeper(keeperId) {
  if (keeperId) router.push(`/keepers/${keeperId}`)
}

function goToCatalog() {
  router.push('/services')
}

watch(() => route.params.id, () => {
  void loadDetail().then(handleBookingResume)
})

onMounted(() => {
  void loadDetail().then(handleBookingResume)
})
</script>

<style scoped>
.service-detail {
  width: 100%;
  min-width: 0;
}

.service-detail :deep(.page-header) {
  margin-bottom: 0;
}

.detail-head {
  display: grid;
  gap: var(--space-3);
}

.detail-back {
  justify-self: start;
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  font-weight: 500;
}

.detail-back:hover {
  color: var(--ref-brand-deep);
  text-decoration: underline;
}

.d-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
}

.service-overview {
  display: grid;
  gap: var(--space-6);
  padding: var(--space-6);
  box-shadow: none;
}

.d-media {
  min-width: 0;
}

.d-frame {
  aspect-ratio: 16 / 10;
  overflow: hidden;
  background: var(--ref-sand);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
}

.d-thumbs {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
  margin-top: var(--space-3);
}

.d-thumb {
  aspect-ratio: 1;
  padding: 0;
  overflow: hidden;
  background: var(--ref-sand);
  border: 2px solid transparent;
  border-radius: var(--radius-control);
}

.d-thumb.is-active {
  border-color: var(--ref-brand);
}

.d-info {
  min-width: 0;
  align-self: center;
}

.d-cat {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 500;
}

.d-desc {
  margin-top: var(--space-3);
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  white-space: pre-wrap;
}

.d-rating {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  margin-top: var(--space-4);
  color: var(--ref-brand-deep);
  font-size: var(--text-sm);
  font-weight: 600;
}

.d-rating span {
  color: var(--ref-muted);
  font-weight: 400;
}

.d-price-row {
  margin-top: var(--space-5);
  padding-top: var(--space-5);
  border-top: 1px solid var(--ref-line);
}

.d-price {
  display: flex;
  align-items: baseline;
  gap: var(--space-1);
}

.d-currency,
.d-unit {
  color: var(--ref-muted);
  font-size: var(--text-sm);
}

.d-amount {
  color: var(--ref-ink);
  font-size: var(--text-2xl);
  font-weight: 600;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}

.d-notice {
  margin-top: var(--space-4);
  padding: var(--space-3);
  color: var(--ref-brand-deep);
  background: color-mix(in srgb, var(--ref-brand) 7%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-brand) 24%, var(--ref-line));
  border-radius: var(--radius-control);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.d-card {
  padding: var(--space-6);
  box-shadow: none;
}

.d-card-heading {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
}

.d-card-heading > span {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.d-card-title {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 600;
  line-height: var(--leading-tight);
}

.d-card > .d-card-title {
  margin-bottom: var(--space-4);
}

.provider-link,
.keeper-link {
  width: 100%;
  color: inherit;
  text-align: left;
  background: transparent;
  border: 0;
}

.d-provider {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-4) 0;
  border-bottom: 1px solid var(--ref-line);
  transition: border-color var(--transition-fast);
}

.d-provider:hover {
  border-bottom-color: color-mix(in srgb, var(--ref-ink) 30%, var(--ref-line));
}

.d-avatar {
  display: grid;
  width: var(--space-12);
  height: var(--space-12);
  flex: 0 0 var(--space-12);
  place-items: center;
  color: var(--ref-ink);
  background: var(--ref-sand);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  font-size: var(--text-lg);
  font-weight: 600;
}

.d-provider-info,
.d-keeper-info {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: var(--space-1);
}

.d-provider-info strong,
.d-keeper-info strong {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.d-provider-info span,
.d-keeper-info span {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.d-arrow {
  color: var(--ref-muted);
  font-size: var(--text-xl);
}

.d-keepers {
  margin-top: var(--space-5);
}

.d-keepers h3 {
  margin-bottom: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.d-keeper-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-1) var(--space-2);
}

.d-keeper {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-2) 0;
  border-bottom: 1px solid var(--ref-line);
  transition: border-color var(--transition-fast);
}

.d-keeper:hover {
  border-bottom-color: color-mix(in srgb, var(--ref-ink) 30%, var(--ref-line));
}

.d-keeper-avatar {
  width: var(--control-height);
  height: var(--control-height);
  flex: 0 0 var(--control-height);
  overflow: hidden;
  background: var(--ref-sand);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-full);
}

.section-note {
  color: var(--ref-muted);
  font-size: var(--text-sm);
}

.inline-alert {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line));
  border-radius: var(--radius-control);
}

.d-empty-state {
  padding: var(--space-4);
}

.d-reviews {
  display: grid;
}

.d-review {
  padding: var(--space-4) 0;
  border-top: 1px solid var(--ref-line);
}

.d-review:first-child {
  padding-top: 0;
  border-top: 0;
}

.d-review header {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-bottom: var(--space-2);
  font-size: var(--text-xs);
}

.d-review-user {
  color: var(--ref-ink);
  font-weight: 600;
}

.d-review-stars {
  color: var(--ref-brand-deep);
}

.d-review time {
  margin-left: auto;
  color: var(--ref-muted);
}

.d-review > p {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.d-reply {
  margin-top: var(--space-3);
  padding: var(--space-3);
  color: var(--ref-ink-soft);
  background: var(--ref-sand);
  border-left: 2px solid var(--ref-line);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.d-reply strong {
  color: var(--ref-ink);
}

.text-break {
  overflow-wrap: anywhere;
  word-break: break-word;
}

.service-detail :deep(.page-header__title) {
  overflow-wrap: anywhere;
}

@media (min-width: 900px) {
  .service-overview {
    grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr);
  }
}

@media (max-width: 700px) {
  .service-overview,
  .d-card {
    padding: var(--space-4);
  }

  .d-keeper-list {
    grid-template-columns: 1fr;
  }
}

@media (prefers-reduced-motion: reduce) {
  .d-provider,
  .d-keeper {
    transition: none;
  }
}
</style>