<template>
  <section>
    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="visibleOrders.length === 0" class="empty-state">
      <h3>{{ emptyText }}</h3>
      <p v-if="subTab === 'pool'" class="empty-hint">新订单会自动出现。支付后 30 分钟无人接单，系统会尝试自动派单。</p>
    </div>
    <div v-else class="order-list">
      <article v-for="order in visibleOrders" :key="order.id_wsh" class="order-card">
        <KeeperPetPhoto :order="order" />
        <header class="order-card__header">
          <div>
            <h3>{{ order.pet_name_wsh || (order.pet_id_wsh ? '宠物 #' + order.pet_id_wsh : '宠物') }} · {{ order.service_name_wsh || '寄养订单' }}</h3>
            <div class="order-no">{{ order.order_no_wsh }} · 主人 {{ order.owner_name_wsh || (order.owner_id_wsh ? '#' + order.owner_id_wsh : '未提供') }}</div>
          </div>
          <span :class="['badge', getStatusBadge(OrderStatus, order.status_wsh)]">{{ getStatusLabel(OrderStatus, order.status_wsh) }}</span>
        </header>
        <div v-if="showPaymentCountdown(order)" class="payment-countdown">
          <span>支付剩余</span>
          <strong>{{ paymentCountdownText(order) }}</strong>
          <small>未支付订单暂不能接单</small>
        </div>
        <div class="order-grid">
          <div>{{ order.start_date_wsh }} 至 {{ order.end_date_wsh }}</div>
          <div>{{ order.merchant_name_wsh || '送达门店' }} · {{ order.merchant_address_wsh || order.delivery_address_wsh || '地址待确认' }}</div>
          <div v-if="['pending','paid','confirmed'].includes(order.status_wsh)">送养 {{ formatDateTime(order.delivery_time_wsh) }} · 接收截止 {{ formatDateTime(order.receiver_available_end_wsh) }}</div>
        </div>
        <footer class="order-actions">
          <!-- 池子里的订单尚未分配负责人，只能抢单：不能出现拒单/接单/动态入口，
               否则点进去看到的是别人订单的履约时间线（后端也会 403） -->
          <template v-if="subTab === 'pool'">
            <button
              class="btn btn-primary btn-sm"
              :disabled="processingOrderNo === order.order_no_wsh"
              @click="$emit('claim', order)"
            >{{ processingOrderNo === order.order_no_wsh ? '抢单中...' : '抢单' }}</button>
          </template>
          <template v-else>
            <button v-if="order.status_wsh === 'paid'" class="btn btn-danger btn-sm" :disabled="processingOrderNo === order.order_no_wsh" @click="$emit('reject', order)">拒单</button>
            <span v-else-if="order.status_wsh === 'pending'" class="order-waiting-note">待付款，暂不能接单</span>
            <button v-if="order.status_wsh === 'confirmed'" class="btn btn-primary btn-sm" @click="openReceiveModal(order)">确认接收</button>
            <button v-if="order.status_wsh === 'received'" class="btn btn-primary btn-sm" @click="openStartModal(order)">开始服务</button>
            <button v-if="order.status_wsh === 'in_progress'" class="btn btn-success btn-sm" :disabled="processingOrderNo === order.order_no_wsh" @click="openCheckoutModal(order)">确认接走</button>
            <!-- 订单上下文的次要操作（发动态 / 聊天）由页面按订单注入，组件本身不关心 -->
            <slot name="order-extra" :order="order" />
          </template>
        </footer>
      </article>
    </div>

    <AppDialog :visible="!!receivingOrder" :width="420" :title="'确认接收宠物'" @close="closeReceiveModal">
      <div class="dialog-body">
        <p class="modal-hint">{{ receivingOrder.order_no_wsh }} · {{ receivingOrder.pet_name_wsh || '宠物' }}</p>
        <input v-model="receiveForm.handover_code_wsh" class="form-control code-input" inputmode="numeric" maxlength="4" placeholder="输入4位交接码">
        <p class="modal-hint" :style="{ color: receiveForm.received_latitude_wsh ? '#2e7d32' : '#c62828' }">
          <template v-if="locating">正在获取当前位置…</template>
          <template v-else-if="receiveForm.received_latitude_wsh">已获取当前位置，可确认接收</template>
          <template v-else>未获取到定位（不影响接收）</template>
          <button
            v-if="!locating"
            type="button"
            style="margin-left:6px;background:none;border:0;padding:0;color:inherit;text-decoration:underline;cursor:pointer"
            @click="locateForReceive"
          >重新定位</button>
        </p>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="closeReceiveModal">取消</button>
        <button class="btn btn-primary btn-sm" :disabled="receiving" @click="submitReceive">{{ receiving ? '提交中...' : '确认接收' }}</button>
      </template>
    </AppDialog>

    <AppDialog :visible="!!startingOrder" :width="500" title="开始服务" @close="closeStartModal">
      <div class="dialog-body">
        <p class="modal-hint">{{ startingOrder.order_no_wsh }} · {{ startingOrder.pet_name_wsh || '宠物' }}</p>
        <input ref="startPhotoInput" type="file" accept="image/*" style="display:none" @change="onStartPhotoChange">
        <img v-if="startPhotoPreview" class="start-photo" :src="startPhotoPreview" alt="开始照片预览">
        <button type="button" class="btn btn-outline" :disabled="startUploading" @click="startPhotoInput?.click()">
          {{ startPhotoPreview ? '更换照片' : '选择开始照片' }}
        </button>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="closeStartModal">取消</button>
        <button class="btn btn-primary btn-sm" :disabled="startUploading || !startPhotoFile" @click="submitStart">{{ startUploading ? '上传中...' : '开始服务' }}</button>
      </template>
    </AppDialog>

    <!-- 确认接走：必须由主人出示独立 4 位接走码（送达码不能用于接走） -->
    <AppDialog :visible="!!checkoutOrder" :width="420" :title="'确认接走'" @close="closeCheckoutModal">
      <div class="dialog-body">
        <p class="modal-hint">{{ checkoutOrder.order_no_wsh }} · {{ checkoutOrder.pet_name_wsh || '宠物' }}</p>
        <input
          v-model="checkoutForm.pickup_code_wsh"
          data-testid="pickup-code-input"
          class="form-control code-input"
          inputmode="numeric"
          maxlength="4"
          placeholder="输入主人出示的4位接走码"
        >
        <p class="modal-hint">
          请在宠物交还主人后确认，接走码核验通过后订单即完成。
        </p>
        <p v-if="checkoutError" class="modal-hint" style="color:#c62828">{{ checkoutError }}</p>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="closeCheckoutModal">取消</button>
        <button class="btn btn-primary btn-sm" :disabled="completing" @click="submitCheckout">
          {{ completing ? '提交中...' : '确认接走' }}
        </button>
      </template>
    </AppDialog>
  </section>
</template>

<script setup>
import KeeperPetPhoto from './KeeperPetPhoto.vue'
import { computed, onUnmounted, reactive, ref, watch } from 'vue'
import { OrderStatus, getStatusBadge, getStatusLabel } from '@/constants/statusMaps'
import AppDialog from '@/components/common/AppDialog.vue'
import { getCurrentAddress } from '@/composables/useAmapLocation'
import { formatPaymentTimeoutRemaining, getPaymentTimeoutRemaining } from '@/utils/orderPaymentTimeout'
import { formatDateTime as utilFormatDateTime } from '@/utils/format'

// 生产构建不渲染调试开关：避免有人勾一下绕过 500 米交接围栏

const props = defineProps({
  poolOrders: { type: Array, default: () => [] },
  activeOrders: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  subTab: { type: String, default: 'pool' },
  receiving: { type: Boolean, default: false },
  startUploading: { type: Boolean, default: false },
  processingOrderNo: { type: String, default: '' },
  modalKey: { type: Number, default: 0 },
  nowMs: { type: Number, default: () => Date.now() },
})
const emit = defineEmits(['reject', 'claim', 'receive', 'start', 'checkout'])

const visibleOrders = computed(() => props.subTab === 'pool' ? props.poolOrders : props.activeOrders)
const emptyText = computed(() => {
  if (props.subTab === 'pool') return '暂无可抢订单'
  return '当前分类暂无订单'
})

// 父组件每次要关弹窗就把 modalKey 加一，这里跟着把三个弹窗的状态都清干净
watch(() => props.modalKey, () => {
  receivingOrder.value = null
  startingOrder.value = null
  checkoutOrder.value = null
  receiveForm.handover_code_wsh = ''
  checkoutForm.pickup_code_wsh = ''
  checkoutError.value = ''
  clearStartPhoto()
})

const receivingOrder = ref(null)
const startingOrder = ref(null)
const checkoutOrder = ref(null)
const checkoutError = ref('')
const checkoutForm = reactive({ pickup_code_wsh: '' })
const completing = computed(() => checkoutOrder.value != null
  && props.processingOrderNo === checkoutOrder.value.order_no_wsh)
const receiveForm = reactive({
  handover_code_wsh: '',
  received_address_wsh: '',
  received_latitude_wsh: null,
  received_longitude_wsh: null,
  received_accuracy_wsh: null,
})
const locating = ref(false)
const startPhotoInput = ref(null)
const startPhotoFile = ref(null)
const startPhotoPreview = ref('')

// 离开页面时把预览地址还回去，不然这张图会一直挂在内存里
onUnmounted(() => {
  revokeStartPhotoPreview()
})

async function openReceiveModal(order) {
  receivingOrder.value = order
  receiveForm.handover_code_wsh = ''
  receiveForm.received_address_wsh = ''
  receiveForm.received_latitude_wsh = null
  receiveForm.received_longitude_wsh = null
  receiveForm.received_accuracy_wsh = null
  await locateForReceive()
}

// 打开弹窗就先取一次位置，失败不阻断——用户可以点"重新定位"或勾调试开关
async function locateForReceive() {
  locating.value = true
  try {
    const loc = await getCurrentAddress()
    receiveForm.received_latitude_wsh = loc?.latitude_wsh ?? null
    receiveForm.received_longitude_wsh = loc?.longitude_wsh ?? null
    receiveForm.received_accuracy_wsh = loc?.accuracy_wsh ?? null
    receiveForm.received_address_wsh = loc?.address_wsh ?? ''
  } catch (_) {
    receiveForm.received_latitude_wsh = null
    receiveForm.received_longitude_wsh = null
    receiveForm.received_accuracy_wsh = null
  } finally {
    locating.value = false
  }
}

function closeReceiveModal() {
  receivingOrder.value = null
  receiveForm.handover_code_wsh = ''
}

function openCheckoutModal(order) {
  checkoutOrder.value = order
  checkoutForm.pickup_code_wsh = ''
  checkoutError.value = ''
}

function closeCheckoutModal() {
  checkoutOrder.value = null
  checkoutForm.pickup_code_wsh = ''
  checkoutError.value = ''
}

// 接走码必须是 4 位数字，格式不对直接返回，不发请求（避免把送达码/空值当接走码提交）
function submitCheckout() {
  if (!checkoutOrder.value) return
  const code = String(checkoutForm.pickup_code_wsh || '').trim()
  if (!/^\d{4}$/.test(code)) {
    checkoutError.value = '请输入 4 位数字接走码'
    return
  }
  checkoutError.value = ''
  emit('checkout', {
    order_no_wsh: checkoutOrder.value.order_no_wsh,
    pickup_code_wsh: code,
  })
}

// 交接码必须是 4 位数字，格式不对就直接返回，不发请求
function submitReceive() {
  if (!receivingOrder.value) return
  if (!/^\d{4}$/.test(receiveForm.handover_code_wsh.trim())) return
  emit('receive', {
    order_no_wsh: receivingOrder.value.order_no_wsh,
    handover_code_wsh: receiveForm.handover_code_wsh.trim(),
    received_address_wsh: receiveForm.received_address_wsh,
    received_latitude_wsh: receiveForm.received_latitude_wsh,
    received_longitude_wsh: receiveForm.received_longitude_wsh,
    received_accuracy_wsh: receiveForm.received_accuracy_wsh,
  })
}

function openStartModal(order) {
  startingOrder.value = order
  clearStartPhoto()
}

function closeStartModal() {
  startingOrder.value = null
  clearStartPhoto()
}

function onStartPhotoChange(event) {
  const file = event.target.files?.[0]
  revokeStartPhotoPreview()
  startPhotoFile.value = file || null
  startPhotoPreview.value = file ? URL.createObjectURL(file) : ''
}

function clearStartPhoto() {
  revokeStartPhotoPreview()
  startPhotoFile.value = null
  startPhotoPreview.value = ''
  if (startPhotoInput.value) startPhotoInput.value.value = ''
}

// 换照片前先把上一张的预览地址还掉，否则每换一次就多留一份
function revokeStartPhotoPreview() {
  if (startPhotoPreview.value) {
    URL.revokeObjectURL(startPhotoPreview.value)
    startPhotoPreview.value = ''
  }
}

function submitStart() {
  if (!startingOrder.value || !startPhotoFile.value) return
  emit('start', startingOrder.value.order_no_wsh, startPhotoFile.value)
}

function formatDateTime(value) {
  return utilFormatDateTime(value, { format: 'compact', fallback: '-' })
}

// 只有待付款、并且付款倒计时还没走完的订单才显示这条提醒
function showPaymentCountdown(order) {
  return order?.status_wsh === 'pending' && getPaymentTimeoutRemaining(order, props.nowMs) != null
}

function paymentCountdownText(order) {
  return formatPaymentTimeoutRemaining(getPaymentTimeoutRemaining(order, props.nowMs))
}
</script>

<style scoped>
.order-list { border: 1px solid var(--ref-line); border-radius: var(--radius-md); background: var(--ref-surface); }
.order-card { display: grid; grid-template-columns: 40px minmax(200px, 1fr) minmax(240px, 1.3fr) minmax(272px, 1fr); align-items: center; column-gap: var(--space-md); padding: var(--space-lg); overflow-wrap: anywhere; }
.order-card + .order-card { border-top: 1px solid var(--ref-line); }
.order-card__header { display: flex; flex-wrap: wrap; gap: var(--space-sm); align-items: start; }
.order-card__header h3 { font-size: 16px; margin: 0 0 var(--space-xs); font-weight: 600; }
.order-no, .order-grid, .order-waiting-note { font-size: 12px; color: var(--ref-muted); line-height: 1.6; font-variant-numeric: tabular-nums; }
.order-grid > :first-child { font-size: 14px; color: var(--ref-ink); margin-bottom: var(--space-xs); }
.order-actions { display: flex; gap: var(--space-sm); flex-wrap: wrap; justify-content: end; align-items: center; }
.order-actions .btn-primary, .order-actions .btn-success { order: 1; }
.payment-countdown { grid-column: 2 / -1; grid-row: 2; }

.empty-hint {
  margin: 8px 0 0;
  color: var(--color-muted-foreground);
  font-size: 13px;
  max-width: 420px;
  text-align: center;
}
.dialog-body { display: grid; gap: 12px; }
.modal-hint { margin: 0; color: var(--color-muted-foreground); font-size: 13px; }
.code-input { max-width: 180px; font-size: 22px; letter-spacing: 4px; text-align: center; }
.start-photo { width: 100%; max-height: 42vh; object-fit: contain; background: var(--ref-sand); border-radius: 14px; }
.loading, .empty-state { text-align: center; padding: 40px 20px; }
</style>
