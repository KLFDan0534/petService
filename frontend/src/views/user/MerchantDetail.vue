<template>
  <div class="page-shell merchant-detail">
    <nav class="breadcrumb" aria-label="面包屑">
      <router-link to="/dashboard">首页</router-link>
      <span aria-hidden="true">/</span>
      <router-link to="/merchants">门店</router-link>
      <span aria-hidden="true">/</span>
      <span>{{ merchant?.name_wsh || '门店详情' }}</span>
    </nav>

    <div v-if="loading" class="loading" role="status">
      <LoadingSpinner />
      <span>正在加载门店信息</span>
    </div>

    <div v-else-if="error" class="empty-state md-empty-page" role="alert">
      <div class="icon" aria-hidden="true">!</div>
      <h3>门店加载失败</h3>
      <p>{{ error }}</p>
      <button type="button" class="btn btn-primary" @click="retry">重新加载</button>
    </div>

    <div v-else-if="notFound" class="empty-state md-empty-page" role="status">
      <div class="icon" aria-hidden="true">空</div>
      <h3>门店不存在</h3>
      <p>没有找到该商家的信息，它可能已下线或链接有误。</p>
      <button type="button" class="btn btn-primary" @click="goBack">返回门店列表</button>
    </div>

    <template v-else-if="merchant">
      <PageHeader
        :title="merchant.name_wsh || '门店详情'"
        :description="merchant.description_wsh || '查看门店信息、资质、营业时间与服务项目。'"
      >
        <button
          type="button"
          class="btn btn-outline"
          :disabled="favoriteLoading || favoriteToggling"
          @click="handleToggleFavorite"
        >
          <el-icon><Star /></el-icon>
          <span>{{ isFavorited ? '已收藏' : '收藏' }}</span>
        </button>
        <button type="button" class="btn btn-primary" @click="goToOwnerHome">联系商家</button>
        <button type="button" class="btn btn-outline" @click="goBack">返回列表</button>
      </PageHeader>

      <div class="stat-grid" aria-label="门店概览">
        <div class="stat-card">
          <p class="stat-value">{{ Number(merchant.rating_wsh || 0).toFixed(1) }}</p>
          <p class="stat-label">综合评分</p>
        </div>
        <div class="stat-card">
          <p class="stat-value">{{ statusLabel }}</p>
          <p class="stat-label">审核状态</p>
        </div>
        <div class="stat-card">
          <p class="stat-value">{{ services.length }}</p>
          <p class="stat-label">可预约服务</p>
        </div>
        <div class="stat-card">
          <p class="stat-value">{{ ratings.length }}</p>
          <p class="stat-label">用户评价</p>
        </div>
      </div>

      <section class="detail-section" aria-labelledby="merchant-overview">
        <h2 id="merchant-overview">门店概况</h2>
        <div class="overview-grid">
          <div class="overview-media">
            <MediaWithFallback
              :src="merchant.business_license_wsh"
              :alt="`${merchant.name_wsh || '门店'}的照片`"
              :placeholder="merchant.name_wsh"
            />
          </div>
          <div class="card overview-info">
            <div class="badge-row">
              <span :class="['badge', statusBadge]">{{ statusLabel }}</span>
              <span :class="['badge', getStatusBadge(MerchantStoreMode, merchant.store_mode_wsh)]">
                {{ getStatusLabel(MerchantStoreMode, merchant.store_mode_wsh) }}
              </span>
              <span :class="['badge', getStatusBadge(MerchantStoreStatus, merchant.store_status_wsh)]">
                {{ getStatusLabel(MerchantStoreStatus, merchant.store_status_wsh) }}
              </span>
            </div>
            <dl class="info-list">
              <div>
                <dt>地址</dt>
                <dd>{{ merchant.address_wsh || '地址待补充' }}</dd>
              </div>
              <div>
                <dt>联系电话</dt>
                <dd>{{ merchant.phone_wsh || '未公开' }}</dd>
              </div>
              <div>
                <dt>负责人</dt>
                <dd class="owner-cell">
                  <MediaWithFallback
                    v-if="merchant.owner_avatar_wsh"
                    class="owner-avatar"
                    :src="normalizeMediaUrl(merchant.owner_avatar_wsh)"
                    :alt="`${merchant.owner_name_wsh || '店主'}的头像`"
                    :placeholder="merchant.owner_name_wsh || '店'"
                  />
                  <span v-else class="owner-avatar owner-avatar--fallback">{{ (merchant.owner_name_wsh || '店').charAt(0) }}</span>
                  <button v-if="ownerHomeId" type="button" class="link-button" @click="goToOwnerHome">
                    {{ merchant.owner_name_wsh || '-' }}
                  </button>
                  <span v-else>{{ merchant.owner_name_wsh || '-' }}</span>
                </dd>
              </div>
              <div>
                <dt>营业模式</dt>
                <dd>{{ getStatusLabel(MerchantStoreMode, merchant.store_mode_wsh) }}</dd>
              </div>
              <div v-if="merchant.created_at_wsh">
                <dt>入驻时间</dt>
                <dd>{{ formatDate(merchant.created_at_wsh) }}</dd>
              </div>
            </dl>
          </div>
        </div>
      </section>

      <section class="detail-section" aria-labelledby="merchant-qualifications">
        <div class="section-heading">
          <div>
            <h2 id="merchant-qualifications">资质核验</h2>
            <p>平台逐项核验门店提交的证件，状态实时同步。</p>
          </div>
          <span class="badge">{{ qualifications.length }} 项</span>
        </div>
        <div v-if="qualifications.length" class="card list-card">
          <div v-for="qualification in qualifications" :key="qualification.id_wsh" class="qualification-row">
            <div class="qualification-copy">
              <strong>{{ qualification.title_wsh }}</strong>
              <div v-if="parseImages(qualification.file_url_wsh).length" class="qualification-thumbs">
                <MediaWithFallback
                  v-for="url in parseImages(qualification.file_url_wsh)"
                  :key="url"
                  class="qualification-thumb"
                  :src="url"
                  :alt="qualification.title_wsh"
                  :placeholder="qualification.title_wsh"
                />
              </div>
            </div>
            <span :class="['badge', qualificationBadge(qualification.status_wsh)]">
              {{ qualificationStatusText(qualification.status_wsh) }}
            </span>
          </div>
        </div>
        <EmptyState
          v-else
          icon="证"
          title="暂未上传资质证明"
          description="该门店尚未上传资质证明，建议先咨询客服再下单。"
        />
      </section>

      <section class="detail-section" aria-labelledby="merchant-hours">
        <div class="section-heading">
          <div>
            <h2 id="merchant-hours">营业时间</h2>
            <p>到店前可先核对当天营业时段。</p>
          </div>
        </div>
        <div v-if="hours.length" class="card hours-list">
          <div v-for="hour in hours" :key="hour.day_of_week_wsh" class="hours-row">
            <span>{{ dayLabels[hour.day_of_week_wsh] || `周${hour.day_of_week_wsh}` }}</span>
            <span v-if="Number(hour.is_closed_wsh) === 1" class="muted">休息</span>
            <span v-else class="tabular">{{ formatTime(hour.open_time_wsh) }} - {{ formatTime(hour.close_time_wsh) }}</span>
          </div>
        </div>
        <EmptyState v-else icon="时" title="暂无营业时间" description="该商家还没有公布营业时间。" />
      </section>

      <section class="detail-section" aria-labelledby="merchant-services">
        <div class="section-heading">
          <div>
            <h2 id="merchant-services">服务项目</h2>
            <p>价格以商家实际确认为准。</p>
          </div>
          <span class="badge">{{ services.length }} 项</span>
        </div>
        <div v-if="services.length" class="service-list">
          <article v-for="service in services" :key="service.id_wsh" class="card service-row">
            <div class="service-main">
              <MediaWithFallback
                class="service-image"
                :src="parseImages(service.images_wsh)[0]"
                :alt="service.name_wsh"
                :placeholder="service.name_wsh || '服'"
                :fallback-src="localFallbackForService(service)"
              />
              <div class="service-copy">
                <strong>{{ service.name_wsh }}</strong>
                <span class="muted">{{ service.category_name_wsh || service.type_wsh || '照护服务' }}</span>
                <p v-if="service.description_wsh">{{ service.description_wsh }}</p>
              </div>
            </div>
            <div class="md-service-action">
              <span class="price">¥{{ money(service.price_wsh) }}<small>/{{ unitLabel(service.unit_wsh) }}</small></span>
              <button
                type="button"
                class="btn btn-primary btn-sm"
                :disabled="bookDisabled"
                @click="bookService(service)"
              >
                {{ isOpen ? '预约' : '休息中·可预约' }}
              </button>
            </div>
          </article>
        </div>
        <EmptyState v-else icon="服" title="暂无服务" description="该商家还没有上架服务项目。" />
      </section>

      <section class="detail-section" aria-labelledby="merchant-ratings">
        <div class="section-heading">
          <div>
            <h2 id="merchant-ratings">用户评价</h2>
            <p>查看用户对门店服务的真实反馈。</p>
          </div>
          <span class="badge">{{ ratings.length }} 条</span>
        </div>
        <div v-if="ratings.length" class="card rating-list">
          <article v-for="rating in ratings" :key="rating.id_wsh" class="rating-row">
            <div class="rating-head">
              <strong>用户 #{{ rating.user_id_wsh }}</strong>
              <span class="rating-stars" :aria-label="`${rating.score_wsh || 0} 星`">{{ renderStars(rating.score_wsh) }}</span>
              <span class="muted">{{ formatDate(rating.created_at_wsh) }}</span>
            </div>
            <p v-if="rating.content_wsh" class="rating-content">{{ rating.content_wsh }}</p>
            <div v-if="rating.reply_wsh" class="merchant-reply">
              <strong>商家回复</strong>
              <span>{{ rating.reply_wsh }}</span>
            </div>
          </article>
        </div>
        <EmptyState v-else icon="评" title="暂无评价" description="还没有用户留下评价。" />
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Star } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { useMerchantDetail } from '@/composables/useMerchantDetail'
import { useFavoriteState } from '@/composables/useFavoriteState'
import { FAVORITE_TARGET_TYPES } from '@/constants/favorite'
import {
  MerchantStoreMode,
  MerchantStoreStatus,
  getStatusBadge,
  getStatusLabel,
} from '@/constants/statusMaps'
import { unitLabel } from '@/domain/BookingUnit'
import { normalizeMediaUrl, parseImages } from '@/utils/media'
import { localFallbackForService } from '@/data/localPhotos'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import PageHeader from '@/components/common/PageHeader.vue'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()

const {
  loading,
  error,
  notFound,
  merchant,
  services,
  hours,
  ratings,
  qualifications,
  statusLabel,
  statusBadge,
  dayLabels,
  load,
  retry,
} = useMerchantDetail(() => route.params.id)

const favoriteTargetId = computed(() => Number(route.params.id))
const {
  isFavorited,
  loading: favoriteLoading,
  toggling: favoriteToggling,
  toggle: toggleFavoriteState,
} = useFavoriteState(favoriteTargetId, FAVORITE_TARGET_TYPES.MERCHANT)

const isOpen = computed(() => Number(merchant.value?.store_status_wsh) === 1)
const futureBookable = computed(() => Number(merchant.value?.future_booking_enabled_wsh) === 1)
const ownerHomeId = computed(() => merchant.value?.owner_keeper_id_wsh || null)
const bookDisabled = computed(() => !futureBookable.value)

watch(() => route.params.id, load, { immediate: true })

function renderStars(score) {
  const count = Math.min(5, Math.max(0, Math.round(Number(score) || 0)))
  return '★'.repeat(count) + '☆'.repeat(5 - count)
}

function money(value) {
  return Number(value || 0).toFixed(2)
}

function formatDate(value) {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? String(value).slice(0, 10) : date.toLocaleDateString('zh-CN')
}

function formatTime(value) {
  return value ? String(value).slice(0, 5) : '-'
}

function qualificationStatusText(status) {
  return { approved: '已认证', pending: '审核中', rejected: '未通过' }[status] || '待核验'
}

function qualificationBadge(status) {
  return {
    approved: 'badge-success',
    pending: 'badge-warning',
    rejected: 'badge-danger',
  }[status] || 'badge-secondary'
}

async function handleToggleFavorite() {
  if (!authStore.isLoggedIn) {
    appStore.showLoginPrompt = true
    return
  }
  try {
    await toggleFavoriteState()
    appStore.addToast(isFavorited.value ? '已收藏' : '已取消收藏', 'success')
  } catch {
    appStore.addToast('操作失败，请稍后重试', 'error')
  }
}

function bookService(service) {
  if (!futureBookable.value) {
    appStore.addToast('该商家未开放未来预约', 'info')
    return
  }
  router.push({ path: `/services/${service.id_wsh}`, query: { book: '1' } })
}

function goToOwnerHome() {
  if (!authStore.isLoggedIn) {
    appStore.showLoginPrompt = true
    return
  }
  if (!ownerHomeId.value) {
    appStore.addToast('该商家暂未开通店主主页', 'info')
    return
  }
  router.push(`/keepers/${ownerHomeId.value}`)
}

function goBack() {
  router.push('/merchants')
}
</script>

<style scoped>
.merchant-detail {
  padding: var(--space-4) 0 var(--space-12);
}

.breadcrumb {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  margin-bottom: var(--space-5);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.breadcrumb a {
  color: var(--ref-muted);
}

.breadcrumb a:hover {
  color: var(--ref-ink);
}

.stat-grid {
  margin-bottom: var(--space-8);
}

.detail-section {
  margin-top: var(--space-8);
}

.detail-section > h2,
.section-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 700;
  line-height: var(--leading-tight);
}

.section-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}

.section-heading p {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.overview-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(0, 1fr);
  gap: var(--space-4);
  margin-top: var(--space-4);
}

.overview-media {
  min-height: 300px;
  overflow: hidden;
  background: var(--ref-sand);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.overview-media :deep(.media-image),
.overview-media :deep(.media-placeholder) {
  width: 100%;
  height: 100%;
}

.overview-media :deep(.media-image) {
  object-fit: cover;
}

.badge-row {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.info-list {
  display: grid;
  gap: var(--space-3);
  margin-top: var(--space-5);
}

.info-list > div {
  display: grid;
  grid-template-columns: 88px minmax(0, 1fr);
  gap: var(--space-3);
  padding-top: var(--space-3);
  border-top: 1px solid var(--ref-line);
}

.info-list dt {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.info-list dd {
  min-width: 0;
  color: var(--ref-ink-soft);
  overflow-wrap: anywhere;
}

.owner-cell {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.owner-avatar {
  width: 28px;
  height: 28px;
  flex: 0 0 28px;
  overflow: hidden;
  border-radius: var(--radius-full);
}

.owner-avatar--fallback {
  display: grid;
  place-items: center;
  color: var(--ref-brand-deep);
  background: var(--ref-cream);
  font-size: var(--text-xs);
  font-weight: 700;
}

.link-button {
  padding: 0;
  color: var(--ref-brand-deep);
  background: transparent;
  border: 0;
  font-weight: 600;
}

.list-card {
  padding-block: 0;
}

.qualification-row,
.hours-row,
.service-row,
.rating-row {
  border-top: 1px solid var(--ref-line);
}

.qualification-row:first-child,
.hours-row:first-child,
.service-row:first-child,
.rating-row:first-child {
  border-top: 0;
}

.qualification-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-4) 0;
}

.qualification-copy {
  display: grid;
  gap: var(--space-2);
  min-width: 0;
}

.qualification-thumbs {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.qualification-thumb {
  width: 56px;
  height: 56px;
  overflow: hidden;
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-xs);
}

.hours-list {
  padding-block: var(--space-1);
}

.hours-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-3) 0;
}

.service-list {
  display: grid;
  gap: var(--space-3);
}

.service-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  border-top: 0;
  box-shadow: none;
}

.service-main {
  display: flex;
  align-items: flex-start;
  gap: var(--space-4);
  min-width: 0;
}

.service-image {
  width: 72px;
  height: 72px;
  flex: 0 0 72px;
  overflow: hidden;
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
}

.service-copy {
  display: grid;
  gap: var(--space-1);
  min-width: 0;
}

.service-copy strong {
  color: var(--ref-ink);
  font-size: var(--text-base);
}

.service-copy p {
  margin-top: var(--space-1);
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
}

.md-service-action {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: var(--space-2);
  flex: 0 0 auto;
}

.price {
  color: var(--ref-brand-deep);
  font-size: var(--text-lg);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.price small {
  margin-left: 2px;
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 400;
}

.rating-list {
  padding-block: var(--space-1);
}

.rating-row {
  padding: var(--space-4) 0;
}

.rating-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2) var(--space-3);
}

.rating-stars {
  color: var(--ref-brand);
  letter-spacing: 2px;
}

.rating-content {
  margin-top: var(--space-2);
  color: var(--ref-ink-soft);
  line-height: var(--leading-relaxed);
}

.merchant-reply {
  display: grid;
  gap: var(--space-1);
  margin-top: var(--space-3);
  padding: var(--space-3);
  color: var(--ref-ink-soft);
  background: var(--ref-cream);
  border-left: 2px solid var(--ref-line);
  border-radius: 0 var(--radius-control) var(--radius-control) 0;
}

.merchant-reply strong {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.muted {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.tabular {
  font-variant-numeric: tabular-nums;
}

@media (max-width: 800px) {
  .overview-grid {
    grid-template-columns: 1fr;
  }

  .service-row {
    align-items: stretch;
    flex-direction: column;
  }

  .md-service-action {
    align-items: center;
    flex-direction: row;
    justify-content: space-between;
  }
}

@media (max-width: 560px) {
  .info-list > div {
    grid-template-columns: 1fr;
    gap: var(--space-1);
  }
}
</style>
