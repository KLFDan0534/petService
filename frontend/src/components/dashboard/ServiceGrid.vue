<template>
  <div v-if="loading" class="catalog-grid" aria-label="服务加载中">
    <article v-for="index in 6" :key="index" class="service-card service-skeleton" aria-hidden="true">
      <div class="skeleton-media" />
      <div class="skeleton-body">
        <span />
        <span />
        <span />
      </div>
    </article>
  </div>

  <div v-else-if="normalizedServices.length" class="catalog-grid">
    <article v-for="service in normalizedServices" :key="service.id_wsh" class="service-card">
      <button
        class="service-media-button"
        type="button"
        :aria-label="`查看${service.name_wsh}详情`"
        @click="goDetail(service.id_wsh)"
      >
        <MediaWithFallback
          :src="service.firstImage"
          :fallback-src="localFallbackForService(service)"
          :alt="`${service.name_wsh}服务图片`"
          :placeholder="service.name_wsh"
        />
      </button>

      <div class="service-card-body">
        <div class="service-heading">
          <div>
            <span class="service-category">{{ categoryLabel(service) }}</span>
            <h3>{{ service.name_wsh }}</h3>
            <span v-if="service.merchant_name_wsh || service.distance_m_wsh != null" class="service-merchant">
              {{ service.merchant_name_wsh }}
              <em v-if="service.distance_m_wsh != null" class="service-distance">{{ formatServiceDistance(service.distance_m_wsh) }}</em>
            </span>
          </div>
          <div class="service-price">
            <strong>¥{{ formatMoney(service.price_wsh) }}</strong>
            <span>/ {{ unitLabel(service.unit_wsh) }}</span>
          </div>
        </div>

        <p>{{ service.description_wsh || '查看服务详情并选择适合爱宠的照护方案。' }}</p>

        <div class="service-actions">
          <button class="detail-link" type="button" @click="goDetail(service.id_wsh)">
            查看详情
          </button>
          <div class="service-actions-end">
            <FavoriteToggleButton
              v-if="authStore.isLoggedIn"
              class="btn-sm"
              :target-id="service.id_wsh"
              :target-type="FAVORITE_TARGET_TYPES.SERVICE"
              :show-text="false"
              :aria-label="`收藏${service.name_wsh}`"
            />
            <button class="book-link" type="button" @click="createOrder(service)">
              立即预约
            </button>
          </div>
        </div>
      </div>
    </article>
  </div>

  <div v-else class="empty-services">
    <AppIcon aria-hidden="true"><Service /></AppIcon>
    <h3>没有找到匹配的服务</h3>
    <p>调整关键词或服务分类后再试试。</p>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { Service } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useCategoryStore } from '@/stores/category'
import FavoriteToggleButton from '@/components/common/FavoriteToggleButton.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import { FAVORITE_TARGET_TYPES } from '@/constants/favorite'
import { unitLabel } from '@/domain/BookingUnit'
import { coverForService, localFallbackForService } from '@/data/localPhotos'
import { formatServiceDistance } from '@/composables/useServiceDistance'

// 服务卡片列表：只负责显示，不筛选、不请求数据
// 把父组件给的服务画成一张张卡片，别的都不管
const props = defineProps({
  // 已经筛好的服务列表
  services: { type: Array, default: () => [] },
  // 正在加载时显示占位骨架，这时候不显示「没有数据」
  loading: { type: Boolean, default: false },
})

const router = useRouter()
const authStore = useAuthStore()
const categoryStore = useCategoryStore()

// 给每个服务补一个封面图，模板里就不用反复算了
const normalizedServices = computed(() => props.services.map(service => ({
  ...service,
  firstImage: coverForService(service),
})))

// 取分类名的顺序：服务自带的 → 本地分类表 → 都查不到就写「宠物服务」
function categoryLabel(service) {
  return service.category_name_wsh || categoryStore.getCategoryName(service.category_id_wsh) || '宠物服务'
}

// 金额显示，数字不对就显示 --，不出现 NaN
function formatMoney(value) {
  const amount = Number(value)
  if (!Number.isFinite(amount)) return '--'
  return amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

// 点图片或「查看详情」都走这里，跳到服务详情页
function goDetail(serviceId) {
  router.push(`/services/${serviceId}`)
}

// 「立即预约」还是去详情页，只是多带一个 book=1
// 详情页看到这个参数就会自己把预约窗口打开
function createOrder(service) {
  if (!service?.id_wsh) return
  router.push({ path: `/services/${service.id_wsh}`, query: { book: '1' } })
}
</script>

<style scoped>
.catalog-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-6);
}

.service-card {
  display: flex;
  min-width: 0;
  flex-direction: column;
  overflow: hidden;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  transition: border-color var(--transition-fast);
}

.service-card:hover {
  border-color: color-mix(in srgb, var(--ref-ink) 24%, var(--ref-line));
}

.service-media-button {
  width: 100%;
  aspect-ratio: 16 / 10;
  padding: 0;
  overflow: hidden;
  background: var(--ref-sand);
  border: 0;
}

.service-card-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  padding: var(--space-4);
}

.service-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.service-heading > div:first-child {
  min-width: 0;
}

.service-category {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 500;
}

.service-merchant {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.service-distance {
  font-style: normal;
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 400;
  white-space: nowrap;
}

.service-distance::before {
  margin-right: var(--space-1);
  content: '·';
}

.service-heading h3 {
  margin-top: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 600;
  line-height: 1.3;
  text-wrap: balance;
}

.service-price {
  flex: 0 0 auto;
  color: var(--ref-ink);
  text-align: right;
}

.service-price strong,
.service-price span {
  display: block;
}

.service-price strong {
  font-size: var(--text-base);
  font-weight: 600;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

.service-price span {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.service-card-body > p {
  display: -webkit-box;
  min-height: 48px;
  margin: var(--space-3) 0 var(--space-4);
  overflow: hidden;
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.service-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-top: auto;
  padding-top: var(--space-3);
  border-top: 1px solid var(--ref-line);
}

.service-actions-end {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.detail-link {
  display: inline-flex;
  min-height: var(--control-height-xs);
  align-items: center;
  padding: 0;
  color: var(--ref-ink-soft);
  background: transparent;
  border: 0;
  font-size: var(--text-sm);
  font-weight: 500;
}

.detail-link:hover {
  color: var(--ref-ink);
  text-decoration: underline;
}

.book-link {
  display: inline-flex;
  min-height: var(--control-height-xs);
  align-items: center;
  padding: 0;
  color: var(--ref-brand-deep);
  background: transparent;
  border: 0;
  font-size: var(--text-sm);
  font-weight: 600;
  white-space: nowrap;
}

.book-link:hover {
  text-decoration: underline;
}

.empty-services {
  display: grid;
  min-height: 260px;
  place-items: center;
  align-content: center;
  gap: var(--space-2);
  padding: var(--space-8);
  color: var(--ref-muted);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  text-align: center;
}

.empty-services .el-icon {
  color: var(--ref-ink-soft);
  font-size: 28px;
}

.empty-services h3 {
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 600;
}

.service-skeleton {
  min-height: 360px;
}

.skeleton-media,
.skeleton-body span {
  background: var(--ref-sand);
}

.skeleton-media {
  aspect-ratio: 16 / 10;
}

.skeleton-body {
  display: grid;
  gap: var(--space-3);
  padding: var(--space-4);
}

.skeleton-body span {
  height: 12px;
  border-radius: var(--radius-xs);
}

.skeleton-body span:nth-child(1) { width: 58%; }
.skeleton-body span:nth-child(3) { width: 76%; }

@media (max-width: 980px) {
  .catalog-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .catalog-grid {
    grid-template-columns: 1fr;
    gap: var(--space-4);
  }

  .service-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .service-actions-end,
  .service-actions-end .btn {
    width: 100%;
  }

  .service-actions-end :deep(.favorite-toggle) {
    width: 44px;
    flex: 0 0 44px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .service-card {
    transition: none;
  }
}
</style>