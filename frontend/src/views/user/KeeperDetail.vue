<template>
  <div class="keeper-page">
    <div class="keeper-shell">
      <nav class="keeper-crumb" aria-label="面包屑">
        <router-link to="/dashboard">首页</router-link><span aria-hidden="true">›</span>
        <router-link v-if="mine" to="/keeper-workflow">照护师工作台</router-link>
        <router-link v-else to="/keepers">照护师</router-link><span aria-hidden="true">›</span>
        <span>{{ mine ? '我的档案' : keeper?.name_wsh || '照护师详情' }}</span>
      </nav>
      <p v-if="loading" class="kd-empty" role="status">正在加载档案…</p>
      <p v-else-if="error" class="kd-empty" role="alert">档案加载失败。<button class="cta cta-outline" @click="load">重新加载</button></p>
      <template v-else-if="keeper">
        <header class="keeper-head">
          <MediaWithFallback class="kd-portrait" :src="keeper.avatar_wsh" :alt="`${keeper.name_wsh}的照片`" />
          <div class="kd-name">
            <h1 class="keeper-title">{{ keeper.name_wsh || '照护师' }}</h1>
            <button v-if="keeper.merchant_id_wsh" class="kd-merchant-tag" @click="goToMerchant(keeper.merchant_id_wsh)">{{ keeper.merchant_name_wsh || '查看所属门店' }}</button>
          </div>
          <template v-if="mine">
            <router-link v-if="approved" :to="`/keepers/${keeper.id_wsh}`" class="cta cta-outline">查看公开主页</router-link>
            <router-link to="/keeper-workflow" class="cta cta-primary">返回工作台</router-link>
          </template>
          <template v-else>
            <button type="button" class="cta cta-outline" :disabled="favoriteLoading || favoriteToggling" @click="handleToggleFavorite">
              <Star width="16" :class="{ 'kd-star-on': isFavorited }" />{{ isFavorited ? '已收藏' : '收藏' }}
            </button>
            <button v-if="keeper.merchant_id_wsh" type="button" class="cta cta-primary" @click="goToMerchant(keeper.merchant_id_wsh)">选择服务</button>
            <button type="button" class="cta cta-outline" @click="goBack">返回列表</button>
          </template>
        </header>
        <p v-if="keeper.bio_wsh" class="kd-bio">{{ keeper.bio_wsh }}</p>
        <dl class="kd-facts">
          <div v-if="mine"><dt>审核状态</dt><dd>{{ approved ? '已通过' : getStatusLabel(KeeperReviewStatus, keeper.status_wsh) }}</dd></div>
          <div v-if="approved"><dt>接单状态</dt><dd>{{ isFull && Number(keeper.status_wsh) === 1 ? '已满位' : onlineLabel }}</dd></div>
          <div><dt>当前照护</dt><dd>{{ keeper.current_pets_wsh || 0 }} / {{ keeper.max_pets_wsh || '不限' }} 只</dd></div>
          <div v-if="keeper.experience_years_wsh != null"><dt>从业年限</dt><dd>{{ keeper.experience_years_wsh }} 年</dd></div>
          <div v-if="keeper.created_at_wsh"><dt>入驻时间</dt><dd>{{ formatDate(keeper.created_at_wsh) }}</dd></div>
          <div v-if="mine && keeper.completed_orders_wsh != null"><dt>累计完成</dt><dd>{{ keeper.completed_orders_wsh }} 单</dd></div>
          <div v-if="!mine"><dt>服务价格</dt><dd>{{ keeper.min_price_wsh != null ? `¥${money(keeper.min_price_wsh)} 起` : '见服务详情' }}</dd></div>
          <div><dt>评分</dt><dd>{{ Number(keeper.rating_wsh) > 0 ? Number(keeper.rating_wsh).toFixed(1) : avgScore }}</dd></div>
          <div v-if="keeper.completion_rate_wsh != null"><dt>完成率</dt><dd>{{ keeper.completion_rate_wsh }}%</dd></div>
          <div v-if="keeper.complaint_rate_wsh != null"><dt>投诉率</dt><dd>{{ keeper.complaint_rate_wsh }}%</dd></div>
        </dl>
        <section class="kd-section" aria-labelledby="kd-sec-qual">
          <h2 id="kd-sec-qual">资质核验</h2>
          <ul v-if="qualifications.length">
            <li v-for="q in qualifications" :key="q.id_wsh" class="kd-qual-item">
              <div class="kd-qual-thumbs">
                <img v-for="url in parseImages(q.file_url_wsh)" :key="url" :src="url" :alt="q.title_wsh">
              </div>
              <span>{{ q.title_wsh }}</span>
              <span>{{ q.status_wsh === 'approved' ? '已认证' : q.status_wsh === 'pending' ? '审核中' : '未通过' }}</span>
            </li>
          </ul>
          <p v-else class="kd-empty">暂无已认证的资质</p>
        </section>
        <section class="kd-section" aria-labelledby="kd-sec-ratings">
          <h2 id="kd-sec-ratings">用户评价 ({{ ratings.length }})<span v-if="ratings.length"> · 平均 {{ avgScore }} 分</span></h2>
          <div v-if="ratings.length" class="kd-ratings">
            <div class="kd-rating-list">
              <article v-for="r in ratings" :key="r.id_wsh" class="kd-rating-item">
                <div class="kd-rating-header">
                  <strong class="kd-rating-user">用户 #{{ r.user_id_wsh }}</strong>
                  <span class="kd-rating-stars" aria-hidden="true">{{ renderStars(r.score_wsh) }}</span>
                  <span class="kd-rating-date">{{ formatDate(r.created_at_wsh) }}</span>
                </div>
                <p v-if="r.content_wsh" class="kd-rating-content">{{ r.content_wsh }}</p>
                <div v-if="r.reply_wsh" class="kd-rating-reply">
                  <span class="kd-rating-reply-label">回复</span>
                  <span>{{ r.reply_wsh }}</span>
                </div>
              </article>
            </div>
          </div>
          <p v-else class="kd-empty">暂无评价</p>
        </section>
      </template>
      <div v-else class="kd-empty">
        <router-link v-if="mine" to="/keeper-apply" class="cta cta-primary">去申请成为照护师</router-link>
        <button v-else type="button" class="cta cta-outline" @click="goBack">返回照护师列表</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Star } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { useKeeperDetail } from '@/composables/useKeeperDetail'
import { useFavoriteState } from '@/composables/useFavoriteState'
import { FAVORITE_TARGET_TYPES } from '@/constants/favorite'
import { getStatusLabel, KeeperReviewStatus } from '@/constants/statusMaps'
import { formatDate, formatMoney as money } from '@/utils/format'
import { parseImages } from '@/utils/media'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'

const props = defineProps({ mine: Boolean })
const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()
const id = computed(() => props.mine ? null : route.params.id)
const { loading, error, keeper, ratings, qualifications, avgScore, onlineLabel, load } = useKeeperDetail(id, () => props.mine)
watch([id, () => props.mine], load, { immediate: true })
const approved = computed(() => [1, 3, 4].includes(Number(keeper.value?.status_wsh)))
const isFull = computed(() => Number(keeper.value?.max_pets_wsh) > 0 && Number(keeper.value.current_pets_wsh) >= Number(keeper.value.max_pets_wsh))
const { isFavorited, loading: favoriteLoading, toggling: favoriteToggling, toggle: toggleFavoriteState } =
  useFavoriteState(id, FAVORITE_TARGET_TYPES.KEEPER, { enabled: computed(() => !props.mine && authStore.isLoggedIn) })

function renderStars(score) {
  const n = Number(score) || 0
  return '\u2605'.repeat(Math.round(n)) + '\u2606'.repeat(5 - Math.round(n))
}


async function handleToggleFavorite() {
  if (!authStore.isLoggedIn) {
    appStore.showLoginPrompt = true
    return
  }
  try {
    await toggleFavoriteState()
    appStore.addToast(isFavorited.value ? '已收藏' : '已取消收藏', 'success')
  } catch (e) {
    appStore.addToast('操作失败', 'error')
  }
}

function goToMerchant(merchantId) {
  if (!merchantId) return
  router.push(`/merchants/${merchantId}`)
}

function goBack() {
  router.push('/keepers')
}
</script>

<style scoped>
.keeper-head { margin-block: var(--space-lg); }
.kd-portrait { width: 64px; height: 64px; border-radius: var(--radius-sm); }
.kd-name { flex: 1; }
.kd-merchant-tag { background: none; border: 0; cursor: pointer; font-size: 14px; color: var(--ref-ink-soft); }
.kd-merchant-tag:hover, .kd-star-on, .kd-rating-stars { color: var(--ref-brand-deep); }
.kd-bio { margin-bottom: var(--space-md); font-size: 14px; overflow-wrap: anywhere; }
.kd-facts { display: flex; flex-wrap: wrap; justify-content: space-between; gap: var(--space-lg); padding: var(--space-lg); background: var(--ref-surface); border: 1px solid var(--ref-line); border-radius: var(--radius-md); }
.kd-facts dt, .kd-rating-date { color: var(--ref-muted); font-size: 12px; }
.kd-facts dd { margin-top: var(--space-xs); font-size: 16px; font-weight: 600; font-variant-numeric: tabular-nums; }
.kd-section { margin-top: var(--space-xl); font-size: 14px; }
.kd-section h2 { font-size: 18px; font-weight: 600; padding-bottom: var(--space-12); border-bottom: 1px solid var(--ref-line); }
.kd-empty { padding-block: var(--space-lg); font-size: 14px; color: var(--ref-muted); }
.kd-qual-item, .kd-rating-header, .kd-qual-thumbs { display: flex; align-items: center; gap: var(--space-12); flex-wrap: wrap; }
.kd-qual-item, .kd-rating-item { padding-block: var(--space-md); }
.kd-qual-item + li, .kd-rating-item + article { border-top: 1px solid var(--ref-line); }
.kd-qual-item span:last-child, .kd-rating-date { margin-left: auto; color: var(--ref-ink-soft); }
.kd-qual-thumbs img { width: 120px; height: 88px; object-fit: contain; background: var(--ref-surface); border-radius: var(--radius-sm); }
.kd-rating-content, .kd-rating-reply { margin-top: var(--space-sm); white-space: pre-wrap; overflow-wrap: anywhere; }
.kd-rating-reply { color: var(--ref-ink-soft); border-left: 2px solid var(--ref-line); padding-left: var(--space-12); }
</style>
