<template>
  <div class="keeper-detail section-stack">
    <LoadingSpinner v-if="loading" text="正在加载照护师档案…" />

    <EmptyState
      v-else-if="error"
      icon="!"
      title="档案加载失败"
      :description="String(error)"
    >
      <button type="button" class="btn btn-primary" @click="load">重新加载</button>
    </EmptyState>

    <template v-else-if="currentKeeper">
      <PageHeader
        :title="currentKeeper.name_wsh || '照护师'"
        :description="pageDescription"
      >
        <template v-if="mine">
          <router-link
            v-if="approved"
            :to="`/keepers/${currentKeeper.id_wsh}`"
            class="btn btn-secondary"
          >
            查看公开主页
          </router-link>
          <router-link to="/keeper-workflow" class="btn btn-primary">返回工作台</router-link>
        </template>
        <template v-else>
          <FavoriteToggleButton
            :target-id="currentKeeper.id_wsh"
            :target-type="FAVORITE_TARGET_TYPES.KEEPER"
          />
          <button
            v-if="currentKeeper.merchant_id_wsh"
            type="button"
            class="btn btn-primary"
            @click="goToMerchant(currentKeeper.merchant_id_wsh)"
          >
            选择服务
          </button>
          <button type="button" class="btn btn-secondary" @click="goBack">返回列表</button>
        </template>
      </PageHeader>

      <section class="card profile-card" aria-label="照护师基本信息">
        <div class="profile-heading">
          <MediaWithFallback
            class="kd-portrait"
            :src="currentKeeper.avatar_wsh"
            :alt="`${currentKeeper.name_wsh || '照护师'}的照片`"
            :placeholder="currentKeeper.name_wsh?.charAt(0) || '照'"
            :fallback-src="keeperPhoto"
          />
          <div class="profile-heading__copy">
            <p>所属门店</p>
            <button
              v-if="currentKeeper.merchant_id_wsh"
              type="button"
              class="kd-merchant-tag"
              @click="goToMerchant(currentKeeper.merchant_id_wsh)"
            >
              {{ currentKeeper.merchant_name_wsh || '查看所属门店' }}
            </button>
            <span v-else>暂未分配门店</span>
          </div>
        </div>

        <p v-if="currentKeeper.bio_wsh" class="kd-bio">{{ currentKeeper.bio_wsh }}</p>

        <dl class="kd-facts">
          <div v-if="mine">
            <dt>审核状态</dt>
            <dd>{{ approved ? '已通过' : getStatusLabel(KeeperReviewStatus, currentKeeper.status_wsh) }}</dd>
          </div>
          <div v-if="approved">
            <dt>接单状态</dt>
            <dd>{{ isFull && Number(currentKeeper.status_wsh) === 1 ? '已满位' : onlineStatus }}</dd>
          </div>
          <div>
            <dt>当前照护</dt>
            <dd>{{ currentKeeper.current_pets_wsh || 0 }} / {{ currentKeeper.max_pets_wsh || '不限' }} 只</dd>
          </div>
          <div v-if="currentKeeper.experience_years_wsh != null">
            <dt>从业年限</dt>
            <dd>{{ currentKeeper.experience_years_wsh }} 年</dd>
          </div>
          <div v-if="currentKeeper.created_at_wsh">
            <dt>入驻时间</dt>
            <dd>{{ formatDate(currentKeeper.created_at_wsh) }}</dd>
          </div>
          <div v-if="mine && currentKeeper.completed_orders_wsh != null">
            <dt>累计完成</dt>
            <dd>{{ currentKeeper.completed_orders_wsh }} 单</dd>
          </div>
          <div v-if="!mine">
            <dt>服务价格</dt>
            <dd>{{ currentKeeper.min_price_wsh != null ? `¥${money(currentKeeper.min_price_wsh)} 起` : '见服务详情' }}</dd>
          </div>
          <div>
            <dt>评分</dt>
            <dd>{{ scoreText }}</dd>
          </div>
          <div v-if="currentKeeper.completion_rate_wsh != null">
            <dt>完成率</dt>
            <dd>{{ currentKeeper.completion_rate_wsh }}%</dd>
          </div>
          <div v-if="currentKeeper.complaint_rate_wsh != null">
            <dt>投诉率</dt>
            <dd>{{ currentKeeper.complaint_rate_wsh }}%</dd>
          </div>
        </dl>
      </section>

      <section class="card detail-section" aria-labelledby="keeper-qualifications-title">
        <div class="section-heading">
          <h2 id="keeper-qualifications-title">资质核验</h2>
          <span>{{ qualificationList.length }} 项</span>
        </div>

        <ul v-if="qualificationList.length" class="qualification-list">
          <li v-for="qualification in qualificationList" :key="qualification.id_wsh" class="kd-qual-item">
            <div v-if="parseImages(qualification.file_url_wsh).length" class="kd-qual-thumbs">
              <MediaWithFallback
                v-for="url in parseImages(qualification.file_url_wsh)"
                :key="url"
                class="kd-qual-image"
                :src="url"
                :alt="qualification.title_wsh"
              />
            </div>
            <span class="kd-qual-title">{{ qualification.title_wsh || '资质材料' }}</span>
            <span
              class="badge"
              :class="qualification.status_wsh === 'approved' ? 'badge-success' : qualification.status_wsh === 'pending' ? 'badge-warning' : 'badge-danger'"
            >
              {{ qualificationStatus(qualification.status_wsh) }}
            </span>
          </li>
        </ul>
        <EmptyState
          v-else
          class="compact-empty"
          icon="证"
          title="暂无已认证的资质"
          description="完成资质审核后会显示在这里。"
        />
      </section>

      <section class="card detail-section" aria-labelledby="keeper-ratings-title">
        <div class="section-heading">
          <h2 id="keeper-ratings-title">用户评价</h2>
          <span v-if="ratingList.length">{{ ratingList.length }} 条 · 平均 {{ avgScoreText }} 分</span>
        </div>

        <div v-if="ratingList.length" class="kd-ratings">
          <article v-for="rating in ratingList" :key="rating.id_wsh" class="kd-rating-item">
            <div class="kd-rating-header">
              <strong>用户 #{{ rating.user_id_wsh }}</strong>
              <span class="kd-rating-stars" :aria-label="`${rating.score_wsh} 分`">
                {{ renderStars(rating.score_wsh) }}
              </span>
              <time>{{ formatDate(rating.created_at_wsh) }}</time>
            </div>
            <p v-if="rating.content_wsh" class="kd-rating-content">{{ rating.content_wsh }}</p>
            <div v-if="rating.reply_wsh" class="kd-rating-reply">
              <strong>回复</strong>
              <span>{{ rating.reply_wsh }}</span>
            </div>
          </article>
        </div>
        <EmptyState
          v-else
          class="compact-empty"
          icon="评"
          title="暂无评价"
          description="完成服务并评价后会显示在这里。"
        />
      </section>
    </template>

    <EmptyState
      v-else
      icon="人"
      :title="mine ? '还没有照护师档案' : '未找到照护师'"
      :description="mine ? '提交申请并通过审核后，这里会展示你的公开档案。' : '该照护师可能已离职或暂不可查看。'"
    >
      <router-link v-if="mine" to="/keeper-apply" class="btn btn-primary">去申请成为照护师</router-link>
      <button v-else type="button" class="btn btn-secondary" @click="goBack">返回照护师列表</button>
    </EmptyState>
  </div>
</template>

<script setup>
import { computed, toValue, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useKeeperDetail } from '@/composables/useKeeperDetail'
import { FAVORITE_TARGET_TYPES } from '@/constants/favorite'
import { getStatusLabel, KeeperReviewStatus } from '@/constants/statusMaps'
import { formatDate, formatMoney as money } from '@/utils/format'
import { parseImages } from '@/utils/media'
import { KEEPER_AVATARS } from '@/data/localPhotos'
import EmptyState from '@/components/common/EmptyState.vue'
import FavoriteToggleButton from '@/components/common/FavoriteToggleButton.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import PageHeader from '@/components/common/PageHeader.vue'

const props = defineProps({ mine: Boolean })
const route = useRoute()
const router = useRouter()
const id = computed(() => (props.mine ? null : route.params.id))

const {
  loading,
  error,
  keeper,
  ratings,
  qualifications,
  avgScore,
  onlineLabel,
  load,
} = useKeeperDetail(id, () => props.mine)

watch([id, () => props.mine], load, { immediate: true })

const currentKeeper = computed(() => toValue(keeper) || null)
// 后端没传头像（或图挂了）时，用本地宠物特写兜底，别让页面掉进占位块
const keeperPhoto = computed(() => {
  const seed = Math.abs(Number(currentKeeper.value?.id_wsh || 0))
  return KEEPER_AVATARS[seed % KEEPER_AVATARS.length]
})
const ratingList = computed(() => {
  const value = toValue(ratings)
  return Array.isArray(value) ? value : []
})
const qualificationList = computed(() => {
  const value = toValue(qualifications)
  return Array.isArray(value) ? value : []
})
const avgScoreText = computed(() => {
  const value = Number(toValue(avgScore))
  return Number.isFinite(value) && value > 0 ? value.toFixed(1) : '-'
})
const scoreText = computed(() => {
  const rating = Number(currentKeeper.value?.rating_wsh)
  if (rating > 0) return rating.toFixed(1)
  return avgScoreText.value === '-' ? '-' : `${avgScoreText.value} 分`
})
const onlineStatus = computed(() => toValue(onlineLabel) || '状态未知')
const approved = computed(() => [1, 3, 4].includes(Number(currentKeeper.value?.status_wsh)))
const isFull = computed(() => (
  Number(currentKeeper.value?.max_pets_wsh) > 0
  && Number(currentKeeper.value?.current_pets_wsh) >= Number(currentKeeper.value?.max_pets_wsh)
))
const pageDescription = computed(() => (
  props.mine
    ? '查看审核状态、接单情况与公开主页信息。'
    : '查看照护经验、资质核验与用户评价，选择服务后进入所属门店下单。'
))

function renderStars(score) {
  const count = Math.max(0, Math.min(5, Math.round(Number(score) || 0)))
  return '★'.repeat(count) + '☆'.repeat(5 - count)
}

function qualificationStatus(status) {
  if (status === 'approved') return '已认证'
  if (status === 'pending') return '审核中'
  return '未通过'
}

function goToMerchant(merchantId) {
  if (merchantId) router.push(`/merchants/${merchantId}`)
}

function goBack() {
  router.push('/keepers')
}
</script>

<style scoped>
.keeper-detail { width: 100%; min-width: 0; }
.profile-card { display: grid; gap: var(--space-4); padding: var(--space-5); box-shadow: none; }
.profile-heading { display: flex; align-items: center; gap: var(--space-4); }
.kd-portrait { width: var(--space-16); height: var(--space-16); flex: 0 0 var(--space-16); overflow: hidden; background: var(--ref-sand); border: 1px solid var(--ref-line); border-radius: var(--radius-control); }
.profile-heading__copy { min-width: 0; }
.profile-heading__copy p { color: var(--ref-muted); font-size: var(--text-xs); }
.kd-merchant-tag { margin-top: var(--space-1); padding: 0; color: var(--ref-brand-deep); background: transparent; border: 0; font-size: var(--text-sm); font-weight: 600; text-align: left; }
.kd-merchant-tag:hover { color: var(--ref-brand); text-decoration: underline; }
.profile-heading__copy > span { display: block; margin-top: var(--space-1); color: var(--ref-muted); font-size: var(--text-sm); }
.kd-bio { color: var(--ref-ink-soft); font-size: var(--text-sm); line-height: var(--leading-relaxed); overflow-wrap: anywhere; white-space: pre-wrap; }
.kd-facts { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: var(--space-4); padding-top: var(--space-4); border-top: 1px solid var(--ref-line); }
.kd-facts dt { color: var(--ref-muted); font-size: var(--text-xs); }
.kd-facts dd { margin-top: var(--space-1); color: var(--ref-ink); font-size: var(--text-sm); font-weight: 600; font-variant-numeric: tabular-nums; }
.detail-section { padding: var(--space-5); box-shadow: none; }
.section-heading { display: flex; align-items: baseline; justify-content: space-between; gap: var(--space-3); margin-bottom: var(--space-4); }
.section-heading h2 { color: var(--ref-ink); font-size: var(--text-lg); line-height: var(--leading-tight); }
.section-heading span { color: var(--ref-muted); font-size: var(--text-xs); }
.qualification-list { display: grid; }
.kd-qual-item { display: flex; align-items: center; gap: var(--space-3); padding: var(--space-4) 0; border-top: 1px solid var(--ref-line); }
.kd-qual-item:first-child { padding-top: 0; border-top: 0; }
.kd-qual-thumbs { display: flex; flex-wrap: wrap; gap: var(--space-2); }
.kd-qual-image { width: 112px; height: 80px; overflow: hidden; background: var(--ref-sand); border: 1px solid var(--ref-line); border-radius: var(--radius-control); }
.kd-qual-title { min-width: 0; flex: 1; color: var(--ref-ink); font-size: var(--text-sm); font-weight: 600; }
.compact-empty { padding: var(--space-6); }
.kd-ratings { display: grid; }
.kd-rating-item { padding: var(--space-4) 0; border-top: 1px solid var(--ref-line); }
.kd-rating-item:first-child { padding-top: 0; border-top: 0; }
.kd-rating-header { display: flex; flex-wrap: wrap; align-items: center; gap: var(--space-3); }
.kd-rating-header strong { color: var(--ref-ink); font-size: var(--text-xs); }
.kd-rating-stars { color: var(--ref-brand-deep); letter-spacing: 1px; }
.kd-rating-header time { margin-left: auto; color: var(--ref-muted); font-size: var(--text-xs); }
.kd-rating-content { margin-top: var(--space-2); color: var(--ref-ink-soft); font-size: var(--text-sm); line-height: var(--leading-relaxed); overflow-wrap: anywhere; white-space: pre-wrap; }
.kd-rating-reply { display: flex; gap: var(--space-2); margin-top: var(--space-3); padding-left: var(--space-3); color: var(--ref-ink-soft); border-left: 2px solid var(--ref-line); font-size: var(--text-xs); line-height: var(--leading-relaxed); }
.kd-rating-reply strong { flex: 0 0 auto; color: var(--ref-ink); }

@media (max-width: 600px) {
  .kd-qual-item { align-items: flex-start; flex-direction: column; }
}
</style>
