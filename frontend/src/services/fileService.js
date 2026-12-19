import * as api from '@/api/file'
import { unwrapResult } from '@/utils/result'

export async function uploadToDirectory(directory, file) {
  const formData = new FormData()
  formData.append('file', file)
  return unwrapResult(await api.uploadFileToDirectory(directory, formData))
}
