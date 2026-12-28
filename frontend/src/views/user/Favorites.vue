<template>
  <div class="favorites-page section-stack">
    <PageHeader
      title="我的收藏"
      description="收藏的服务、门店与照护师会保留在这里，下次预约时可以直接从收藏进入。"
    >
      <dl class="favorites-summary" aria-label="收藏概览">
        <div>
          <dt>收藏总数</dt>
          <dd>{{ loading ? '--' : total }}</dd>
        </div>
      </dl>
      <router-link to="/profile" class="btn btn-secondary btn-sm">返回个人中心</router-link>
    </PageHeader>

    <section class="favorites-section" aria-label="收藏内容">
      <header class="section-heading">
        <div>
          <h2>收藏内容</h2>
          <p>按类型筛选，取消收藏后可随时重新添加。</p>
        </div>
      </header>

      <div class="type-tabs" role="tablist" aria-label="收藏类型">
        <button
          type="button"
          role="tab"
          :aria-selected="activeType === 'all'"
          class="btn btn-sm type-filter"
          :class="activeType === 'all' ? 'btn-primary' : 'btn-secondary'"
          @click="activeType = 'all'; handleTabChange()"
        >
          全部
        </button>
        <button
          v-for="type in favoriteTypes"
          :key="type.code_wsh"
          type="button"
          role="tab"
          :aria-selected="activeType === type.code_wsh"
          class="btn btn-sm type-filter"
          :class="activeType === type.code_wsh ? 'btn-primary' : 'btn-secondary'"
          @click="activeType = type.code_wsh; handleTabChange()"
        >
          {{ type.label_wsh }}
        </button>
      </div>

      <LoadingSpinner v-if="loading" text="正在加载收藏…" />

      <EmptyState
        v-else-if="loadError"
        icon="!"
        title="收藏加载失败"
        :description="loadError"
      >
        <button type="button" class="btn btn-primary" @click="retryLoad">重新加载</button>
      </EmptyState>

      <EmptyState
        v-else-if="!items.length"
        icon="收"
        :title="activeType === 'all' ? '还没有收藏' : '这个分类下还没有收藏'"
        description="浏览服务或门店时点收藏，之后就能在这里快速找回。"
      >
        <router-link to="/services" class="btn btn-primary">去发现服务</router-link>
        <button
          v-if="activeType !== 'all'"
          type="button"
          class="btn btn-secondary"
          @click="activeType = 'all'; handleTabChange()"
        >
          查看全部
        </button>
      </EmptyState>

      <template v-else>
        <div class="favorites-grid">
          <article
            v-for="item in items"
            :key="item.id_wsh"
            class="favorite-card"
            :class="{ 'is-removing': removingId === item.id_wsh }"
          >
            <button
              type="button"
              class="favorite-media"
              :aria-label="item.title_wsh || '查看详情'"
              @click="openDetail(item)"
            >
              <MediaWithFallback
                v-if="item.image_url_wsh"
                class="favorite-cover"
                :src="item.image_url_wsh"
                :alt="item.title_wsh || '收藏内容'"
                :placeholder="getTypeInitial(item.target_type_wsh)"
                :fallback-src="HERO_IMAGE"
              />
              <span v-else class="favorite-media__fallback">{{ getTypeInitial(item.target_type_wsh) }}</span>
            </button>

            <div class="favorite-body">
              <div class="favorite-tags">
                <span class="badge">{{ item.target_type_label_wsh || item.target_type_wsh || '收藏' }}</span>
                <span v-if="item.created_at_wsh" class="favorite-date">
                  收藏于 {{ formatLocalDate(item.created_at_wsh, '') }}
                </span>
              </div>
              <h3 class="favorite-name">
                <button type="button" class="favorite-name__button" @click="openDetail(item)">
                  {{ item.title_wsh || '未命名' }}
                </button>
              </h3>
              <p v-if="item.description_wsh" class="favorite-desc">{{ item.description_wsh }}</p>
              <dl v-if="item.primary_info_wsh || item.secondary_info_wsh" class="favorite-info">
                <dd v-if="item.primary_info_wsh">{{ item.primary_info_wsh }}</dd>
                <dd v-if="item.secondary_info_wsh">{{ item.secondary_info_wsh }}</dd>
              </dl>
              <footer class="favorite-foot">
                <p v-if="item.amount_wsh != null" class="favorite-price">
                  <span class="favorite-yen">¥</span>{{ formatAmount(item.amount_wsh) }}
                  <span v-if="item.amount_suffix_wsh" class="favorite-suffix">{{ item.amount_suffix_wsh }}</span>
                </p>
                <button
                  v-else
                  type="button"
                  class="btn btn-secondary btn-sm"
                  @click="openDetail(item)"
                >
                  查看
                </button>
                <button
                  type="button"
                  class="btn btn-secondary btn-sm favorite-remove"
                  :disabled="removingId === item.id_wsh"
                  @click="removeFavorite(item)"
                >
                  {{ removingId === item.id_wsh ? '处理中...' : '取消收藏' }}
                </button>
              </footer>
            </div>
          </article>
        </div>

        <PaginationBar
          v-model:page="currentPage"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[6, 12, 24]"
          :loading="loading"
          label="收藏列表分页"
          @update:page="handlePageChange"
        />
      </template>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { HERO_IMAGE } from '@/data/localPhotos'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import { useAppStore } from '@/stores/app'
import { getPage, getTypes, toggle } from '@/services/favoriteService'
import { formatLocalDate, formatMoney } from '@/utils/format'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import {
  DEFAULT_FAVORITE_PAGE_SIZE,
  FAVORITE_TARGET_TYPES,
  getFavoriteTargetTypeLabel,
  normalizeFavoriteTargetType,
} from '@/constants/favorite'

const router = useRouter()
const appStore = useAppStore()

const favoriteTypes = ref([])
const activeType = ref('all')
const items = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(DEFAULT_FAVORITE_PAGE_SIZE)
const loading = ref(true)
const loadError = ref('')
const removingId = ref(null)

const selectedType = computed(() => {
  return activeType.value === 'all' ? '' : normalizeFavoriteTargetType(activeType.value)
})

function errorMessage(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback
}

async function loadTypes() {
  try {
    const data = await getTypes()
    favoriteTypes.value = Array.isArray(data) ? data : []
  } catch {
    favoriteTypes.value = [
      { code_wsh: FAVORITE_TARGET_TYPES.MERCHANT, label_wsh: getFavoriteTargetTypeLabel(FAVORITE_TARGET_TYPES.MERCHANT) },
      { code_wsh: FAVORITE_TARGET_TYPES.KEEPER, label_wsh: getFavoriteTargetTypeLabel(FAVORITE_TARGET_TYPES.KEEPER) },
      { code_wsh: FAVORITE_TARGET_TYPES.SERVICE, label_wsh: getFavoriteTargetTypeLabel(FAVORITE_TARGET_TYPES.SERVICE) },
    ]
  }
}

async function loadFavorites(pageNo = currentPage.value) {
  loading.value = true
  loadError.value = ''
  try {
    const params = {
      page: pageNo,
      size: pageSize.value,
    }
    if (selectedType.value) {
      params.target_type_wsh = selectedType.value
    }
    const data = await getPage(params)
    items.value = data?.list || []
    total.value = Number(data?.total || 0)
    currentPage.value = Number(data?.page || pageNo)
    pageSize.value = Number(data?.size || pageSize.value)
  } catch (error) {
    items.value = []
    total.value = 0
    loadError.value = errorMessage(error, '加载收藏失败')
    appStore.addToast('加载收藏失败', 'error')
  } finally {
    loading.value = false
  }
}

function retryLoad() {
  loadFavorites(currentPage.value)
}

function handleTabChange() {
  currentPage.value = 1
  loadFavorites(1)
}

function handlePageChange(pageNo) {
  currentPage.value = pageNo
  loadFavorites(pageNo)
}

function openDetail(item) {
  if (item?.detail_url_wsh) {
    router.push(item.detail_url_wsh)
  }
}

function formatAmount(value) {
  const num = Number(value)
  return Number.isNaN(num) ? String(value ?? '') : formatMoney(num)
}

function getTypeInitial(type) {
  const label = getFavoriteTargetTypeLabel(type)
  return label ? label.charAt(0) : '⭐'
}

async function removeFavorite(item) {
  if (!item || removingId.value === item.id_wsh) return
  removingId.value = item.id_wsh
  try {
    const nextTotal = Math.max(total.value - 1, 0)
    const nextPages = Math.max(1, Math.ceil(nextTotal / pageSize.value))
    await toggle(item.target_id_wsh, item.target_type_wsh)
    appStore.addToast('已取消收藏', 'success')
    await loadFavorites(Math.min(currentPage.value, nextPages))
  } catch {
    appStore.addToast('取消收藏失败', 'error')
  } finally {
    removingId.value = null
  }
}

onMounted(async () => {
  await Promise.all([loadTypes(), loadFavorites(1)])
})
</script>

<style scoped>
.favorites-page {
  width: 100%;
}

.favorites-summary {
  margin: 0;
  padding: var(--space-2) var(--space-4);
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
}

.favorites-summary div {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
}

.favorites-summary dt {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.favorites-summary dd {
  margin: 0;
  color: var(--ref-ink);
  font-size: var(--text-xl);
  font-weight: 700;
  line-height: var(--leading-tight);
  font-variant-numeric: tabular-nums;
}

.favorites-section {
  display: grid;
  gap: var(--space-4);
}

.section-heading h2 {
  margin: 0;
  color: var(--ref-ink);
  font-size: var(--text-lg);
  line-height: var(--leading-tight);
}

.section-heading p {
  margin: var(--space-1) 0 0;
  color: var(--ref-muted);
  font-size: var(--text-sm);
}

.type-tabs {
  display: flex;
  gap: var(--space-2);
  overflow-x: auto;
  padding-bottom: var(--space-1);
  scrollbar-width: none;
}

.type-tabs::-webkit-scrollbar {
  display: none;
}

.type-filter {
  flex: 0 0 auto;
}

.favorites-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-4);
}

.favorite-card {
  display: flex;
  min-width: 0;
  flex-direction: column;
  overflow: hidden;
  background: var(--ref-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-sm);
}

.favorite-card.is-removing {
  opacity: 0.62;
}

.favorite-media {
  display: block;
  width: 100%;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  padding: 0;
  background: var(--ref-sand);
  border: 0;
  cursor: pointer;
}

.favorite-media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.favorite-media__fallback {
  display: grid;
  width: 100%;
  height: 100%;
  place-items: center;
  color: var(--ref-brand-deep);
  font-size: var(--text-2xl);
  font-weight: 700;
}

.favorite-body {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
}

.favorite-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  min-width: 0;
}

.favorite-date {
  margin-left: auto;
  overflow: hidden;
  color: var(--ref-muted);
  font-size: var(--text-xs);
  text-overflow: ellipsis;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.favorite-name {
  min-width: 0;
  margin: 0;
  font-size: var(--text-lg);
  line-height: var(--leading-tight);
}

.favorite-name__button {
  display: block;
  max-width: 100%;
  padding: 0;
  overflow-wrap: anywhere;
  color: var(--ref-ink);
  background: transparent;
  border: 0;
  font: inherit;
  font-weight: 600;
  text-align: left;
  cursor: pointer;
}

.favorite-name__button:hover {
  color: var(--ref-brand-deep);
}

.favorite-desc {
  display: -webkit-box;
  margin: 0;
  overflow: hidden;
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.favorite-info {
  display: grid;
  gap: var(--space-1);
  min-width: 0;
  margin: 0;
}

.favorite-info dd {
  margin: 0;
  overflow-wrap: anywhere;
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.favorite-foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-top: auto;
  padding-top: var(--space-3);
  border-top: 1px solid var(--ref-line);
}

.favorite-price {
  display: flex;
  align-items: baseline;
  gap: var(--space-1);
  min-width: 0;
  margin: 0;
  color: var(--ref-ink);
  font-size: var(--text-xl);
  font-weight: 700;
  line-height: var(--leading-tight);
  overflow-wrap: anywhere;
  font-variant-numeric: tabular-nums;
}

.favorite-yen {
  color: var(--ref-muted);
  font-size: var(--text-sm);
}

.favorite-suffix {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 400;
  white-space: nowrap;
}

.favorite-remove {
  margin-left: auto;
  color: var(--ref-danger);
}

.favorite-remove:hover:not(:disabled) {
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface));
  border-color: color-mix(in srgb, var(--ref-danger) 30%, var(--ref-line));
}

@media (max-width: 900px) {
  .favorites-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 620px) {
  .favorites-grid {
    grid-template-columns: 1fr;
  }
}
</style>
