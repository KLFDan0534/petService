<template>
  <Container class-name="pb-20">
    <main>
      <header class="flex flex-wrap items-center justify-between gap-3 pb-6 pt-8">
        <h1 class="font-cute text-title">我的订单</h1>
        <AppLink href="/my-reviews" label="我的评价" :class="buttonClass('secondary')">
          <StarIcon :size="18" :stroke-width="2.5" aria-hidden="true" />
          我的评价
        </AppLink>
      </header>

      <div
        role="group"
        aria-label="订单状态"
        class="-mx-4 flex min-w-0 gap-1.5 overflow-x-auto px-4 py-2.5 [scrollbar-width:none] md:mx-0 md:px-1"
      >
        <button
          v-for="item in GROUPS"
          :key="item.value"
          type="button"
          :aria-pressed="group === item.value"
          :class="[
            'wobble-sm flex h-control shrink-0 items-center gap-1.5 whitespace-nowrap border-2 px-3 transition-colors duration-150 ease-out',
            group === item.value
              ? 'border-outline bg-surface font-bold text-ink'
              : 'border-transparent text-ink-2 hover:bg-sunken hover:text-ink',
          ]"
          @click="group = item.value"
        >
          {{ item.label }}
        </button>
      </div>

      <Loaded :load="load" loading-label="正在取来给你看" error-title="我的订单没有加载出来">
        <ul v-if="list.length" class="mt-3 divide-y-2 divide-line border-y-2 border-outline">
          <li
            v-for="order in list"
            :key="order.id_wsh"
            class="grid grid-cols-[96px_minmax(0,1fr)] gap-x-4 gap-y-3 py-5 sm:grid-cols-[144px_minmax(0,1fr)_auto] sm:items-center sm:gap-x-6"
          >
            <div class="wobble-sm aspect-[3/2] overflow-hidden border-2 border-outline">
              <Photo :src="coverOf(order)" />
            </div>
            <div class="min-w-0">
              <div class="flex flex-wrap items-center gap-x-3 gap-y-1">
                <h2 class="font-cute text-item">{{ order.service_name_wsh }}</h2>
                <Tag :tone="statusOf(order).tone">{{ statusOf(order).label }}</Tag>
              </div>
              <p class="mt-1 text-ink-2">{{ order.pet_name_wsh }}，{{ order.merchant_name_wsh }}</p>
              <p class="tabular-nums text-ink-2">{{ order.start_date_wsh }}</p>
            </div>
            <div class="col-span-2 flex items-center justify-between gap-4 sm:col-span-1 sm:flex-col sm:items-end">
              <span class="font-bold tabular-nums">¥{{ formatPrice(amountOf(order)) }}</span>
              <AppLink
                :href="`/orders/${order.id_wsh}`"
                label="订单详情"
                :class="buttonClass(order.status_wsh === 'pending' ? 'primary' : 'secondary')"
              >
                {{ order.status_wsh === 'pending' ? '去付款' : '看订单' }}
              </AppLink>
            </div>
          </li>
        </ul>

        <div v-else class="mt-4">
          <StatePanel art="empty" title="这里还没有订单">
            <template #action>
              <AppLink href="/services" label="预约服务" :class="buttonClass()">去看看服务</AppLink>
            </template>
            约好的服务会按时间排在这里。
          </StatePanel>
        </div>

        <div v-if="list.length && hasMore" class="mt-4 flex justify-center">
          <Button variant="secondary" :busy-label="loadingMore && '加载中…'" @click="loadMore">加载更多</Button>
        </div>
      </Loaded>
    </main>
  </Container>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { scrollMyOrders } from '@/api/order'
import { useAppStore } from '@/stores/app'
import { parseImages } from '@/utils/media'
import { formatPrice } from '@/petcare/lib/format'
import { StarIcon } from 'lucide-vue-next'
import AppLink from '@/petcare/ui/AppLink.vue'
import Button from '@/petcare/ui/Button.vue'
import { buttonClass } from '@/petcare/ui/buttonClass'
import Container from '@/petcare/ui/Container.vue'
import Loaded from '@/petcare/ui/Loaded.vue'
import Photo from '@/petcare/ui/Photo.vue'
import StatePanel from '@/petcare/ui/StatePanel.vue'
import Tag from '@/petcare/ui/Tag.vue'

// 分组与状态口径照抄导出稿「我的订单」（src/ijvuaEhDuvLAcQsJwHSc69.screen）
const GROUPS = [
  { value: 'all', label: '全部' },
  { value: 'pending', label: '待付款', statuses: ['pending'] },
  { value: 'active', label: '进行中', statuses: ['paid', 'confirmed', 'received', 'in_progress'] },
  { value: 'completed', label: '已完成', statuses: ['completed'] },
  { value: 'refund', label: '退款', statuses: ['refunding', 'refunded'] },
  { value: 'cancelled', label: '已取消', statuses: ['cancelled'] },
]
const STATUS = {
  pending: { label: '待付款', tone: 'wait' },
  paid: { label: '已付款', tone: 'wait' },
  confirmed: { label: '已接单', tone: 'active' },
  received: { label: '已接收', tone: 'active' },
  in_progress: { label: '服务中', tone: 'active' },
  completed: { label: '已完成', tone: 'done' },
  cancelled: { label: '已取消', tone: 'ended' },
  refunding: { label: '退款中', tone: 'problem' },
  refunded: { label: '已退款', tone: 'ended' },
}

const appStore = useAppStore()
const group = ref('all')
const cursor = ref('')
const hasMore = ref(false)
const loadingMore = ref(false)
// Loaded 认的加载状态：data 为 undefined 时显示加载中，error 有值时显示出错
const load = reactive({ data: undefined, error: '', loading: false, retry: () => {} })

const list = computed(() => {
  const wanted = GROUPS.find(item => item.value === group.value)?.statuses
  return (load.data || []).filter(order => !wanted || wanted.includes(order.status_wsh))
})

function statusOf(order) {
  const status = STATUS[order.status_wsh]
  return { label: status?.label ?? order.status_wsh ?? '', tone: status?.tone ?? 'ended' }
}

function amountOf(order) {
  return order.final_amount_wsh ?? order.total_amount_wsh ?? order.settlement_amount_wsh ?? 0
}

// 真实服务图优先（服务主表 → 下单快照），都没有时 Photo 显示爪印占位
function coverOf(order) {
  return parseImages(order.service_images_wsh)[0]
    || parseImages(order.snapshot_wsh?.service_snapshot_wsh?.images_wsh)[0]
    || ''
}

async function loadOrders({ more = false } = {}) {
  if (more) loadingMore.value = true
  else {
    load.loading = true
    load.error = ''
  }
  try {
    const params = { size: 100 }
    if (more && cursor.value) params.cursor = cursor.value
    const res = await scrollMyOrders(params)
    if (res?.code !== 200) throw new Error(res?.message || '订单没有加载出来')
    const payload = res.data || {}
    const rows = Array.isArray(payload.list_wsh) ? payload.list_wsh : []
    load.data = more ? [...(load.data || []), ...rows] : rows
    cursor.value = payload.next_cursor_wsh || ''
    hasMore.value = Boolean(payload.has_more_wsh)
  } catch (error) {
    const message = error?.response?.data?.message || error?.message || '订单没有加载出来'
    if (more) appStore.addToast(message, 'error')
    else load.error = message
  } finally {
    load.loading = false
    loadingMore.value = false
  }
}
load.retry = () => loadOrders()

function loadMore() {
  if (loadingMore.value || !hasMore.value) return
  void loadOrders({ more: true })
}

onMounted(() => {
  void loadOrders()
})
</script>
