<template>
  <div class="ratings-page section-stack">
    <PageHeader title="我的评价" :description="summaryText">
      <router-link to="/orders" class="btn btn-primary">选择订单评价</router-link>
    </PageHeader>

    <section class="card card--quiet rating-toolbar" aria-label="评价筛选">
      <div class="toolbar">
        <div class="toolbar__group" role="group" aria-label="按评分筛选">
          <button
            v-for="filter in scoreFilters"
            :key="filter.key"
            type="button"
            class="btn btn-sm"
            :class="score === filter.key ? 'btn-primary' : 'btn-secondary'"
            :aria-pressed="score === filter.key"
            :disabled="loading"
            @click="score = filter.key"
          >
            {{ filter.label }}
          </button>
        </div>
        <span v-if="!loading && !loadError" class="rating-count">
          当前 {{ filteredRatings.length }} 条
        </span>
      </div>
    </section>

    <LoadingSpinner v-if="loading" text="正在加载评价…" />

    <EmptyState
      v-else-if="loadError"
      icon="!"
      title="评价加载失败"
      :description="loadError"
    >
      <button type="button" class="btn btn-primary" @click="loadRatings">重新加载</button>
    </EmptyState>

    <EmptyState
      v-else-if="!ratings.length"
      icon="评"
      title="还没有写过评价"
      description="服务完成后写一条评价，会帮助其他家长做选择。"
    >
      <router-link to="/orders" class="btn btn-primary">选择订单评价</router-link>
    </EmptyState>

    <EmptyState
      v-else-if="!filteredRatings.length"
      icon="无"
      title="该评分下暂无评价"
      description="换一个评分区间查看其他评价。"
    >
      <button type="button" class="btn btn-secondary" @click="score = 0">查看全部</button>
    </EmptyState>

    <div v-else class="rating-list">
      <article v-for="rating in filteredRatings" :key="rating.id_wsh" class="card card--quiet rating-card">
        <div class="rating-card__top">
          <div class="rating-card__main">
            <div class="rating-score">
              <span
                class="rating-stars"
                role="img"
                :aria-label="`评分 ${rating.score_wsh} 分，满分 5 分`"
              >
                <span
                  v-for="index in 5"
                  :key="index"
                  :class="{ 'is-on': index <= Math.floor(Number(rating.score_wsh) || 0) }"
                  aria-hidden="true"
                >
                  ★
                </span>
              </span>
              <span class="rating-score__label">
                {{ SCORE_LABELS[Number(rating.score_wsh)] || '未评分' }}
              </span>
            </div>

            <p v-if="rating.serviceName || rating.serviceType" class="rating-card__name">
              {{ rating.serviceName || rating.serviceType }}
            </p>
            <p class="rating-card__meta">
              <span>{{ formatDate(rating.created_at_wsh) }}</span>
              <template v-if="rating.order_no_wsh">
                <span aria-hidden="true">·</span>
                <span>{{ rating.order_no_wsh }}</span>
              </template>
            </p>
          </div>

          <div class="rating-tags">
            <span class="badge">
              {{ rating.target_type_wsh === 'keeper' ? '照护师评价' : '服务评价' }}
            </span>
            <span v-if="rating.keeper_name_wsh" class="badge">
              照护师 · {{ rating.keeper_name_wsh }}
            </span>
          </div>
        </div>

        <p v-if="rating.content_wsh" class="rating-content">{{ rating.content_wsh }}</p>

        <div v-if="rating.reply_wsh" class="rating-reply">
          <strong>{{ rating.target_type_wsh === 'keeper' ? '照护师回复' : '门店回复' }}</strong>
          <p>{{ rating.reply_wsh }}</p>
        </div>

        <div
          v-if="!rating.reply_wsh && replyFormId !== rating.id_wsh && canReply()"
          class="rating-card__foot"
        >
          <button
            type="button"
            class="btn btn-secondary btn-sm"
            @click="openReply(rating)"
          >
            回复
          </button>
        </div>

        <form
          v-if="replyFormId === rating.id_wsh"
          class="reply-form"
          @submit.prevent="submitReply(rating)"
        >
          <label>
            <span>回复内容</span>
            <textarea
              v-model="replyText"
              rows="2"
              placeholder="输入回复内容"
              :disabled="replySubmittingId === rating.id_wsh"
            />
          </label>
          <p v-if="replyError" class="reply-error" role="alert">{{ replyError }}</p>
          <div class="reply-form__actions">
            <button
              type="submit"
              class="btn btn-primary btn-sm"
              :disabled="replySubmittingId === rating.id_wsh"
            >
              {{ replySubmittingId === rating.id_wsh ? '提交中…' : '提交' }}
            </button>
            <button
              type="button"
              class="btn btn-secondary btn-sm"
              :disabled="replySubmittingId === rating.id_wsh"
              @click="closeReply"
            >
              取消
            </button>
          </div>
        </form>
      </article>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getMyRatings, replyToRating } from '@/api/rating'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { formatLocalDate } from '@/utils/format'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import PageHeader from '@/components/common/PageHeader.vue'

const SCORE_LABELS = {
  1: '很不满意',
  2: '不太满意',
  3: '一般',
  4: '满意',
  5: '非常满意',
}

const scoreFilters = [
  { key: 0, label: '全部' },
  { key: 5, label: '5 分' },
  { key: 4, label: '4 分' },
  { key: 3, label: '3 分及以下' },
]

const authStore = useAuthStore()
const appStore = useAppStore()
const ratings = ref([])
const loading = ref(true)
const loadError = ref('')
const score = ref(0)
const replyFormId = ref(null)
const replyText = ref('')
const replyError = ref('')
const replySubmittingId = ref(null)

let requestSequence = 0

const filteredRatings = computed(() => {
  if (score.value === 0) return ratings.value
  if (score.value === 3) {
    return ratings.value.filter(rating => Number(rating.score_wsh) <= 3)
  }
  return ratings.value.filter(rating => Number(rating.score_wsh) === score.value)
})

const summaryText = computed(() => {
  if (loading.value) return '正在同步你写下的评价…'
  if (loadError.value) return loadError.value
  if (!ratings.value.length) return '服务完成后写一条评价，会帮助其他家长做选择。'

  const scored = ratings.value.filter(rating => Number(rating.score_wsh) > 0)
  const average = scored.length
    ? (scored.reduce((sum, rating) => sum + Number(rating.score_wsh), 0) / scored.length).toFixed(1)
    : '0.0'
  const replies = ratings.value.filter(rating => Boolean(rating.reply_wsh)).length
  return `已发布 ${ratings.value.length} 条，平均 ${average} 分，收到 ${replies} 条回复。`
})

function canReply() {
  return Boolean(authStore.isMerchant || authStore.hasRole?.('KEEPER'))
}

function openReply(rating) {
  replyFormId.value = rating.id_wsh
  replyText.value = ''
  replyError.value = ''
}

function closeReply() {
  if (replySubmittingId.value != null) return
  replyFormId.value = null
  replyText.value = ''
  replyError.value = ''
}

async function loadRatings() {
  const requestId = ++requestSequence
  loading.value = true
  loadError.value = ''
  try {
    const response = await getMyRatings()
    if (requestId !== requestSequence) return
    if (response?.code !== 200) throw new Error(response?.message || '评价加载失败')
    ratings.value = Array.isArray(response.data) ? response.data : []
  } catch (error) {
    if (requestId !== requestSequence) return
    ratings.value = []
    loadError.value = error?.response?.data?.message || error?.message || '评价加载失败，请稍后重试'
  } finally {
    if (requestId === requestSequence) loading.value = false
  }
}

async function submitReply(rating) {
  if (replySubmittingId.value != null) return
  const text = replyText.value.trim()
  if (!text) {
    replyError.value = '请输入回复内容'
    return
  }

  replySubmittingId.value = rating.id_wsh
  replyError.value = ''
  try {
    const response = await replyToRating(rating.id_wsh, text)
    if (response?.code !== 200) throw new Error(response?.message || '回复失败')
    rating.reply_wsh = response.data?.reply_wsh || text
    if (response.data?.reply_at_wsh) rating.reply_at_wsh = response.data.reply_at_wsh
    replyFormId.value = null
    replyText.value = ''
    appStore.addToast('回复成功', 'success')
  } catch (error) {
    replyError.value = error?.response?.data?.message || error?.message || '回复失败，请稍后重试'
    appStore.addToast(replyError.value, 'error')
  } finally {
    replySubmittingId.value = null
  }
}

onMounted(loadRatings)
</script>

<style scoped>
.ratings-page { width: 100%; min-width: 0; }
.rating-toolbar { padding: var(--space-4); box-shadow: none; }
.rating-toolbar .toolbar { min-height: 0; margin: 0; padding: 0; }
.rating-count { color: var(--ref-muted); font-size: var(--text-xs); white-space: nowrap; }
.rating-list { display: grid; gap: var(--space-4); }
.rating-card { padding: var(--space-5); box-shadow: none; }
.rating-card__top { display: flex; align-items: flex-start; justify-content: space-between; gap: var(--space-4); }
.rating-card__main { min-width: 0; flex: 1; }
.rating-score { display: flex; flex-wrap: wrap; align-items: center; gap: var(--space-2); }
.rating-stars { display: inline-flex; gap: 2px; color: var(--ref-line); font-size: var(--text-sm); }
.rating-stars .is-on { color: var(--ref-brand); }
.rating-score__label { color: var(--ref-ink-soft); font-size: var(--text-xs); }
.rating-card__name { margin-top: var(--space-2); color: var(--ref-ink); font-size: var(--text-sm); font-weight: 600; }
.rating-card__meta { display: flex; flex-wrap: wrap; gap: var(--space-2); margin-top: var(--space-1); color: var(--ref-muted); font-size: var(--text-xs); }
.rating-tags { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: var(--space-2); }
.rating-content { margin-top: var(--space-4); color: var(--ref-ink-soft); font-size: var(--text-sm); line-height: var(--leading-relaxed); overflow-wrap: anywhere; white-space: pre-wrap; }
.rating-reply { margin-top: var(--space-4); padding-left: var(--space-3); border-left: 2px solid color-mix(in srgb, var(--ref-brand) 38%, var(--ref-line)); }
.rating-reply strong { color: var(--ref-ink); font-size: var(--text-xs); }
.rating-reply p { margin-top: var(--space-1); color: var(--ref-ink-soft); font-size: var(--text-sm); line-height: var(--leading-relaxed); overflow-wrap: anywhere; white-space: pre-wrap; }
.rating-card__foot { display: flex; justify-content: flex-end; margin-top: var(--space-4); }
.reply-form { display: grid; gap: var(--space-3); margin-top: var(--space-4); padding-top: var(--space-4); border-top: 1px solid var(--ref-line); }
.reply-form label { display: grid; gap: var(--space-2); }
.reply-form label > span { color: var(--ref-ink); font-size: var(--text-xs); font-weight: 600; }
.reply-error { color: var(--ref-danger); font-size: var(--text-xs); }
.reply-form__actions { display: flex; justify-content: flex-end; gap: var(--space-2); }

@media (max-width: 700px) {
  .rating-card__top { flex-direction: column; }
  .rating-tags { justify-content: flex-start; }
  .rating-toolbar .toolbar { align-items: flex-start; flex-direction: column; }
}
</style>
