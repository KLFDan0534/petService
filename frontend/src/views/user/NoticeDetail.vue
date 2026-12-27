<template>
  <div class="notice-detail-page section-stack">
    <nav class="breadcrumb" aria-label="面包屑">
      <router-link to="/dashboard">首页</router-link>
      <span aria-hidden="true">/</span>
      <router-link to="/notifications">站内通知</router-link>
      <span aria-hidden="true">/</span>
      <span>公告详情</span>
    </nav>

    <LoadingSpinner v-if="loading" text="正在加载公告…" />

    <EmptyState
      v-else-if="!notice"
      icon="告"
      title="公告不存在或已删除"
      description="它可能已经下线，返回通知列表看看其他消息。"
    >
      <button type="button" class="btn btn-primary" @click="router.back()">返回通知</button>
    </EmptyState>

    <template v-else>
      <PageHeader :title="notice.title_wsh || '平台公告'" :description="`发布于 ${formatDateTime(notice.created_at_wsh)}`" />

      <article class="card notice-article">
        <p class="notice-article__content">{{ notice.content_wsh || '暂无内容' }}</p>
      </article>

      <div class="notice-foot">
        <button type="button" class="btn btn-primary" @click="router.back()">返回通知列表</button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import { getNoticeById, markNoticeRead } from '@/api/notice'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const notice = ref(null)
const loading = ref(true)

onMounted(async () => {
  try {
    const res = await getNoticeById(route.params.id)
    if (res.code === 200) notice.value = res.data
  } catch (error) {
    notice.value = null
  } finally {
    loading.value = false
  }

  // 阅读回执失败不影响正文展示
  markNoticeRead(route.params.id).catch(() => {})
})
</script>

<style scoped>
.notice-detail-page {
  width: 100%;
  max-width: var(--layout-max);
  margin-inline: auto;
}

.notice-article {
  max-width: 760px;
}

.notice-article__content {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.notice-foot {
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}
</style>
