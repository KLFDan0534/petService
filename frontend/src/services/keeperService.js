import * as api from '@/api/keeper'
import { unwrapResult } from '@/utils/result'

export async function getById(id) {
  return unwrapResult(await api.getKeeper(id))
}

export async function getMy() {
  return unwrapResult(await api.getMyKeeperInfo())
}
