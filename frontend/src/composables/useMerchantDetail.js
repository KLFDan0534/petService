import { ref, computed, toValue } from 'vue'
import * as MerchantDomain from '@/domain/MerchantDomain'
import { MerchantStatus, getStatusLabel, getStatusBadge } from '@/constants/statusMaps'

function isMerchantNotFound(error) {
  const response = error?.response
  const code = response?.data?.code ?? response?.data?.errorCode ?? error?.code ?? error?.errorCode
  if (response?.status === 404 || Number(code) === 404 || code === 'MERCHANT_NOT_FOUND') return true
  const message = response?.data?.message || error?.message || ''
  return message.includes('商家不存在') || message.includes('门店不存在')
}

export function useMerchantDetail(id) {
  const loading = ref(false)
  const error = ref(null)
  const notFound = ref(false)
  const data = ref(null)
  let requestVersion = 0

  // 详情接口一次返回很多块，这里拆开给页面各处用
  const merchant = computed(() => data.value?.merchant ?? null)
  const services = computed(() => data.value?.services ?? [])
  const hours = computed(() => data.value?.hours ?? [])
  const ratings = computed(() => data.value?.ratings ?? [])
  const qualifications = computed(() => data.value?.qualifications ?? [])
  const stats = computed(() => data.value?.stats ?? {})
  const dayLabels = computed(() => data.value?.dayLabels ?? {})
  const avgScore = computed(() => stats.value.avgScore ?? '-')

  // 商家还没加载出来时先给个默认值，免得页面渲染时取到 undefined
  const statusLabel = computed(() => {
    const m = merchant.value
    return m ? getStatusLabel(MerchantStatus, m.status_wsh) : '-'
  })

  const statusBadge = computed(() => {
    const m = merchant.value
    return m ? getStatusBadge(MerchantStatus, m.status_wsh) : 'badge-info'
  })

  // 把商家信息和服务、营业时间、评价一起拿回来
  async function load() {
    const merchantId = toValue(id)
    const request = ++requestVersion
    if (!merchantId) {
      error.value = '缺少商家ID'
      notFound.value = false
      data.value = null
      loading.value = false
      return
    }
    loading.value = true
    error.value = null
    notFound.value = false
    data.value = null
    try {
      const result = await MerchantDomain.getFullProfile(merchantId)
      if (request !== requestVersion) return
      if (!result?.merchant) {
        notFound.value = true
        return
      }
      data.value = result
    } catch (e) {
      if (request !== requestVersion) return
      if (isMerchantNotFound(e)) notFound.value = true
      else error.value = e.message || '加载商家信息失败'
      data.value = null
    } finally {
      if (request === requestVersion) loading.value = false
    }
  }

  async function retry() {
    await load()
  }

  return {
    loading, error, notFound, data,
    merchant, services, hours, ratings, qualifications,
    stats, dayLabels, avgScore,
    statusLabel, statusBadge,
    load, retry,
  }
}
