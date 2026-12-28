<template>
  <div class="page-shell">
    <PageHeader title="轮播广告" description="管理首页轮播广告的展示内容、排序与上下架。">
      <button class="btn btn-primary" type="button" :disabled="uploading" @click="addBanner()">+ 投放广告</button>
    </PageHeader>
    <DataTable :columns="[{label:'ID',key:'id_wsh'},{label:'标题',key:'title_wsh'},{label:'图片',key:'image_url_wsh'},{label:'链接',key:'link_url_wsh'},{label:'排序',key:'sort_order_wsh'},{label:'状态',key:'status_label_wsh'},]" :data="banners">
      <template #default="{ row }">
        <button class="btn btn-sm btn-success" @click="toggleBanner(row)" v-if="row.status_wsh === 0">上架</button>
        <button class="btn btn-sm btn-warning" @click="toggleBanner(row)" v-if="row.status_wsh === 1">下架</button>
        <button class="btn btn-sm btn-secondary" @click="editBanner(row)">编辑</button>
        <button class="btn btn-sm btn-danger" @click="deleteBanner(row.id_wsh)">删除</button>
      </template>
    </DataTable>

    <AppDialog :visible="showForm" :title="editingBanner ? '编辑广告' : '投放广告'" @close="showForm = false">
      <form id="bannerForm" @submit.prevent="saveBanner">
        <div class="form-group"><label>标题</label><input v-model="form.title_wsh" required></div>
        <div class="form-group">
          <label>图片</label>
          <input type="file" ref="fileInput" accept="image/*" @change="onImageSelect" style="display:none">
          <button type="button" class="btn btn-outline btn-sm" @click="fileInput?.click()" :disabled="uploading">{{ uploading ? '上传中...' : '选择图片' }}</button>
          <img v-if="imagePreview" :src="imagePreview" style="max-height:100px;margin-top:8px;display:block">
        </div>
        <div class="form-group"><label>链接URL</label><input v-model="form.link_url_wsh" placeholder="请输入链接地址"></div>
        <div class="form-group"><label>排序</label><input v-model.number="form.sort_order_wsh" type="number" min="0"></div>
      </form>
      <template #footer>
        <button type="button" class="btn btn-secondary btn-sm" @click="showForm = false">取消</button>
        <button type="submit" form="bannerForm" class="btn btn-primary btn-sm" :disabled="uploading">{{ editingBanner ? '保存' : '投放' }}</button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useAppStore } from '@/stores/app'
import { getNotices, createNotice, updateNotice, deleteNotice } from '@/api/notice'
import { uploadFileToDirectory } from '@/api/file'
import { BannerStatus, enrichWithStatus } from '@/constants/statusMaps'
import DataTable from '@/components/common/DataTable.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import PageHeader from '@/components/common/PageHeader.vue'
const appStore = useAppStore()
const banners = ref([])

function enrichBanner(b) {
  return enrichWithStatus(b, 'status_wsh', BannerStatus)
}
const showForm = ref(false)
const editingBanner = ref(null)
const fileInput = ref(null)
const uploading = ref(false)
const imagePreview = ref('')
const form = reactive({ title_wsh: '', image_url_wsh: '', link_url_wsh: '', sort_order_wsh: 0 })

onMounted(loadBanners)

// 列表只留 type_wsh 是 banner 的记录，同一张表里还躺着普通公告
async function loadBanners() {
  try {
    const r = await getNotices({ type: 'banner', _t: Date.now() })
    if (r.code === 200) banners.value = r.data.filter(n => n.type_wsh === 'banner').map(enrichBanner)
  } catch (e) {}
}

function addBanner() {
  editingBanner.value = null
  Object.assign(form, { title_wsh: '', image_url_wsh: '', link_url_wsh: '', sort_order_wsh: 0 })
  imagePreview.value = ''
  showForm.value = true
}

// 选完图先拿本地文件做预览，同时传上去；传成功了才把地址写进表单
async function onImageSelect(e) {
  const file = e.target.files[0]
  if (!file) return
  imagePreview.value = URL.createObjectURL(file)
  uploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    const r = await uploadFileToDirectory('banners', formData)
    if (r.code === 200 && r.data.url_wsh) {
      // 表单里存的是后端返回的地址，不是本地那个临时预览链接
      form.image_url_wsh = r.data.url_wsh
    } else {
      appStore.addToast('上传失败', 'error')
    }
  } catch (err) {
    appStore.addToast('上传失败: ' + (err.message || '未知错误'), 'error')
  } finally {
    uploading.value = false
    e.target.value = ''
  }
}

// 编辑时预览直接用它自己存着的地址，不用再上传一遍
function editBanner(banner) {
  editingBanner.value = banner
  Object.assign(form, { title_wsh: banner.title_wsh, image_url_wsh: banner.image_url_wsh || '', link_url_wsh: banner.link_url_wsh || '', sort_order_wsh: banner.sort_order_wsh || 0 })
  imagePreview.value = banner.image_url_wsh || ''
  showForm.value = true
}

// 广告没单独建表，借公告表存，靠 type_wsh 区分开
async function saveBanner() {
  try {
    const payload = { title_wsh: form.title_wsh, content_wsh: '', type_wsh: 'banner', image_url_wsh: form.image_url_wsh, link_url_wsh: form.link_url_wsh, sort_order_wsh: form.sort_order_wsh }
    if (editingBanner.value) {
      await updateNotice(editingBanner.value.id_wsh, payload)
      appStore.addToast('更新成功', 'success')
    } else {
      await createNotice(payload)
      appStore.addToast('投放成功', 'success')
    }
    showForm.value = false; editingBanner.value = null; loadBanners()
  } catch (e) { appStore.addToast('操作失败', 'error') }
}

// 上下架就是改状态位，1 在架 0 下架，切完重新拉列表
async function toggleBanner(banner) {
  try {
    await updateNotice(banner.id_wsh, { status_wsh: banner.status_wsh === 1 ? 0 : 1 })
    appStore.addToast(banner.status_wsh === 1 ? '已下架' : '已上架', 'success')
    loadBanners()
  } catch (e) { appStore.addToast('操作失败', 'error') }
}

async function deleteBanner(id) {
  if (!confirm('确定删除？')) return
  try { await deleteNotice(id); appStore.addToast('删除成功', 'success'); loadBanners() }
  catch (e) { appStore.addToast('删除失败', 'error') }
}
</script>
