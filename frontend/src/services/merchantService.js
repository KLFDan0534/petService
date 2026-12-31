import * as api from '@/api/merchant'
import { getBusinessHours as fetchHours } from '@/api/businessHours'
import { upsertBusinessHours as saveHours, deleteBusinessHour as removeHour } from '@/api/businessHours'
import { getServicesByMerchant as fetchServices } from '@/api/service'
import { unwrapResult } from '@/utils/result'

export async function getById(id) {
  return unwrapResult(await api.getMerchant(id))
}

export async function getMy() {
  return unwrapResult(await api.getMyMerchant())
}

export async function update(id, data) {
  return unwrapResult(await api.updateMerchant(id, data))
}

export async function updateStoreMode(id, storeMode) {
  return unwrapResult(await api.updateMerchantStoreMode(id, storeMode))
}

// 营业时间不在商家接口里，走的是单独的营业时间模块，这里只做转发
export async function getBusinessHours(id) {
  return unwrapResult(await fetchHours(id))
}

export async function upsertBusinessHours(id, data) {
  return unwrapResult(await saveHours(id, data))
}

export async function deleteBusinessHour(id, hourId) {
  return unwrapResult(await removeHour(id, hourId))
}

// 商家挂的服务项目同样来自服务模块，按商家 id 查
export async function getServices(id) {
  return unwrapResult(await fetchServices(id))
}
