import { onBeforeUnmount, ref } from 'vue'

export function useDraftPhotos() {
  const fileInput = ref(null)
  const photos = ref([])

  function addPhotos(event) {
    for (const file of event.target.files) photos.value.push({ file, url: URL.createObjectURL(file) })
    event.target.value = ''
  }

  function removePhoto(index) {
    URL.revokeObjectURL(photos.value[index].url)
    photos.value.splice(index, 1)
  }

  function clearPhotos() {
    for (const photo of photos.value) URL.revokeObjectURL(photo.url)
    photos.value = []
  }

  onBeforeUnmount(clearPhotos)
  return { fileInput, photos, addPhotos, removePhoto, clearPhotos }
}
