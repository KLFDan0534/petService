<template>
  <Container class-name="pb-20">
    <main>
      <header class="pb-6 pt-8">
        <h1 class="font-cute text-title">我的评价</h1>
        <p class="mt-1 text-ink-2">完成服务后提交的评价都会显示在这里。</p>
      </header>

      <Loaded :load="load" loading-label="正在取来给你看" error-title="我的评价没有加载出来">
        <ul v-if="list.length" class="mt-3 divide-y-2 divide-line border-y-2 border-outline">
          <li v-for="item in list" :key="item.id_wsh" class="py-5">
            <div class="flex flex-wrap items-center gap-x-3 gap-y-1">
              <h2 class="font-cute text-item">{{ item.service_name_wsh || '服务评价' }}</h2>
              <Tag tone="done">{{ scoreOf(item) }} 分</Tag>
            </div>
            <p class="mt-1 text-ink-2 tabular-nums">{{ dateOf(item) }}</p>
            <p v-if="item.content_wsh" class="mt-2">{{ item.content_wsh }}</p>
            <p v-else class="mt-2 text-ink-2">未填写文字评价</p>
            <div v-if="item.reply_wsh" class="mt-3 border-l-4 border-outline pl-3">
              <strong class="text-ink-2">商家回复</strong>
              <p class="mt-1">{{ item.reply_wsh }}</p>
            </div>
            <div class="mt-3 flex items-center gap-4">
              <AppLink v-if="item.service_id_wsh" :href="`/services/${item.service_id_wsh}`" label="服务详情">看看这个服务</AppLink>
              <AppLink v-if="item.order_id_wsh" :href="`/orders/${item.order_id_wsh}`" label="订单详情">看订单</AppLink>
            </div>
          </li>
        </ul>

        <div v-else class="mt-4">
          <StatePanel art="empty" title="这里还没有评价">
            <template #action>
              <AppLink href="/orders" label="去评价" :class="buttonClass()">去我的订单看看</AppLink>
            </template>
            完成服务后可以在订单里评价。
          </StatePanel>
        </div>
      </Loaded>
    </main>
  </Container>
</template>

<script setup>
import { computed, onMounted, reactive } from 'vue'
import { getMyServiceComments } from '@/api/service'
import AppLink from '@/petcare/ui/AppLink.vue'
import Container from '@/petcare/ui/Container.vue'
import Loaded from '@/petcare/ui/Loaded.vue'
import StatePanel from '@/petcare/ui/StatePanel.vue'
import Tag from '@/petcare/ui/Tag.vue'
import { buttonClass } from '@/petcare/ui/buttonClass'

const load = reactive({ data: undefined, error: '', loading: false, retry: () => {} })

const list = computed(() => (load.data || []))

function scoreOf(item) {
  return Math.min(5, Math.max(0, Number(item.score_wsh) || 0))
}

function dateOf(item) {
  const value = item.created_at_wsh
  if (!value) return ''
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString('zh-CN')
}

async function loadReviews() {
  load.loading = true
  load.error = ''
  try {
    const res = await getMyServiceComments()
    if (res?.code !== 200) throw new Error(res?.message || '我的评价没有加载出来')
    load.data = Array.isArray(res.data) ? res.data : []
  } catch (error) {
    load.error = error?.response?.data?.message || error?.message || '我的评价没有加载出来'
  } finally {
    load.loading = false
  }
}
load.retry = () => loadReviews()

onMounted(() => {
  void loadReviews()
})
</script>
