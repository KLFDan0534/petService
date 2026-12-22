<template>
  <div class="keeper-page">
    <div class="keeper-shell">
      <nav class="keeper-crumb" aria-label="面包屑">
        <router-link to="/dashboard">首页</router-link>
        <span aria-hidden="true">›</span>
        <router-link to="/profile">个人中心</router-link>
        <span aria-hidden="true">›</span>
        <span>申请成为照护师</span>
      </nav>

      <header class="keeper-head">
        <div class="ka-head-copy">
          <h1 class="keeper-title">申请成为照护师</h1>
          <p class="ka-sub">照护师需加入一家已认证门店，并通过资质核验后才能接单。</p>
        </div>
      </header>

      <template v-if="loading">
        <div class="ka-skeleton-stack">
          <div class="ka-skeleton" style="height: 220px"></div>
          <div class="ka-skeleton" style="height: 300px"></div>
        </div>
      </template>

      <div v-else-if="loadFailed" role="alert">申请资料加载失败。<button class="cta cta-outline" @click="loadApplication">重新加载</button></div>
      <template v-else-if="existing">
        <section class="ka-section" aria-label="申请进度">
          <header class="ka-sec-head">
            <h2 class="ka-sec-title">申请进度</h2>
          </header>

          <div class="ka-progress">
            <div class="ka-progress-head">
              <div class="ka-progress-copy">
                <h3 class="ka-progress-title">{{ existing.name_wsh || '照护师申请' }}</h3>
                <p class="ka-progress-sub">
                  申请加入 {{ existing.merchant_name_wsh || `门店 #${existing.merchant_id_wsh}` }}
                  <template v-if="existing.created_at_wsh"> · {{ formatDate(existing.created_at_wsh) }}</template>
                </p>
              </div>
              <span :class="['badge', review.badge]">{{ review.label }}</span>
            </div>

            <dl class="ka-progress-grid">
              <div>
                <dt>从业年限</dt>
                <dd class="tabular">{{ existing.experience_years_wsh ?? 0 }} 年</dd>
              </div>
              <div>
                <dt>可同时照护</dt>
                <dd class="tabular">{{ existing.max_pets_wsh ?? 0 }} 只</dd>
              </div>
            </dl>

            <p v-if="existing.bio_wsh" class="ka-progress-bio">{{ existing.bio_wsh }}</p>

            <div class="ka-progress-actions">
              <router-link v-if="isApproved" to="/keeper-workflow" class="cta cta-primary">进入照护师工作台</router-link>
              <router-link v-else-if="isPending" to="/profile" class="cta cta-outline">返回个人中心</router-link>
              <button v-else type="button" class="cta cta-primary" @click="resetAndShowForm">重新提交申请</button>
            </div>
          </div>
        </section>
      </template>

      <form v-else @submit.prevent="submitApplication" class="ka-form">
        <section class="ka-section">
          <header class="ka-sec-head">
            <h2 class="ka-sec-title">基本资料</h2>
            <p class="ka-sec-desc">姓名将显示在照护师主页，手机号使用账号绑定的号码。</p>
          </header>

          <div class="ka-card">
            <div class="ka-grid">
              <div class="ka-field">
                <label class="ka-label" for="ka-merchant">加入门店 <span class="ka-req">*</span></label>
                <select
                  id="ka-merchant"
                  v-model="form.merchant_id_wsh"
                  class="ka-input"
                  :class="{ 'is-placeholder': !form.merchant_id_wsh }"
                  required
                >
                  <option value="" disabled>{{ merchants.length ? '请选择门店' : '暂无可加入的门店' }}</option>
                  <option v-for="m in merchants" :key="m.id_wsh" :value="m.id_wsh">{{ m.name_wsh }}</option>
                </select>
                <p class="ka-hint">提交后由门店或平台审核</p>
              </div>

              <div class="ka-field ka-field--muted">
                <label class="ka-label" for="ka-name">照护师姓名 <span class="ka-req">*</span></label>
                <input id="ka-name" class="ka-input" v-model="form.name_wsh" placeholder="自动读取账号姓名" disabled>
              </div>

              <div class="ka-field ka-field--muted">
                <label class="ka-label" for="ka-phone">手机号 <span class="ka-req">*</span></label>
                <input id="ka-phone" class="ka-input" v-model="form.phone_wsh" placeholder="自动读取绑定手机" disabled>
              </div>

              <div class="ka-field">
                <label class="ka-label" for="ka-years">从业年限</label>
                <input id="ka-years" class="ka-input" type="number" min="0" v-model.number="form.experience_years_wsh" placeholder="如：3">
              </div>

              <div class="ka-field">
                <label class="ka-label" for="ka-maxpets">最大接待宠物数</label>
                <input id="ka-maxpets" class="ka-input" type="number" min="1" v-model.number="form.max_pets_wsh" placeholder="如：5">
                <p class="ka-hint">满位后系统不会再派新单给你</p>
              </div>

              <div class="ka-field ka-field--wide">
                <label class="ka-label" for="ka-bio">个人简介</label>
                <textarea id="ka-bio" class="ka-textarea" v-model="form.bio_wsh" placeholder="介绍一下您的经验和优势，擅长的品种与性格类型、照护习惯等..." rows="4"></textarea>
              </div>
            </div>
          </div>
        </section>

        <section class="ka-section">
          <header class="ka-sec-head">
            <h2 class="ka-sec-title">资质证明</h2>
            <p class="ka-sec-desc">请上传资格证正面和反面，至少 2 张。审核通过后将公开展示原件，请先遮挡与资质无关的隐私信息。</p>
          </header>

          <div class="ka-card">
            <div class="ka-qual-grid">
              <div v-for="(image, index) in qualImages" :key="index" class="ka-qual">
                <p class="ka-qual-label">{{ index === 0 ? '正面' : '反面' }}</p>
                <div class="ka-qual-body">
                  <div v-if="image" class="ka-qual-preview">
                    <img :src="normalizeMediaUrl(image)" :alt="`资质${index === 0 ? '正面' : '反面'}`">
                    <button type="button" class="ka-qual-remove" :aria-label="`删除资质${index === 0 ? '正面' : '反面'}`" @click="qualImages[index] = ''">✕</button>
                  </div>
                  <label class="ka-qual-btn" :class="{ uploading: uploadingIdx === index }">
                    <input type="file" accept="image/jpeg,image/png,image/gif,image/bmp" hidden @change="uploadQualImage(index, $event)">
                    <span class="ka-qual-plus" aria-hidden="true">+</span>
                    <span>{{ uploadingIdx === index ? '上传中...' : (image ? '重选图片' : '选择图片') }}</span>
                  </label>
                </div>
              </div>
            </div>

            <p class="ka-qual-note">
              已上传 <b class="ka-num">{{ qualImages.filter(Boolean).length }}</b> / 至少 2 张
            </p>

            <div v-if="error" class="ka-error" role="alert">{{ error }}</div>

            <div class="ka-footer">
              <button type="button" class="cta cta-outline" @click="$router.push('/profile')">返回个人中心</button>
              <button type="submit" class="cta cta-primary" :disabled="submitting">
                {{ submitting ? '提交中...' : '提交申请' }}
              </button>
            </div>
          </div>
        </section>
      </form>
    </div>
  </div>
</template>

<script setup>
import { normalizeMediaUrl } from '@/utils/media'
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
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
const submitting = ref(false)
const error = ref('')
const merchants = ref([])
const qualImages = ref(['', ''])
const uploadingIdx = ref(-1)
const existing = ref(null)

const status = computed(() => Number(existing.value?.status_wsh))
const isPending = computed(() => status.value === 0)
const isApproved = computed(() => [1, 3, 4].includes(status.value))
const review = computed(() => makeStatusBadge(KeeperReviewStatus, isApproved.value ? 1 : status.value))

function formatDate(dt) {
  return utilFormatDate(dt, '')
}

function resetAndShowForm() {
  existing.value = null
  loadForm()
}

const form = reactive({
  merchant_id_wsh: '',
  name_wsh: '',
  phone_wsh: '',
  experience_years_wsh: null,
  max_pets_wsh: null,
  bio_wsh: '',
})

const loadFailed = ref(false)

async function loadApplication() {
  loading.value = true
  loadFailed.value = false
  try {
    const r = await getMyKeeperApplication()
    if (r.code !== 200) throw new Error(r.message)
    existing.value = r.data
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
    const u = user.data
    form.name_wsh = u.real_name_wsh || u.nickname_wsh || u.username_wsh || ''
    form.phone_wsh = u.phone_wsh || ''
  } catch {
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(loadApplication)

async function uploadQualImage(index, e) {
  const file = e.target?.files?.[0]
  if (!file) return
  uploadingIdx.value = index
  try {
    const formData = new FormData()
    formData.append('file', file)
    const r = await uploadFileToDirectory('qualifications', formData)
    if (r.code === 200 && r.data?.url_wsh) {
      qualImages.value[index] = r.data.url_wsh
    } else {
      appStore.addToast('图片上传失败', 'error')
    }
  } catch (e) {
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
    const r = await createKeeper(payload)
    if (r.code === 200) {
      appStore.addToast('申请提交成功，请等待商户审核', 'success')
      router.push('/profile')
    } else {
      error.value = r.message || '提交失败'
    }
  } catch (e) {
    error.value = e.response?.data?.message || '提交失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.ka-sub { margin: 12px 0 0; max-width: 620px; font-size: 13px; line-height: 1.8; color: var(--ref-ink-soft); opacity: 0.85; }

/* Sections */
.ka-section { margin-top: var(--space-lg); }
.ka-sec-head { display: flex; align-items: baseline; gap: var(--space-md); }
.ka-sec-title { font-size: 18px; font-weight: 600; }
.ka-sec-desc { margin: 8px 0 0; max-width: 560px; font-size: 13px; line-height: 1.7; color: var(--ref-ink-soft); opacity: 0.8; }

/* Card */
.ka-card {
  margin-top: var(--space-md); padding: var(--space-lg);
  border: 1px solid var(--ref-line); border-radius: var(--r-panel);
  background: var(--ref-surface);
}

/* Form grid */
.ka-grid { display: grid; grid-template-columns: repeat(2, 1fr); align-items: start; gap: var(--space-md) var(--space-lg); }
.ka-field { display: grid; gap: var(--space-sm); min-width: 0; }
.ka-field--wide { grid-column: 1 / -1; }
.ka-field--muted { opacity: 0.82; }
.ka-label { font-size: 12.5px; font-weight: 500; color: var(--ref-ink-soft); }
.ka-req { color: var(--ref-brand); }
.ka-input {
  width: 100%; height: var(--control-height); padding: 0 14px;
  border: 1px solid var(--ref-line); border-radius: var(--r-btn);
  background: var(--ref-surface); color: var(--ref-ink); font-size: 14px;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.ka-input::placeholder { color: var(--ref-muted); }
.ka-input:focus {
  outline: none;
  border-color: color-mix(in srgb, var(--ref-ink) 35%, transparent);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--ref-brand) 12%, transparent);
}
.ka-input:disabled {
  background: var(--ref-sand); color: var(--ref-ink-soft); cursor: not-allowed;
}
.ka-textarea {
  width: 100%; padding: 12px 14px; resize: vertical; min-height: 96px;
  border: 1px solid var(--ref-line); border-radius: var(--r-btn);
  background: var(--ref-surface); color: var(--ref-ink); font-size: 14px; line-height: 1.7;
  transition: border-color 0.15s, box-shadow 0.15s;
}
.ka-textarea::placeholder { color: var(--ref-muted); }
.ka-textarea:focus {
  outline: none;
  border-color: color-mix(in srgb, var(--ref-ink) 35%, transparent);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--ref-brand) 12%, transparent);
}
.ka-hint { margin: 0; font-size: 11.5px; line-height: 1.6; color: var(--ref-muted); }

/* Qualifications */
.ka-qual-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: var(--space-md); }
.ka-qual { display: grid; gap: 8px; min-width: 0; }
.ka-qual-label { margin: 0; font-size: 12px; font-weight: 500; color: var(--ref-ink-soft); }
.ka-qual-body { display: flex; flex-direction: column; align-items: stretch; gap: var(--space-12); }
.ka-qual-preview {
  position: relative; width: 100%; aspect-ratio: 16 / 11; overflow: hidden;
  border: 1px solid var(--ref-line); border-radius: var(--r-card); background: var(--ref-sand);
}
.ka-qual-preview img { width: 100%; height: 100%; object-fit: cover; }
.ka-qual-remove {
  position: absolute; top: 10px; right: 10px;
  display: flex; align-items: center; justify-content: center;
  width: 26px; height: 26px; padding: 0; border-radius: 50%; border: none;
  background: color-mix(in srgb, var(--ref-ink) 65%, transparent); color: var(--ref-cream);
  font-size: 12px; cursor: pointer; transition: background 0.15s, transform 0.15s;
}
.ka-qual-remove:hover { background: var(--ref-brand); transform: scale(1.06); }
.ka-qual-btn {
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px;
  width: 100%; aspect-ratio: 16 / 8; min-height: 96px;
  border: 1px dashed var(--ref-line); border-radius: var(--r-card);
  background: color-mix(in srgb, var(--ref-cream) 40%, var(--ref-surface));
  color: var(--ref-muted); font-size: 12px; cursor: pointer;
  transition: border-color 0.15s, color 0.15s, background 0.15s;
}
.ka-qual-btn:hover {
  border-color: color-mix(in srgb, var(--ref-ink) 35%, transparent);
  background: color-mix(in srgb, var(--ref-sand) 50%, var(--ref-surface));
  color: var(--ref-ink);
}
.ka-qual-btn.uploading { opacity: 0.55; pointer-events: none; }
.ka-qual-plus { font-size: 22px; font-weight: 300; line-height: 1; }
.ka-qual-note { margin: 18px 0 0; font-size: 12px; color: var(--ref-muted); }
.ka-num { color: var(--ref-ink-soft); font-variant-numeric: tabular-nums; font-weight: 600; }

/* Badges (progress) */
.badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: var(--radius-pill);
  font-size: 11px;
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;
}
.badge-warning { background: color-mix(in srgb, #b45309 12%, transparent); color: #92400e; }
.badge-success { background: color-mix(in srgb, var(--ref-moss, #3f5347) 13%, transparent); color: var(--ref-moss, #3f5347); }
.badge-danger { background: color-mix(in srgb, #b3402a 10%, transparent); color: color-mix(in srgb, #b3402a 90%, transparent); }
.badge-info { background: color-mix(in srgb, var(--ref-brand) 11%, transparent); color: var(--ref-brand-deep); }

/* Progress (已有申请) */
.ka-progress {
  margin-top: var(--space-md);
  padding: var(--space-lg);
  border: 1px solid var(--ref-line);
  border-radius: var(--r-panel);
  background: var(--ref-surface);
}
.ka-progress-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px 20px;
}
.ka-progress-copy { min-width: 0; }
.ka-progress-title {
  margin: 0;
  font-family: var(--ref-font-display);
  font-size: 22px;
  font-weight: 500;
  line-height: 1.25;
  letter-spacing: -0.01em;
  color: var(--ref-ink);
}
.ka-progress-sub { margin: 8px 0 0; font-size: 13px; line-height: 1.7; color: var(--ref-muted); }
.ka-progress-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-md) var(--space-lg);
  margin: 24px 0 0;
  padding: var(--space-lg) 0 0;
  border-top: 1px solid var(--ref-line);
}
.ka-progress-grid dt {
  font-size: 12px;
  text-transform: uppercase;
  color: var(--ref-muted);
}
.ka-progress-grid dd {
  margin: 6px 0 0;
  font-size: 13.5px;
  color: var(--ref-ink);
}
.ka-progress-bio {
  margin-top: var(--space-md);
  padding: 20px 0 0;
  border-top: 1px solid var(--ref-line);
  font-size: 13px;
  line-height: 1.8;
  color: var(--ref-ink-soft);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.ka-progress-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-12);
  margin-top: 24px;
}
@media (max-width: 760px) {
  .ka-progress-grid { grid-template-columns: 1fr; }
}

/* Error */
.ka-error {
  margin-top: 18px; padding: 12px 14px;
  border: 1px solid color-mix(in srgb, #b3402a 30%, transparent); border-radius: var(--r-btn);
  background: color-mix(in srgb, #b3402a 6%, var(--ref-surface));
  color: color-mix(in srgb, #b3402a 85%, transparent); font-size: 13px; line-height: 1.6;
}

/* Footer / CTA */
.ka-footer {
  display: flex; flex-wrap: wrap; justify-content: flex-end; gap: var(--space-12);
  margin-top: var(--space-lg); padding-top: var(--space-md); border-top: 1px solid var(--ref-line);
}
/* Skeleton */
.ka-skeleton-stack { display: grid; gap: var(--space-md); margin-top: 32px; }
.ka-skeleton {
  border-radius: var(--r-panel); border: 1px solid var(--ref-line);
  background: linear-gradient(90deg, var(--ref-sand) 25%, var(--ref-surface) 50%, var(--ref-sand) 75%);
  background-size: 200% 100%; animation: ka-shimmer 1.3s linear infinite;
}

/* Animations */
@keyframes ka-shimmer { to { background-position: -200% 0; } }

/* Responsive */
@media (max-width: 760px) {
  .ka-grid { grid-template-columns: 1fr; }
  .ka-qual-grid { grid-template-columns: 1fr; }
  .ka-card { padding: 22px; }
}
@media (max-width: 520px) {
  .keeper-shell { padding: 0 16px; }
  .ka-section { margin-top: 40px; }
  .ka-card { padding: 18px; }
  .ka-footer { flex-direction: column-reverse; }
  .ka-footer .cta { width: 100%; }
  .ka-qual-btn { aspect-ratio: auto; min-height: 120px; }
}
@media (prefers-reduced-motion: reduce) {
  .ka-skeleton { animation: none; }
}
</style>
