<template>
  <div class="merchant-profile-page">
    <PageHeader
      :title="merchant ? '门店资料' : '申请开店'"
      :description="merchant ? '主人在找门店和下单时会看到这些。' : '填好交给平台审核，通过后主人才能搜到你的店。'"
    />

    <LoadingSpinner v-if="loading" text="正在取数据..." />

    <EmptyState
      v-else-if="loadError"
      tone="error"
      icon="!"
      title="门店资料没有加载出来"
      :description="loadError"
    >
      <button class="btn btn-primary" type="button" @click="loadProfile">重新加载</button>
    </EmptyState>

    <EmptyState
      v-else-if="applied"
      icon="店"
      title="申请交上去了"
      description="平台审核通过后，这里会变成你的门店资料。"
    />

    <div v-else class="profile-grid">
      <form class="profile-form" @submit.prevent="submit">
        <div class="form-group">
          <label for="merchant-name">店名</label>
          <input
            id="merchant-name"
            v-model.trim="form.name_wsh"
            required
            maxlength="60"
            placeholder="例如：栖屿宠养小院"
          >
        </div>
        <div class="form-group">
          <label for="merchant-phone">联系电话</label>
          <input
            id="merchant-phone"
            v-model.trim="form.phone_wsh"
            type="tel"
            required
            maxlength="20"
            placeholder="门店对外联系电话"
          >
        </div>
        <div class="form-group">
          <label for="merchant-address">门店地址</label>
          <AmapAddressPicker
            input-id="merchant-address"
            v-model="form.address_wsh"
            v-model:latitude="form.latitude_wsh"
            v-model:longitude="form.longitude_wsh"
            placeholder="搜索门店或在地图上选址"
          />
          <p class="location-help">主人在这里送宠和接回。选址会自动填入坐标，也可手动填写。</p>
          <div class="coordinates">
            <div>
              <label for="merchant-longitude">经度</label>
              <input id="merchant-longitude" v-model.number="form.longitude_wsh" type="number" min="-180" max="180" step="any">
            </div>
            <div>
              <label for="merchant-latitude">纬度</label>
              <input id="merchant-latitude" v-model.number="form.latitude_wsh" type="number" min="-90" max="90" step="any">
            </div>
          </div>
        </div>
        <div class="form-group">
          <label for="merchant-description">门店介绍<span class="optional">选填</span></label>
          <textarea
            id="merchant-description"
            v-model.trim="form.description_wsh"
            rows="3"
            placeholder="介绍门店环境、照护特色"
          />
        </div>

        <p v-if="formError" class="form-error" role="alert">{{ formError }}</p>

        <div class="form-actions">
          <button class="btn btn-primary" type="submit" :disabled="saving">
            {{ saving ? '保存中...' : (merchant ? '保存资料' : '提交申请') }}
          </button>
          <button v-if="merchant" class="btn btn-outline" type="button" @click="goBusinessHours">
            管理营业时间
          </button>
        </div>
      </form>

      <dl v-if="merchant" class="info-list">
        <div class="info-row">
          <dt>入驻审核</dt>
          <dd><span :class="['badge', statusBadge]">{{ statusLabel }}</span></dd>
        </div>
        <div class="info-row">
          <dt>营业方式</dt>
          <dd><span :class="['badge', modeBadge]">{{ modeLabel }}</span></dd>
        </div>
        <div class="info-row">
          <dt>营业状态</dt>
          <dd><span :class="['badge', storeStatusBadge]">{{ storeStatusLabel }}</span></dd>
        </div>
        <div class="info-row">
          <dt>门店编号</dt>
          <dd>{{ merchant.id_wsh }}</dd>
        </div>
        <div v-if="merchant.created_at_wsh" class="info-row">
          <dt>入驻时间</dt>
          <dd>{{ formatDate(merchant.created_at_wsh) }}</dd>
        </div>
      </dl>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import AmapAddressPicker from '@/components/common/AmapAddressPicker.vue'
import { isValidCoordinate } from '@/utils/geo'
import { getMy, update as updateMerchant } from '@/services/merchantService'
import { createMerchant } from '@/api/merchant'
import { MerchantStatus, MerchantStoreMode, MerchantStoreStatus, getStatusLabel, getStatusBadge } from '@/constants/statusMaps'
import { formatDate } from '@/utils/format'
import { useAppStore } from '@/stores/app'

const router = useRouter()
const appStore = useAppStore()

const loading = ref(true)
const loadError = ref('')
const saving = ref(false)
const formError = ref('')
const merchant = ref(null)
const applied = ref(false)

const form = reactive({
  name_wsh: '',
  phone_wsh: '',
  address_wsh: '',
  latitude_wsh: null,
  longitude_wsh: null,
  description_wsh: '',
})

const statusLabel = computed(() => getStatusLabel(MerchantStatus, merchant.value?.status_wsh))
const statusBadge = computed(() => getStatusBadge(MerchantStatus, merchant.value?.status_wsh))
const modeLabel = computed(() => getStatusLabel(MerchantStoreMode, merchant.value?.store_mode_wsh))
const modeBadge = computed(() => getStatusBadge(MerchantStoreMode, merchant.value?.store_mode_wsh))
const storeStatusLabel = computed(() => getStatusLabel(MerchantStoreStatus, merchant.value?.store_status_wsh))
const storeStatusBadge = computed(() => getStatusBadge(MerchantStoreStatus, merchant.value?.store_status_wsh))

function fillForm(source) {
  form.name_wsh = source?.name_wsh || ''
  form.phone_wsh = source?.phone_wsh || ''
  form.address_wsh = source?.address_wsh || ''
  form.latitude_wsh = source?.latitude_wsh ?? null
  form.longitude_wsh = source?.longitude_wsh ?? null
  form.description_wsh = source?.description_wsh || ''
}

async function loadProfile() {
  loading.value = true
  loadError.value = ''
  try {
    // 后端对未开店用户返回 Result.success(null)，经 unwrapResult 后拿到的是信封对象；
    // 只有真正带商家 id 的数据才算有门店资料
    const data = await getMy()
    merchant.value = data?.id_wsh ? data : null
    fillForm(merchant.value)
  } catch (error) {
    if (error?.response?.status === 404 || error?.code === 404) {
      // 没有门店资料 = 还没开店，展示申请表单
      merchant.value = null
      fillForm(null)
    } else {
      loadError.value = error?.message || '网络不可用，请稍后重试。'
    }
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (saving.value) return
  if (!form.name_wsh || !form.phone_wsh || !form.address_wsh.trim()) {
    formError.value = '店名、联系电话和地址都需要填写。'
    return
  }
  if (!isValidCoordinate(form.latitude_wsh, form.longitude_wsh)) {
    formError.value = '请重新选择门店位置，或填写有效的经纬度。'
    return
  }
  formError.value = ''
  saving.value = true
  try {
    const payload = {
      name_wsh: form.name_wsh,
      phone_wsh: form.phone_wsh,
      address_wsh: form.address_wsh.trim(),
      latitude_wsh: Number(form.latitude_wsh),
      longitude_wsh: Number(form.longitude_wsh),
      description_wsh: form.description_wsh,
    }
    if (merchant.value?.id_wsh) {
      await updateMerchant(merchant.value.id_wsh, payload)
      appStore.addToast('门店资料已保存', 'success')
      await loadProfile()
    } else {
      const res = await createMerchant(payload)
      if (res.code !== 200) throw new Error(res.message || '提交失败')
      applied.value = true
    }
  } catch (error) {
    formError.value = error?.response?.data?.message || error?.message || '保存失败，请稍后重试。'
  } finally {
    saving.value = false
  }
}

function goBusinessHours() {
  router.push('/merchant/business-hours')
}

onMounted(loadProfile)
</script>

<style scoped>
.merchant-profile-page {
  display: flex;
  flex-direction: column;
}

.profile-grid {
  display: grid;
  gap: var(--space-10);
  align-items: start;
}

@media (min-width: 960px) {
  .profile-grid {
    grid-template-columns: minmax(0, 560px) minmax(0, 280px);
  }
}

.profile-form {
  min-width: 0;
  max-width: 560px;
}

.coordinates {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}

.location-help {
  margin: var(--space-2) 0;
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
}

.form-group {
  margin-bottom: var(--space-4);
}

.form-group label {
  display: block;
  margin-bottom: var(--space-1);
  color: var(--ref-ink);
  font-size: var(--text-body);
  font-weight: 700;
}

.optional {
  margin-left: var(--space-2);
  color: var(--ref-ink-soft);
  font-size: var(--text-note);
  font-weight: 400;
}

.form-error {
  margin-bottom: var(--space-3);
  color: var(--ref-danger);
  font-size: var(--text-note);
  font-weight: 700;
}

.form-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  margin-top: var(--space-5);
}

/* 界面9 资料卡：上下 2px 墨线 + 行分隔 */
.info-list {
  border-top: 2px solid var(--ink-outline);
  border-bottom: 2px solid var(--ink-outline);
}

.info-row {
  display: flex;
  min-height: var(--control-height);
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  padding: 0 var(--space-2);
}

.info-row + .info-row {
  border-top: 2px solid var(--ref-line);
}

.info-row dt {
  color: var(--ref-ink-soft);
  font-size: var(--text-body);
}

.info-row dd {
  margin: 0;
  color: var(--ref-ink);
  font-size: var(--text-body);
  text-align: right;
}
</style>
