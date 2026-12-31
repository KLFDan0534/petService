import * as api from '@/api/pet'
import { unwrapResult } from '@/utils/result'

export async function getById(id) {
  return unwrapResult(await api.getPet(id))
}

export async function update(id, data) {
  return unwrapResult(await api.updatePet(id, data))
}

export async function updateAvatar(id, avatarUrl) {
  return update(id, { avatar_wsh: avatarUrl })
}
