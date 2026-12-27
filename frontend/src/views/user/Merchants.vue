<template>
  <div class="page-shell merchants-page">
    <PageHeader
      title="门店"
      description="查看门店资质、营业状态与服务信息，再决定是否预约。"
    >
      <button
        type="button"
        class="btn btn-outline"
        :disabled="loading || locating"
        @click="nearbySearch"
      >
        {{ locating ? '定位中…' : nearby ? '查看全部门店' : '附近优先' }}
      </button>
    </PageHeader>

    <div class="stat-grid merchants-stats" aria-label="门店概览">
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : merchants.length }}</p>
        <p class="stat-label">门店总数</p>
      </div>
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : openCount }}</p>
        <p class="stat-label">营业中</p>
      </div>
      <div class="stat-card">
        <p class="stat-value">{{ loading ? '--' : visible.length }}</p>
        <p class="stat-label">当前筛选结果</p>
      </div>
    </div>

    <div class="toolbar">
      <div class="toolbar__group filter-group">
        <label class="search-field">
          <span class="sr-only">搜索门店</span>
          <input
            v-model="keyword"
            type="search"
            placeholder="搜索门店名称、地址或描述"
            aria-label="搜索门店"
          >
        </label>
        <div class="filter-chips" role="group" aria-label="排序方式">
          <button
            v-for="option in SORTS"
            :key="option.key"
            type="button"
            class="btn btn-sm"
            :class="{ 'is-selected': sort === option.key }"
            :aria-pressed="sort === option.key"
            @click="sort = option.key"
          >
            {{ option.label }}
          </button>
          <button
            type="button"
            class="btn btn-sm"
            :class="{ 'is-selected': openOnly }"
            :aria-pressed="openOnly"
            @click="openOnly = !openOnly"
          >
            只看营业中
          </button>
        </div>
      </div>

      <div class="toolbar__group merchant-actions">
        <label class="radius-field">
          <span>半径</span>
          <input
            v-model="radius"
            type="number"
            min="1"
            max="100"
            placeholder="5 km"
            aria-label="附近搜索半径（公里）"
            @keyup.enter="nearbySearch"
          >
        </label>
        <button type="button" class="btn btn-sm btn-outline" :disabled="openingMyMerchant" @click="openMyMerchant">
          {{ openingMyMerchant ? '查询中…' : '我的商家' }}
        </button>
        <button type="button" class="btn btn-sm btn-primary" @click="openRegister">注册商家</button>
      </div>
    </div>

    <section aria-labelledby="merchant-list-title">
      <div class="section-heading">
        <div>
          <h2 id="merchant-list-title">{{ nearby ? '附近的门店' : '全部门店' }}</h2>
          <p>{{ nearby ? '按当前位置的直线距离排序，距离仅供参考。' : '支持按名称、地址或描述搜索。' }}</p>
        </div>
      </div>

      <div v-if="loading" class="loading" role="status">
        <LoadingSpinner />
        <span>{{ locating ? '正在获取位置并搜索附近门店' : '正在加载门店' }}</span>
      </div>

      <EmptyState
        v-else-if="errorMsg"
        icon="!"
        title="门店加载失败"
        :description="errorMsg"
      >
        <button type="button" class="btn btn-primary" @click="reload">重试</button>
      </EmptyState>

      <template v-else-if="visible.length">
        <div class="merchant-grid">
          <article
            v-for="merchant in pagedMerchants"
            :key="merchant.id_wsh"
            class="card merchant-card"
            role="button"
            tabindex="0"
            :aria-label="`查看 ${merchant.name_wsh || '门店'} 详情`"
            @click="viewMerchant(merchant.id_wsh)"
            @keydown.enter.self="viewMerchant(merchant.id_wsh)"
            @keydown.space.self.prevent="viewMerchant(merchant.id_wsh)"
          >
            <div class="merchant-media">
              <MediaWithFallback
                :src="merchant.business_license_wsh"
                :alt="`${merchant.name_wsh || '门店'}的照片`"
                :placeholder="merchant.name_wsh"
              />
              <span
                :class="[
                  'badge',
                  Number(merchant.store_status_wsh) === 1 ? 'badge-success' : 'badge-secondary',
                  'store-badge',
                ]"
              >
                {{ getStatusLabel(MerchantStoreStatus, merchant.store_status_wsh) }}
              </span>
            </div>

            <div class="merchant-body">
              <div class="merchant-title-row">
                <h3>{{ merchant.name_wsh || merchant.username_wsh || '未命名门店' }}</h3>
                <span :class="['badge', getStatusBadge(MerchantStatus, merchant.status_wsh)]">
                  {{ getStatusLabel(MerchantStatus, merchant.status_wsh) }}
                </span>
              </div>

              <div class="merchant-meta">
                <span class="rating"><span aria-hidden="true">★</span> {{ Number(merchant.rating_wsh || 0).toFixed(1) }}</span>
                <span v-if="merchant.distance_wsh">{{ formatDistanceKm(merchant.distance_wsh) }}</span>
                <span v-if="merchant.address_wsh" class="merchant-address">{{ merchant.address_wsh }}</span>
              </div>

              <p v-if="merchant.description_wsh" class="merchant-description">{{ merchant.description_wsh }}</p>

              <div v-if="(merchant.qualifications_wsh || []).length" class="qualification-tags">
                <span
                  v-for="qualification in merchant.qualifications_wsh"
                  :key="qualification.id_wsh"
                  class="badge"
                >
                  {{ qualification.status_wsh === 'approved' ? '已认证' : '资质待审' }}
                </span>
              </div>

              <div class="merchant-foot">
                <span>查看门店详情</span>
                <span aria-hidden="true">→</span>
              </div>
            </div>
          </article>
        </div>

        <PaginationBar
          :page="safePage"
          :page-size="pageSize"
          :total="visible.length"
          :show-page-size="false"
          label="门店列表分页"
          @update:page="page = $event"
        />
      </template>

      <EmptyState
        v-else
        icon="店"
        title="没有符合条件的门店"
        description="试试清空搜索词，或关闭“只看营业中”。"
      >
        <button type="button" class="btn btn-outline" @click="resetFilter">清空筛选</button>
      </EmptyState>
    </section>

    <AppDialog
      :visible="showMerchantForm"
      :title="editingMerchantId ? '编辑商家' : '注册商家'"
      description="填写基础信息并选择地址，提交后进入平台审核。"
      size="wide"
      @close="closeMerchantForm"
    >
      <form id="merchant-form" class="merchant-form" @submit.prevent="saveMerchant">
        <label class="form-field" for="mf-name">
          <span>商家名称</span>
          <input id="mf-name" v-model.trim="merchantForm.name_wsh" required placeholder="请输入商家名称">
        </label>
        <label class="form-field" for="mf-desc">
          <span>门店描述</span>
          <textarea id="mf-desc" v-model.trim="merchantForm.description_wsh" rows="3" placeholder="简要介绍门店服务"></textarea>
        </label>
        <label class="form-field" for="mf-phone">
          <span>联系电话</span>
          <input id="mf-phone" v-model.trim="merchantForm.phone_wsh" inputmode="tel" placeholder="请输入联系电话">
        </label>
        <div class="form-field">
          <span>资质照片</span>
          <div class="upload-row">
            <input
              ref="merchantQualificationInput"
              type="file"
              accept="image/*"
              class="sr-only"
              :disabled="qualificationUploading"
              @change="uploadMerchantQualification"
            >
            <button
              type="button"
              class="btn btn-outline btn-sm"
              :disabled="qualificationUploading"
              @click="merchantQualificationInput?.click()"
            >
              {{ qualificationUploading ? '上传中…' : '选择图片' }}
            </button>
            <span class="field-hint">
              {{ merchantForm.qualification_image_wsh ? '资质图片已上传' : '支持常见图片格式' }}
            </span>
          </div>
        </div>
        <div class="form-field">
          <span>门店地址</span>
          <AmapAddressPicker
            v-model="merchantForm.address_wsh"
            v-model:latitude="merchantForm.latitude_wsh"
            v-model:longitude="merchantForm.longitude_wsh"
            placeholder="搜索地址或点选位置"
          />
        </div>
      </form>

      <template #footer>
        <button type="button" class="btn btn-outline" :disabled="submitting" @click="closeMerchantForm">取消</button>
        <button type="submit" form="merchant-form" class="btn btn-primary" :disabled="submitting || qualificationUploading">
          {{ submitting ? '提交中…' : editingMerchantId ? '保存修改' : '提交审核' }}
        </button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import {
  createMerchant,
  getMerchants,
  getMyMerchant,
  getNearbyMerchants,
  updateMerchant,
} from '@/api/merchant'
import { uploadFileToDirectory } from '@/api/file'
import AmapAddressPicker from '@/components/common/AmapAddressPicker.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import PageHeader from '@/components/common/PageHeader.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { getCurrentAddress } from '@/composables/useAmapLocation'
import { formatDistanceKm } from '@/composables/useServiceDistance'
import {
  MerchantStatus,
  MerchantStoreStatus,
  getStatusBadge,
  getStatusLabel,
} from '@/constants/statusMaps'
import { ensureProfileRequirement, PROFILE_ACTIONS } from '@/utils/profileRequirements'

const SORTS = [
  { key: 'rating', label: '评分优先' },
  { key: 'distance', label: '距离优先' },
  { key: 'orders', label: '服务单量' },
]
const PAGE_SIZE = 9

const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()

const merchants = ref([])
const loading = ref(true)
const locating = ref(false)
const errorMsg = ref('')
const nearby = ref(false)
const radius = ref('')
const keyword = ref('')
const sort = ref('rating')
const openOnly = ref(false)
const page = ref(1)
const pageSize = PAGE_SIZE

const showMerchantForm = ref(false)
const editingMerchantId = ref(null)
const submitting = ref(false)
const qualificationUploading = ref(false)
const openingMyMerchant = ref(false)
const merchantQualificationInput = ref(null)
let listRequestVersion = 0

const merchantForm = reactive({
  name_wsh: '',
  description_wsh: '',
  phone_wsh: '',
  address_wsh: '',
  latitude_wsh: null,
  longitude_wsh: null,
  qualification_image_wsh: '',
  business_license_wsh: '',
})

const openCount = computed(() => merchants.value.filter(item => Number(item.store_status_wsh) === 1).length)

const filtered = computed(() => {
  let list = merchants.value
  const normalizedKeyword = keyword.value.trim().toLowerCase()
  if (normalizedKeyword) {
    list = list.filter((merchant) => {
      const haystack = [merchant.name_wsh, merchant.address_wsh, merchant.description_wsh]
        .filter(Boolean)
        .join(' ')
        .toLowerCase()
      return haystack.includes(normalizedKeyword)
    })
  }
  if (openOnly.value) list = list.filter(item => Number(item.store_status_wsh) === 1)
  return list
})

const visible = computed(() => {
  const sorters = {
    rating: (a, b) => Number(b.rating_wsh || 0) - Number(a.rating_wsh || 0),
    distance: (a, b) => (a.distance_wsh ?? Number.POSITIVE_INFINITY) - (b.distance_wsh ?? Number.POSITIVE_INFINITY),
    orders: (a, b) => Number(b.order_count_wsh || 0) - Number(a.order_count_wsh || 0),
  }
  return [...filtered.value].sort(sorters[sort.value] || sorters.rating)
})

const pageCount = computed(() => Math.max(1, Math.ceil(visible.value.length / pageSize)))
const safePage = computed(() => Math.min(Math.max(1, page.value), pageCount.value))
const pagedMerchants = computed(() => {
  const start = (safePage.value - 1) * pageSize
  return visible.value.slice(start, start + pageSize)
})

watch([keyword, sort, openOnly, nearby], () => {
  page.value = 1
})

watch(pageCount, (count) => {
  if (page.value > count) page.value = count
})

onMounted(loadMerchants)

async function loadMerchants() {
  const version = ++listRequestVersion
  loading.value = true
  locating.value = false
  errorMsg.value = ''
  try {
    const response = await getMerchants()
    if (version !== listRequestVersion) return
    if (response.code !== 200) {
      throw new Error(response.message || response.msg || '门店加载失败')
    }
    merchants.value = Array.isArray(response.data) ? response.data : []
    nearby.value = false
  } catch (error) {
    if (version !== listRequestVersion) return
    errorMsg.value = error?.response?.data?.message || error?.message || '门店服务暂时无法连接'
  } finally {
    if (version === listRequestVersion) loading.value = false
  }
}

async function loadNearby() {
  const version = ++listRequestVersion
  loading.value = true
  locating.value = true
  errorMsg.value = ''
  try {
    const location = await getCurrentAddress()
    const response = await getNearbyMerchants({
      lat: location.latitude_wsh,
      lng: location.longitude_wsh,
      radius: radius.value || undefined,
    })
    if (version !== listRequestVersion) return
    if (response.code !== 200) {
      throw new Error(response.message || response.msg || '附近门店加载失败')
    }
    merchants.value = Array.isArray(response.data) ? response.data : []
    nearby.value = true
  } catch (error) {
    if (version !== listRequestVersion) return
    errorMsg.value = error?.message || '定位失败，无法搜索附近商家'
  } finally {
    if (version === listRequestVersion) {
      loading.value = false
      locating.value = false
    }
  }
}

function reload() {
  if (nearby.value) loadNearby()
  else loadMerchants()
}

function nearbySearch() {
  if (loading.value || locating.value) return
  if (nearby.value) loadMerchants()
  else loadNearby()
}

function resetFilter() {
  keyword.value = ''
  openOnly.value = false
  page.value = 1
}

async function openRegister() {
  const allowed = await ensureProfileRequirement(PROFILE_ACTIONS.APPLY_MERCHANT, {
    authStore,
    appStore,
    router,
  })
  if (!allowed) return
  editingMerchantId.value = null
  resetMerchantForm()
  showMerchantForm.value = true
}

async function openMyMerchant() {
  if (openingMyMerchant.value) return
  openingMyMerchant.value = true
  try {
    const response = await getMyMerchant()
    if (response.code === 200 && response.data?.id_wsh) {
      router.push(`/merchants/${response.data.id_wsh}`)
      return
    }
    appStore.addToast(response.message || '您还没有注册商家', 'info')
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '商家信息查询失败', 'error')
  } finally {
    openingMyMerchant.value = false
  }
}

function viewMerchant(id) {
  if (id == null) return
  router.push(`/merchants/${id}`)
}

function resetMerchantForm() {
  Object.assign(merchantForm, {
    name_wsh: '',
    description_wsh: '',
    phone_wsh: '',
    address_wsh: '',
    latitude_wsh: null,
    longitude_wsh: null,
    qualification_image_wsh: '',
    business_license_wsh: '',
  })
}

function closeMerchantForm() {
  if (submitting.value) return
  showMerchantForm.value = false
}

async function uploadMerchantQualification(event) {
  const file = event.target.files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    appStore.addToast('请选择图片文件', 'warning')
    event.target.value = ''
    return
  }
  qualificationUploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    const response = await uploadFileToDirectory('qualifications/merchants', formData)
    if (response.code !== 200 || !response.data?.url_wsh) {
      throw new Error(response.message || '资质上传失败')
    }
    merchantForm.qualification_image_wsh = response.data.url_wsh
    merchantForm.business_license_wsh = response.data.url_wsh
    appStore.addToast('资质上传成功', 'success')
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '资质上传失败', 'error')
  } finally {
    qualificationUploading.value = false
    event.target.value = ''
  }
}

async function saveMerchant() {
  if (submitting.value || qualificationUploading.value) return
  if (!editingMerchantId.value) {
    const allowed = await ensureProfileRequirement(PROFILE_ACTIONS.APPLY_MERCHANT, {
      authStore,
      appStore,
      router,
    })
    if (!allowed) return
  }
  if (!merchantForm.address_wsh || merchantForm.latitude_wsh == null || merchantForm.longitude_wsh == null) {
    appStore.addToast('请选择商家地址', 'warning')
    return
  }

  submitting.value = true
  try {
    const payload = { ...merchantForm }
    const response = editingMerchantId.value
      ? await updateMerchant(editingMerchantId.value, payload)
      : await createMerchant(payload)
    if (response.code !== 200) {
      throw new Error(response.message || response.msg || '商家信息保存失败')
    }
    appStore.addToast(editingMerchantId.value ? '商家信息已更新' : '商家注册已提交', 'success')
    showMerchantForm.value = false
    await loadMerchants()
  } catch (error) {
    appStore.addToast(error?.response?.data?.message || error?.message || '商家信息保存失败', 'error')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.merchants-page {
  padding: var(--space-4) 0 var(--space-12);
}

.merchants-stats {
  margin-bottom: var(--space-6);
}

.filter-group {
  flex: 1 1 520px;
}

.search-field {
  min-width: 220px;
  flex: 1 1 260px;
  max-width: 380px;
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.btn.is-selected {
  color: var(--ref-on-brand);
  background: var(--ref-brand);
  border-color: var(--ref-brand);
}

.merchant-actions {
  justify-content: flex-end;
}

.radius-field {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.radius-field input {
  width: 96px;
  min-height: var(--control-height-sm);
  padding: 4px var(--space-2);
  font-size: var(--text-xs);
}

.section-heading {
  margin-bottom: var(--space-4);
}

.section-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 700;
}

.section-heading p {
  margin-top: var(--space-1);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.merchant-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-4);
}

.merchant-card {
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  box-shadow: none;
  transition: border-color var(--transition-fast);
}

.merchant-card:hover,
.merchant-card:focus-visible {
  border-color: color-mix(in srgb, var(--ref-brand) 45%, var(--ref-line));
}

.merchant-media {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  background: var(--ref-sand);
}

.merchant-media :deep(.media-image),
.merchant-media :deep(.media-placeholder) {
  width: 100%;
  height: 100%;
}

.merchant-media :deep(.media-image) {
  object-fit: cover;
}

.store-badge {
  position: absolute;
  top: var(--space-3);
  left: var(--space-3);
}

.merchant-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  padding: var(--space-4);
}

.merchant-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
}

.merchant-title-row h3 {
  min-width: 0;
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-weight: 700;
  line-height: var(--leading-tight);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.merchant-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2) var(--space-3);
  margin-top: var(--space-3);
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.rating {
  color: var(--ref-ink-soft);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.rating span {
  color: var(--ref-brand);
}

.merchant-address {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.merchant-description {
  display: -webkit-box;
  margin-top: var(--space-3);
  overflow: hidden;
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  line-height: var(--leading-relaxed);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.qualification-tags {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-3);
}

.merchant-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  margin-top: auto;
  padding-top: var(--space-4);
  color: var(--ref-brand-deep);
  font-size: var(--text-xs);
  font-weight: 600;
}

.merchant-form {
  display: grid;
  gap: var(--space-4);
}

.form-field {
  display: grid;
  gap: var(--space-2);
  color: var(--ref-ink-soft);
  font-size: var(--text-xs);
  font-weight: 600;
}

.upload-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
}

.field-hint {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 400;
}

@media (max-width: 900px) {
  .merchant-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .merchant-grid {
    grid-template-columns: 1fr;
  }

  .merchant-actions {
    justify-content: flex-start;
  }
}
</style>
