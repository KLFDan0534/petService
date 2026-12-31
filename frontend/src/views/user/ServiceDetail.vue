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

        <PageHeader :title="service.name_wsh" />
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
          <div class="d-info-top">
            <span class="d-cat">{{ service.category_name_wsh || '未分类' }}</span>
            <div class="d-info-actions">
              <button
                v-if="service.merchant_id_wsh"
                type="button"
                class="btn btn-secondary btn-sm d-contact-btn"
                :disabled="contactingCs"
                @click="contactMerchantService(service.merchant_id_wsh)"
              >
                <HeadsetIcon :size="16" :stroke-width="2.2" aria-hidden="true" />
                {{ contactingCs ? '正在接入…' : '联系客服' }}
              </button>
              <router-link
                v-if="service.merchant_id_wsh"
                :to="{ name: 'MerchantDetail', params: { id: service.merchant_id_wsh } }"
                class="d-merchant-icon"
                :aria-label="`进入商家 ${service.merchant_name_wsh || '首页'}`"
                :title="`${service.merchant_name_wsh || '进入商家'}主页`"
              >
                <StoreIcon :size="18" :stroke-width="2.2" aria-hidden="true" />
              </router-link>
            </div>
          </div>
          <p class="d-desc text-break">{{ service.description_wsh || '暂无服务描述' }}</p>

          <div class="d-price-row">
            <p class="d-price">
              <span class="d-currency">¥</span>
              <span class="d-amount">{{ money(service.price_wsh) }}</span>
              <span class="d-unit">/ {{ unitLabel(service.unit_wsh) }}</span>
            </p>
            <div class="d-actions">
              <button ref="bookButtonEl" type="button" class="btn btn-primary btn-lg" @click="createOrder">立即预约</button>
              <FavoriteToggleButton
                class="btn-sm"
                :target-id="service.id_wsh"
                :target-type="FAVORITE_TARGET_TYPES.SERVICE"
              />
            </div>
          </div>

          <p v-if="bookableReasonText" class="d-notice" role="status">{{ bookableReasonText }}</p>
        </div>
      </section>

      <section class="card d-card" aria-label="服务评论">
        <div class="d-card-heading">
          <h2 class="d-card-title">服务评论（{{ comments.length }}）</h2>
        </div>

        <LoadingSpinner v-if="commentsLoading" text="正在加载评论…" />

        <EmptyState
          v-else-if="!comments.length"
          icon="评"
          title="暂无评论"
          description="用户完成服务后的评价会显示在这里。"
        />

        <ul v-else class="d-comments">
          <li v-for="c in pagedComments" :key="c.id_wsh" class="d-comment">
            <div class="d-comment__head">
              <span class="d-comment__avatar" aria-hidden="true">
                <img v-if="c.user_avatar_wsh" :src="normalizeMediaUrl(c.user_avatar_wsh)" alt="">
                <template v-else>{{ (c.user_nickname_wsh || '匿').slice(0, 1) }}</template>
              </span>
              <div class="d-comment__meta">
                <strong>{{ c.user_nickname_wsh || '匿名用户' }}</strong>
                <span class="d-comment__stars" :aria-label="`${Number(c.score_wsh) || 0} 分`">
                  {{ '★'.repeat(Math.min(5, Math.max(0, Number(c.score_wsh) || 0))) }}{{ '☆'.repeat(Math.max(0, 5 - (Number(c.score_wsh) || 0))) }}
                </span>
              </div>
              <time class="d-comment__time">{{ formatDateTime(c.created_at_wsh) }}</time>
            </div>
            <p v-if="c.content_wsh" class="d-comment__content">{{ c.content_wsh }}</p>
            <div v-if="c.reply_wsh" class="d-comment__reply">
              <strong>商家回复</strong>
              <p>{{ c.reply_wsh }}</p>
            </div>
          </li>
        </ul>
      <PaginationBar
        :page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="pageSizes"
        label="评论列表分页"
        @update:page="setPage"
        @update:page-size="setPageSize"
      />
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
import { HeadsetIcon, StoreIcon } from 'lucide-vue-next'
import { getServiceComments, getServiceDetail } from '@/api/service'
import { unitLabel } from '@/domain/BookingUnit'
import { formatDateTime, formatMoney } from '@/utils/format'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'
import { normalizeMediaUrl } from '@/utils/media'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { useMerchantCs } from '@/composables/useMerchantCs'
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
const { contacting: contactingCs, contactMerchantService } = useMerchantCs()

const service = ref(null)
const loading = ref(true)
const loadError = ref(null)
const showBookingDialog = ref(false)
const bookButtonEl = ref(null)
const mediaList = ref([])
const activeIndex = ref(0)
const comments = ref([])
const { currentPage, pageSize, pageSizes, total, paged: pagedComments, setPage, setPageSize } = usePagination(comments)
const commentsLoading = ref(false)

let requestSequence = 0
let commentsSequence = 0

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

function setActive(index) {
  if (index >= 0 && index < mediaList.value.length) activeIndex.value = index
}

async function loadDetail() {
  const requestId = ++requestSequence
  loading.value = true
  loadError.value = null
  service.value = null
  mediaList.value = []
  activeIndex.value = 0
  comments.value = []
  commentsLoading.value = false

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
    void loadComments(route.params.id)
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

async function loadComments(serviceId) {
  const requestId = ++commentsSequence
  commentsLoading.value = true
  try {
    const response = await getServiceComments(serviceId)
    if (requestId !== commentsSequence) return
    if (response?.code === 200 && Array.isArray(response.data)) {
      comments.value = response.data
    }
  } catch {
    if (requestId !== commentsSequence) return
    comments.value = []
  } finally {
    if (requestId === commentsSequence) commentsLoading.value = false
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
  margin-top: var(--space-4);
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

.d-info-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}

.d-cat {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 500;
}

.d-info-actions {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.d-contact-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.d-merchant-icon {
  display: grid;
  width: 32px;
  height: 32px;
  flex: 0 0 32px;
  place-items: center;
  color: var(--ref-ink-soft);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  transition: color var(--transition-fast), border-color var(--transition-fast);
}

.d-merchant-icon:hover {
  color: var(--ref-brand-deep);
  border-color: var(--ref-brand);
}

.d-comments {
  display: grid;
  gap: var(--space-4);
  margin-top: var(--space-4);
  padding: 0;
  list-style: none;
}

.d-comment {
  padding-bottom: var(--space-4);
  border-bottom: 1px solid var(--ref-line);
}

.d-comment:last-child {
  padding-bottom: 0;
  border-bottom: 0;
}

.d-comment__head {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.d-comment__avatar {
  display: grid;
  width: 32px;
  height: 32px;
  flex: 0 0 32px;
  place-items: center;
  overflow: hidden;
  color: var(--ref-brand-deep);
  background: var(--ref-sand);
  border-radius: var(--radius-full);
  font-size: var(--text-xs);
  font-weight: 700;
}

.d-comment__avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.d-comment__meta {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 2px;
}

.d-comment__meta strong {
  color: var(--ref-ink);
  font-size: var(--text-sm);
}

.d-comment__stars {
  color: var(--ref-brand);
  font-size: var(--text-xs);
  letter-spacing: 0.05em;
}

.d-comment__time {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
}

.d-comment__content {
  margin-top: var(--space-2);
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  white-space: pre-wrap;
}

.d-comment__reply {
  margin-top: var(--space-2);
  padding: var(--space-3);
  background: var(--ref-cream);
  border-radius: var(--radius-control);
  font-size: var(--text-xs);
}

.d-comment__reply strong {
  color: var(--ref-ink);
}

.d-comment__reply p {
  margin-top: var(--space-1);
  color: var(--ref-ink-soft);
  line-height: var(--leading-relaxed);
}

.d-desc {
  margin-top: var(--space-3);
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  white-space: pre-wrap;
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

.provider-link {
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

.d-provider-info {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: var(--space-1);
}

.d-provider-info strong {
  color: var(--ref-ink);
  font-size: var(--text-sm);
  font-weight: 600;
}

.d-provider-info span {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.d-arrow {
  color: var(--ref-muted);
  font-size: var(--text-xl);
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
}

@media (prefers-reduced-motion: reduce) {
  .d-provider {
    transition: none;
  }
}
</style>