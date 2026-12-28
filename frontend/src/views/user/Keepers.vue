<template>
  <div class="keepers-page section-stack">
    <PageHeader
      title="照护师"
      :description="headerDescription"
    >
      <router-link to="/merchants" class="btn btn-secondary">按门店浏览</router-link>
    </PageHeader>

    <dl class="stat-grid keeper-stats" aria-label="照护师概览">
      <div class="stat-card kp-fact">
        <dt class="stat-label">照护师总数</dt>
        <dd class="stat-value">{{ loading ? '--' : keepers.length }}</dd>
      </div>
      <div class="stat-card kp-fact">
        <dt class="stat-label">当前可接单</dt>
        <dd class="stat-value">{{ loading ? '--' : availableCount }}</dd>
      </div>
    </dl>

    <section class="card card--quiet keeper-filters" aria-label="筛选照护师">
      <div class="toolbar keeper-toolbar">
        <div class="toolbar__group keeper-toolbar__main">
          <label class="search-field">
            <AppIcon aria-hidden="true"><Search /></AppIcon>
            <span class="sr-only">搜索照护师</span>
            <input
              v-model="keyword"
              type="search"
              placeholder="搜索姓名、门店或擅长方向"
              autocomplete="off"
              :disabled="loading"
            >
            <button
              v-if="keyword"
              type="button"
              aria-label="清除搜索"
              :disabled="loading"
              @click="keyword = ''"
            >
              <AppIcon aria-hidden="true"><Close /></AppIcon>
            </button>
          </label>

          <div class="toolbar__group" role="group" aria-label="排序方式">
            <button
              v-for="option in SORTS"
              :key="option.key"
              type="button"
              class="btn btn-sm"
              :class="sort === option.key ? 'btn-primary' : 'btn-secondary'"
              :aria-pressed="sort === option.key"
              :disabled="loading"
              @click="sort = option.key"
            >
              {{ option.label }}
            </button>
          </div>

          <button
            type="button"
            class="btn btn-sm"
            :class="availableOnly ? 'btn-primary' : 'btn-secondary'"
            :aria-pressed="availableOnly"
            :disabled="loading"
            @click="availableOnly = !availableOnly"
          >
            只看可接单
          </button>
        </div>

        <button
          v-if="hasFilters"
          type="button"
          class="btn btn-secondary btn-sm"
          :disabled="loading"
          @click="clearFilters"
        >
          重置筛选
        </button>
      </div>
    </section>

    <section aria-label="照护师名录">
      <LoadingSpinner v-if="loading" text="正在加载照护师…" />

      <EmptyState
        v-else-if="error"
        icon="!"
        title="照护师名录加载失败"
        :description="error"
      >
        <button class="btn btn-primary" type="button" @click="loadKeepers">重新加载</button>
      </EmptyState>

      <div v-else-if="visible.length" class="kp-grid">
        <article
          v-for="(keeper, index) in visible"
          :key="keeper.id_wsh"
          class="card card--quiet kp-card"
          role="button"
          tabindex="0"
          :aria-label="`查看 ${keeper.name_wsh || '照护师'} 主页`"
          @click="goDetail(keeper)"
          @keydown.enter="goDetail(keeper)"
          @keydown.space.prevent="goDetail(keeper)"
        >
          <div class="kp-top-row">
            <MediaWithFallback
              class="kp-media"
              :src="keeper.avatar_wsh"
              :alt="`${keeper.name_wsh || '照护师'}的照片`"
              :placeholder="keeper.name_wsh"
              :fallback-src="KEEPER_AVATARS[index % KEEPER_AVATARS.length]"
            />
            <div class="kp-body">
              <div class="kp-headline">
                <div class="kp-name-wrap">
                  <h2 class="kp-name">{{ keeper.name_wsh || '照护师' }}</h2>
                  <p class="kp-merchant">{{ keeper.merchant_name_wsh || '待分配门店' }}</p>
                </div>
                <span
                  class="badge tag-pill"
                  :class="isAvailable(keeper) ? 'badge-primary' : ''"
                >
                  {{ availabilityLabel(keeper) }}
                </span>
              </div>

              <div class="kp-rating">
                <span aria-hidden="true">★</span>
                <b>{{ Number(keeper.rating_wsh || 0).toFixed(1) }}</b>
              </div>

              <dl class="kp-facts-grid">
                <div class="kp-fact2">
                  <dt>经验</dt>
                  <dd>{{ keeper.experience_years_wsh || 0 }} 年</dd>
                </div>
                <div class="kp-fact2">
                  <dt>在照护</dt>
                  <dd>{{ currentLabel(keeper) }}</dd>
                </div>
                <div class="kp-fact2">
                  <dt>完成率</dt>
                  <dd>{{ percentLabel(keeper) }}</dd>
                </div>
              </dl>
            </div>
          </div>

          <p v-if="keeper.bio_wsh" class="kp-bio">{{ keeper.bio_wsh }}</p>

          <div class="kp-foot">
            <span class="kp-price">
              <template v-if="keeper.min_price_wsh">
                <span>¥</span>{{ money(keeper.min_price_wsh) }}<small> 起</small>
              </template>
              <small v-else>价格见服务</small>
            </span>
            <div class="kp-actions" @click.stop @keydown.stop>
              <button type="button" class="btn btn-secondary btn-sm" @click="goDetail(keeper)">查看主页</button>
              <button type="button" class="btn btn-primary btn-sm" @click="goToMerchant(keeper)">选择服务</button>
            </div>
          </div>
        </article>
      </div>

      <EmptyState
        v-else
        icon="空"
        title="没有符合条件的照护师"
        description="试试清空搜索词，或关闭「只看可接单」。"
      >
        <button type="button" class="btn btn-secondary" @click="clearFilters">清空筛选</button>
      </EmptyState>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Close, Search } from '@element-plus/icons-vue'
import { getKeepers } from '@/api/keeper'
import { KEEPER_AVATARS } from '@/data/localPhotos'
import { formatMoney } from '@/utils/format'
import AppIcon from '@/components/common/AppIcon.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import PageHeader from '@/components/common/PageHeader.vue'

const router = useRouter()
const keepers = ref([])
const loading = ref(true)
const error = ref('')
const keyword = ref('')
const sort = ref('rating')
const availableOnly = ref(false)
let requestSequence = 0

const SORTS = [
  { key: 'rating', label: '评分优先' },
  { key: 'experience', label: '经验优先' },
]

function isFull(keeper) {
  const max = Number(keeper.max_pets_wsh || 0)
  const current = Number(keeper.current_pets_wsh || 0)
  return Boolean(max && current >= max)
}

function isAvailable(keeper) {
  return Number(keeper.status_wsh) === 1 && !isFull(keeper)
}

function availabilityLabel(keeper) {
  if (Number(keeper.status_wsh) !== 1) {
    return ({ 3: '离线', 4: '忙碌' })[keeper.status_wsh] || '暂停接单'
  }
  return isFull(keeper) ? '已满位' : '可接单'
}

function currentLabel(keeper) {
  const max = Number(keeper.max_pets_wsh || 0)
  const current = Number(keeper.current_pets_wsh || 0)
  return max ? `${current} / ${max}` : String(current)
}

function percentLabel(keeper) {
  const value = keeper.completion_rate_wsh
  return value == null ? '-' : `${Number(value)}%`
}

function money(value) {
  return formatMoney(value)
}

const availableCount = computed(() => keepers.value.filter(isAvailable).length)
const hasFilters = computed(() => Boolean(keyword.value || availableOnly.value))
const headerDescription = computed(() => {
  if (loading.value) return '正在加载照护师资料…'
  return `共 ${keepers.value.length} 位照护师，其中 ${availableCount.value} 位当前可接单。`
})

const visible = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  let list = keepers.value.filter(keeper => {
    if (availableOnly.value && !isAvailable(keeper)) return false
    if (!kw) return true
    return [keeper.name_wsh, keeper.merchant_name_wsh, keeper.bio_wsh]
      .some(value => String(value || '').toLowerCase().includes(kw))
  })
  if (sort.value === 'rating') {
    list = [...list].sort((a, b) => Number(b.rating_wsh || 0) - Number(a.rating_wsh || 0))
  } else {
    list = [...list].sort((a, b) => (
      Number(b.experience_years_wsh || 0) - Number(a.experience_years_wsh || 0)
    ))
  }
  return list
})

function goDetail(keeper) {
  if (keeper?.id_wsh) router.push(`/keepers/${keeper.id_wsh}`)
}

function goToMerchant(keeper) {
  if (keeper?.merchant_id_wsh) router.push(`/merchants/${keeper.merchant_id_wsh}`)
}

function clearFilters() {
  keyword.value = ''
  availableOnly.value = false
}

async function loadKeepers() {
  const requestId = ++requestSequence
  loading.value = true
  error.value = ''
  try {
    const response = await getKeepers()
    if (requestId !== requestSequence) return
    if (response?.code !== 200) throw new Error(response?.message || '照护师名录加载失败')
    keepers.value = Array.isArray(response.data) ? response.data : []
  } catch (loadError) {
    if (requestId !== requestSequence) return
    keepers.value = []
    error.value = loadError?.response?.data?.message || loadError?.message || '照护师名录加载失败，请稍后重试'
  } finally {
    if (requestId === requestSequence) loading.value = false
  }
}

onMounted(loadKeepers)
</script>

<style scoped>
.keepers-page { width: 100%; min-width: 0; }
.keeper-stats { max-width: 520px; }
.kp-fact { display: grid; gap: var(--space-1); }
.kp-fact dt { order: 2; }
.kp-fact dd { order: 1; }
.keeper-filters { padding: var(--space-4); box-shadow: none; }
.keeper-toolbar { min-height: 0; margin: 0; padding: 0; }
.keeper-toolbar__main { flex: 1; }
.search-field { position: relative; display: flex; width: min(100%, 320px); align-items: center; }
.search-field > :first-child { position: absolute; left: var(--space-3); color: var(--ref-muted); pointer-events: none; }
.search-field input { padding-inline: var(--space-10); }
.search-field button { position: absolute; right: var(--space-2); display: grid; width: var(--control-height-xs); height: var(--control-height-xs); place-items: center; color: var(--ref-muted); background: transparent; border: 0; border-radius: var(--radius-inline); }
.search-field button:hover:not(:disabled) { color: var(--ref-ink); background: var(--ref-sand); }
.kp-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: var(--space-4); }
.kp-card { display: flex; flex-direction: column; padding: 0; overflow: hidden; cursor: pointer; box-shadow: none; transition: border-color var(--transition-fast); }
.kp-card:hover, .kp-card:focus-visible { border-color: color-mix(in srgb, var(--ref-brand) 45%, var(--ref-line)); }
.kp-top-row { display: flex; gap: var(--space-4); padding: var(--space-4) var(--space-4) 0; }
.kp-media { width: var(--space-16); height: var(--space-16); flex: 0 0 var(--space-16); overflow: hidden; background: var(--ref-sand); border: 1px solid var(--ref-line); border-radius: var(--radius-control); }
.kp-body { min-width: 0; flex: 1; }
.kp-headline { display: flex; align-items: flex-start; justify-content: space-between; gap: var(--space-2); }
.kp-name-wrap { min-width: 0; }
.kp-name { overflow: hidden; color: var(--ref-ink); font-size: var(--text-lg); font-weight: 600; line-height: var(--leading-tight); text-overflow: ellipsis; white-space: nowrap; }
.kp-merchant { margin-top: var(--space-1); overflow: hidden; color: var(--ref-muted); font-size: var(--text-xs); text-overflow: ellipsis; white-space: nowrap; }
.kp-rating { display: inline-flex; align-items: center; gap: var(--space-1); margin-top: var(--space-3); color: var(--ref-brand-deep); font-size: var(--text-xs); }
.kp-rating b { color: var(--ref-ink); font-variant-numeric: tabular-nums; }
.kp-facts-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: var(--space-2); margin-top: var(--space-3); padding-top: var(--space-3); border-top: 1px solid var(--ref-line); }
.kp-fact2 { min-width: 0; }
.kp-fact2 dt { color: var(--ref-muted); font-size: var(--text-xs); }
.kp-fact2 dd { margin-top: var(--space-1); overflow: hidden; color: var(--ref-ink); font-size: var(--text-xs); font-weight: 600; font-variant-numeric: tabular-nums; text-overflow: ellipsis; white-space: nowrap; }
.kp-bio { display: -webkit-box; margin: var(--space-4) var(--space-4) 0; overflow: hidden; color: var(--ref-ink-soft); font-size: var(--text-xs); line-height: var(--leading-relaxed); -webkit-box-orient: vertical; -webkit-line-clamp: 2; }
.kp-foot { display: flex; align-items: center; justify-content: space-between; gap: var(--space-3); margin-top: auto; padding: var(--space-4); }
.kp-price { color: var(--ref-ink); font-size: var(--text-lg); font-weight: 700; font-variant-numeric: tabular-nums; white-space: nowrap; }
.kp-price > span { margin-right: 2px; color: var(--ref-muted); font-size: var(--text-xs); }
.kp-price small { color: var(--ref-muted); font-size: var(--text-xs); font-weight: 400; }
.kp-actions { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: var(--space-2); }
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; overflow: hidden; clip: rect(0, 0, 0, 0); white-space: nowrap; border: 0; }

@media (max-width: 980px) {
  .kp-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}

@media (max-width: 680px) {
  .kp-grid { grid-template-columns: 1fr; }
  .search-field { width: 100%; }
  .keeper-toolbar__main { width: 100%; }
}

@media (prefers-reduced-motion: reduce) {
  .kp-card { transition: none; }
}
</style>
