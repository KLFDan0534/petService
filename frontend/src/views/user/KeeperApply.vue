<template>
  <div class="keeper-apply-page page-shell section-stack">
    <PageHeader
      title="申请成为照护师"
      description="照护师需加入一家已认证门店，并通过资质核验后才能接单。"
    >
      <router-link to="/profile" class="btn btn-secondary">返回个人中心</router-link>
    </PageHeader>

    <LoadingSpinner v-if="loading" text="正在加载照护师申请信息…" />

    <EmptyState
      v-else-if="loadFailed"
      icon="!"
      title="申请资料加载失败"
      description="未能读取当前申请或可加入的门店，请稍后重试。"
    >
      <button type="button" class="btn btn-primary" @click="loadApplication">重新加载</button>
    </EmptyState>

    <template v-else-if="existing">
      <section class="section-block" aria-label="申请进度">
        <header class="section-heading">
          <div>
            <h2>申请进度</h2>
            <p>申请状态由门店或平台审核后更新。</p>
          </div>
        </header>

        <div class="card progress-card">
          <div class="progress-head">
            <div class="progress-copy">
              <h3>{{ existing.name_wsh || '照护师申请' }}</h3>
              <p>
                申请加入 {{ existing.merchant_name_wsh || `门店 #${existing.merchant_id_wsh}` }}
                <template v-if="existing.created_at_wsh"> · {{ formatDate(existing.created_at_wsh) }}</template>
              </p>
            </div>
            <span :class="['badge', review.badge]">{{ review.label }}</span>
          </div>

          <dl class="progress-facts">
            <div>
              <dt>从业年限</dt>
              <dd>{{ existing.experience_years_wsh ?? 0 }} 年</dd>
            </div>
            <div>
              <dt>可同时照护</dt>
              <dd>{{ existing.max_pets_wsh ?? 0 }} 只</dd>
            </div>
          </dl>

          <p v-if="existing.bio_wsh" class="progress-bio">{{ existing.bio_wsh }}</p>

          <div class="progress-actions">
            <router-link v-if="isApproved" to="/keeper-workflow" class="btn btn-primary">
              进入照护师工作台
            </router-link>
            <router-link v-else-if="isPending" to="/profile" class="btn btn-outline">
              返回个人中心
            </router-link>
            <button v-else type="button" class="btn btn-primary" @click="resetAndShowForm">
              重新提交申请
            </button>
          </div>
        </div>
      </section>
    </template>

    <form v-else class="application-form" @submit.prevent="submitApplication">
      <section class="section-block">
        <header class="section-heading">
          <div>
            <h2>基本资料</h2>
            <p>姓名将显示在照护师主页，手机号使用账号绑定的号码。</p>
          </div>
        </header>

        <div class="card form-card">
          <div class="form-grid">
            <div class="form-group">
              <label for="ka-merchant">加入门店 <span class="required-mark">*</span></label>
              <select id="ka-merchant" v-model="form.merchant_id_wsh" required>
                <option value="" disabled>{{ merchants.length ? '请选择门店' : '暂无可加入的门店' }}</option>
                <option v-for="merchant in merchants" :key="merchant.id_wsh" :value="merchant.id_wsh">
                  {{ merchant.name_wsh }}
                </option>
              </select>
              <p class="field-hint">提交后由门店或平台审核</p>
            </div>

            <div class="form-group">
              <label for="ka-name">照护师姓名 <span class="required-mark">*</span></label>
              <input
                id="ka-name"
                v-model="form.name_wsh"
                placeholder="自动读取账号姓名"
                disabled
              >
            </div>

            <div class="form-group">
              <label for="ka-phone">手机号 <span class="required-mark">*</span></label>
              <input
                id="ka-phone"
                v-model="form.phone_wsh"
                placeholder="自动读取绑定手机"
                disabled
              >
            </div>

            <div class="form-group">
              <label for="ka-years">从业年限</label>
              <input
                id="ka-years"
                v-model.number="form.experience_years_wsh"
                type="number"
                min="0"
                placeholder="如：3"
              >
            </div>

            <div class="form-group">
              <label for="ka-maxpets">最大接待宠物数</label>
              <input
                id="ka-maxpets"
                v-model.number="form.max_pets_wsh"
                type="number"
                min="1"
                placeholder="如：5"
              >
              <p class="field-hint">满位后系统不会再派新单给你</p>
            </div>

            <div class="form-group form-group--wide">
              <label for="ka-bio">个人简介</label>
              <textarea
                id="ka-bio"
                v-model="form.bio_wsh"
                rows="4"
                placeholder="介绍一下您的经验和优势，擅长的品种与性格类型、照护习惯等..."
              />
            </div>
          </div>
        </div>
      </section>

      <section class="section-block">
        <header class="section-heading">
          <div>
            <h2>资质证明</h2>
            <p>
              请上传资格证正面和反面，至少 2 张。审核通过后将公开展示原件，请先遮挡与资质无关的隐私信息。
            </p>
          </div>
        </header>

        <div class="card form-card">
          <div class="qualification-grid">
            <div v-for="(image, index) in qualImages" :key="index" class="qualification-item">
              <p class="qualification-label">{{ index === 0 ? '正面' : '反面' }}</p>
              <div class="qualification-body">
                <div v-if="image" class="qualification-preview">
                  <img :src="normalizeMediaUrl(image)" :alt="`资质${index === 0 ? '正面' : '反面'}`">
                  <button
                    type="button"
                    class="btn btn-danger btn-sm qualification-remove"
                    :aria-label="`删除资质${index === 0 ? '正面' : '反面'}`"
                    @click="qualImages[index] = ''"
                  >
                    ✕
                  </button>
                </div>
                <label
                  class="btn btn-outline qualification-upload"
                  :class="{ 'is-disabled': uploadingIdx === index }"
                  :aria-disabled="uploadingIdx === index"
                >
                  <input
                    type="file"
                    accept="image/jpeg,image/png,image/gif,image/bmp"
                    class="file-input"
                    :disabled="uploadingIdx === index"
                    @change="uploadQualImage(index, $event)"
                  >
                  <span class="upload-plus" aria-hidden="true">+</span>
                  <span>{{ uploadingIdx === index ? '上传中…' : (image ? '重选图片' : '选择图片') }}</span>
                </label>
              </div>
            </div>
          </div>

          <p class="qualification-note">
            已上传 <strong>{{ qualImages.filter(Boolean).length }}</strong> / 至少 2 张
          </p>

          <p v-if="error" class="inline-alert" role="alert">{{ error }}</p>

          <div class="form-actions">
            <button
              type="button"
              class="btn btn-secondary"
              :disabled="submitting"
              @click="$router.push('/profile')"
            >
              返回个人中心
            </button>
            <button type="submit" class="btn btn-primary" :disabled="submitting">
              {{ submitting ? '提交中…' : '提交申请' }}
            </button>
          </div>
        </div>
      </section>
    </form>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import PageHeader from '@/components/common/PageHeader.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import { normalizeMediaUrl } from '@/utils/media'
import { useAppStore } from '@/stores/app'
import { getMyKeeperApplication, createKeeper } from '@/api/keeper'
import { getMerchants } from '@/api/merchant'
import { getCurrentUser } from '@/api/auth'
import { uploadFileToDirectory } from '@/api/file'
import { formatDate as utilFormatDate } from '@/utils/format'
import { KeeperReviewStatus, makeStatusBadge } from '@/constants/statusMaps'

const router = useRouter()
const appStore = useAppStore()

const loading = ref(true)
const loadFailed = ref(false)
const submitting = ref(false)
const error = ref('')
const merchants = ref([])
const qualImages = ref(['', ''])
const uploadingIdx = ref(-1)
const existing = ref(null)

const form = reactive({
  merchant_id_wsh: '',
  name_wsh: '',
  phone_wsh: '',
  experience_years_wsh: null,
  max_pets_wsh: null,
  bio_wsh: '',
})

const status = computed(() => Number(existing.value?.status_wsh))
const isPending = computed(() => status.value === 0)
const isApproved = computed(() => [1, 3, 4].includes(status.value))
const review = computed(() => makeStatusBadge(
  KeeperReviewStatus,
  isApproved.value ? 1 : status.value,
))

function formatDate(value) {
  return utilFormatDate(value, '')
}

function resetAndShowForm() {
  existing.value = null
  loadForm()
}

async function loadApplication() {
  loading.value = true
  loadFailed.value = false
  try {
    const response = await getMyKeeperApplication()
    if (response.code !== 200) throw new Error(response.message)
    existing.value = response.data
    if (!existing.value) await loadForm()
  } catch {
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}

async function loadForm() {
  loading.value = true
  try {
    const [stores, user] = await Promise.all([getMerchants(), getCurrentUser()])
    if (stores.code !== 200 || user.code !== 200 || !user.data) throw new Error()
    merchants.value = stores.data || []
    const currentUser = user.data
    form.name_wsh = currentUser.real_name_wsh
      || currentUser.nickname_wsh
      || currentUser.username_wsh
      || ''
    form.phone_wsh = currentUser.phone_wsh || ''
  } catch {
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(loadApplication)

async function uploadQualImage(index, event) {
  const file = event.target?.files?.[0]
  if (!file) return
  uploadingIdx.value = index
  try {
    const formData = new FormData()
    formData.append('file', file)
    const response = await uploadFileToDirectory('qualifications', formData)
    if (response.code === 200 && response.data?.url_wsh) {
      qualImages.value[index] = response.data.url_wsh
    } else {
      appStore.addToast('图片上传失败', 'error')
    }
  } catch {
    appStore.addToast('图片上传失败', 'error')
  } finally {
    uploadingIdx.value = -1
  }
}

async function submitApplication() {
  if (submitting.value) return
  error.value = ''
  const validImages = qualImages.value.filter(Boolean)
  if (validImages.length < 2) {
    error.value = '请上传资格证正面和反面，至少 2 张图片'
    return
  }
  submitting.value = true
  try {
    const payload = {
      merchant_id_wsh: Number(form.merchant_id_wsh),
      name_wsh: form.name_wsh,
      experience_years_wsh: form.experience_years_wsh || 0,
      max_pets_wsh: form.max_pets_wsh || 1,
      bio_wsh: form.bio_wsh || '',
      qualification_image_wsh: validImages.join(','),
    }
    const response = await createKeeper(payload)
    if (response.code === 200) {
      appStore.addToast('申请提交成功，请等待商户审核', 'success')
      router.push('/profile')
    } else {
      error.value = response.message || '提交失败'
    }
  } catch (caught) {
    error.value = caught.response?.data?.message || '提交失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.keeper-apply-page {
  width: 100%;
}

.application-form {
  display: grid;
  gap: var(--space-8);
}

.section-block {
  display: grid;
  gap: var(--space-4);
}

.section-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  line-height: var(--leading-tight);
}

.section-heading p {
  margin-top: var(--space-2);
  max-width: 68ch;
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.form-card {
  display: grid;
  gap: var(--space-5);
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-5);
}

.form-grid .form-group {
  margin-bottom: 0;
}

.form-group--wide {
  grid-column: 1 / -1;
}

.required-mark {
  color: var(--ref-danger);
}

.field-hint {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-xs);
  line-height: var(--leading-normal);
}

.qualification-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}

.qualification-item {
  display: grid;
  gap: var(--space-2);
  min-width: 0;
}

.qualification-label {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  font-weight: 600;
}

.qualification-body {
  display: grid;
  gap: var(--space-3);
}

.qualification-preview {
  position: relative;
  overflow: hidden;
  aspect-ratio: 16 / 11;
  background: var(--ref-sand);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-card);
}

.qualification-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.qualification-remove {
  position: absolute;
  top: var(--space-2);
  right: var(--space-2);
}

.qualification-upload {
  min-height: var(--space-12);
  height: auto;
  flex-direction: column;
  border-style: dashed;
}

.file-input {
  display: none;
}

.upload-plus {
  font-size: var(--text-lg);
  line-height: var(--leading-tight);
}

.qualification-note {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.qualification-note strong {
  color: var(--ref-ink-soft);
  font-variant-numeric: tabular-nums;
}

.inline-alert {
  padding: var(--space-3) var(--space-4);
  color: var(--ref-danger);
  background: color-mix(in srgb, var(--ref-danger) 8%, var(--ref-surface));
  border: 1px solid color-mix(in srgb, var(--ref-danger) 28%, var(--ref-line));
  border-radius: var(--radius-control);
  line-height: var(--leading-relaxed);
}

.form-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: var(--space-3);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.progress-card {
  display: grid;
  gap: var(--space-5);
}

.progress-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.progress-copy {
  min-width: 0;
}

.progress-copy h3 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  line-height: var(--leading-tight);
}

.progress-copy p {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  line-height: var(--leading-relaxed);
}

.progress-facts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

.progress-facts dt {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.progress-facts dd {
  margin-top: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-base);
  font-variant-numeric: tabular-nums;
}

.progress-bio {
  padding-top: var(--space-4);
  color: var(--ref-ink-soft);
  border-top: 1px solid var(--ref-line);
  line-height: var(--leading-relaxed);
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.progress-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

@media (max-width: 720px) {
  .form-grid,
  .qualification-grid {
    grid-template-columns: 1fr;
  }

  .form-group--wide {
    grid-column: auto;
  }

  .form-actions {
    flex-direction: column-reverse;
  }

  .form-actions .btn {
    width: 100%;
  }
}

@media (max-width: 520px) {
  .progress-head {
    flex-direction: column;
  }

  .progress-facts {
    grid-template-columns: 1fr;
  }
}
</style>
