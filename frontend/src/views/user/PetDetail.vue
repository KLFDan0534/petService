<template>
  <div class="pet-detail-page page-shell section-stack">
    <PageHeader :title="pet ? pet.name_wsh : '宠物档案'" :description="detailDescription">
      <template v-if="pet">
        <button type="button" class="btn btn-primary" @click="showEditDialog = true">编辑档案</button>
        <router-link to="/services" class="btn btn-outline">为它预约服务</router-link>
        <button type="button" class="btn btn-secondary" @click="goBack">返回列表</button>
      </template>
    </PageHeader>

    <LoadingSpinner v-if="loading" text="正在加载宠物档案…" />

    <EmptyState
      v-else-if="error && !pet"
      icon="!"
      title="宠物档案加载失败"
      :description="error"
    >
      <button type="button" class="btn btn-primary" @click="retry">重新加载</button>
    </EmptyState>

    <EmptyState
      v-else-if="!pet"
      icon="空"
      title="这份宠物档案不存在"
      description="它可能已被删除。回到列表看看其他宠物，或新建一份档案。"
    >
      <button type="button" class="btn btn-primary" @click="goBack">返回我的宠物</button>
    </EmptyState>

    <template v-else>
      <section class="detail-card card" aria-label="宠物基本信息">
        <div class="media-frame">
          <MediaWithFallback
            :src="pet.avatar_wsh"
            :alt="`${pet.name_wsh} 的照片`"
            class="media-image"
            placeholder="还没有照片"
            :fallback-src="petPhoto(pet.type_wsh)"
            loading="eager"
          />
          <label
            class="btn btn-secondary media-upload"
            :class="{ 'is-disabled': avatarUploading }"
            :aria-disabled="avatarUploading"
            title="更换照片"
          >
            <input
              type="file"
              accept="image/*"
              class="file-input"
              :disabled="avatarUploading"
              @change="onAvatarChange"
            >
            <svg
              v-if="!avatarUploading"
              viewBox="0 0 24 24"
              width="16"
              height="16"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              aria-hidden="true"
            >
              <path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z" />
              <circle cx="12" cy="13" r="4" />
            </svg>
            {{ avatarUploading ? '上传中…' : '更换照片' }}
          </label>
        </div>

        <div class="detail-copy">
          <p class="detail-meta">
            {{ petTypeLabel(pet.type_wsh) }} · {{ pet.breed_wsh || '未知品种' }}
          </p>

          <div class="detail-badges">
            <span :class="['badge', pet.vaccinated_wsh === 1 ? 'badge-success' : 'badge-secondary']">
              {{ pet.vaccinated_wsh === 1 ? '已免疫' : '未免疫' }}
            </span>
            <span :class="['badge', pet.sterilized_wsh === 1 ? 'badge-success' : 'badge-secondary']">
              {{ pet.sterilized_wsh === 1 ? '已绝育' : '未绝育' }}
            </span>
            <span v-if="pet.owner_name_wsh" class="badge">主人 · {{ pet.owner_name_wsh }}</span>
          </div>

          <dl class="detail-facts">
            <div>
              <dt>年龄</dt>
              <dd>{{ formatAge(pet.age_wsh) }}</dd>
            </div>
            <div>
              <dt>体重</dt>
              <dd>{{ pet.weight_wsh ? `${pet.weight_wsh} kg` : '—' }}</dd>
            </div>
            <div>
              <dt>性别</dt>
              <dd>{{ genderLabel(pet.gender_wsh) }}</dd>
            </div>
            <div>
              <dt>照护记录</dt>
              <dd>{{ orders.length }} 次</dd>
            </div>
          </dl>
        </div>
      </section>

      <section class="detail-section">
        <header class="section-heading">
          <div>
            <h2>照护要点</h2>
            <p>寄养入住时，照护师会逐条核对这些信息。</p>
          </div>
        </header>

        <div class="card notes-card">
          <div class="note-row">
            <h3>性格与照护说明</h3>
            <p>{{ pet.description_wsh || '暂未填写，补齐后照护师能更快掌握它的习惯。' }}</p>
          </div>
          <div class="note-row">
            <h3>过敏 / 禁忌</h3>
            <p class="note-danger">{{ pet.allergies_wsh || '暂未填写。' }}</p>
          </div>
          <div class="note-row">
            <h3>生活习惯</h3>
            <p>{{ pet.habits_wsh || '暂未填写。' }}</p>
          </div>
        </div>
      </section>

      <section class="detail-section">
        <header class="section-heading">
          <div>
            <h2>AI 健康报告</h2>
            <p>寄养期间每日生成照护小结，离店时生成一份健康总结。</p>
          </div>
        </header>

        <div v-if="reports.length" class="report-list">
          <article v-for="report in reports" :key="report.id_wsh" class="card report-card">
            <header class="report-head">
              <strong>
                {{
                  report.type_wsh === 'daily'
                    ? '日常报告'
                    : report.type_wsh === 'final'
                      ? '总结报告'
                      : report.type_wsh || '报告'
                }}
              </strong>
              <time>{{ formatDate(report.created_at_wsh) }}</time>
              <button type="button" class="btn btn-secondary btn-sm" @click="viewReport(report)">查看</button>
            </header>
            <p v-if="report.content_wsh" class="report-content">
              {{ report.content_wsh.slice(0, 120) }}{{ report.content_wsh.length > 120 ? '...' : '' }}
            </p>
          </article>
        </div>

        <EmptyState
          v-else
          icon="报"
          title="还没有健康报告"
          description="完成一次寄养后，每日照护小结与离店健康总结会自动归档到这里。"
        >
          <router-link to="/services" class="btn btn-outline">浏览照护服务</router-link>
        </EmptyState>
      </section>

      <section class="detail-section">
        <header class="section-heading">
          <div>
            <h2>服务记录</h2>
            <p>这只宠物参与过的寄养、洗护与陪伴订单。</p>
          </div>
          <router-link v-if="orders.length" to="/orders" class="btn btn-secondary btn-sm">全部订单</router-link>
        </header>

        <div v-if="orders.length" class="card order-list">
          <router-link
            v-for="order in orders"
            :key="order.id_wsh"
            :to="`/orders/${order.id_wsh}`"
            class="order-row"
          >
            <span class="order-main">
              <strong>{{ order.service_name_wsh || '寄养服务' }}</strong>
              <span>
                {{ formatDate(order.start_date_wsh) }} 至 {{ formatDate(order.end_date_wsh) }}
                <template v-if="order.order_no_wsh"> · #{{ order.order_no_wsh }}</template>
              </span>
            </span>
            <span :class="['badge', orderBadge(order.status_wsh)]">{{ orderLabel(order.status_wsh) }}</span>
          </router-link>
        </div>

        <EmptyState
          v-else
          icon="单"
          title="还没有服务记录"
          description="下单时选择这只宠物，照护日报会自动归档到这里。"
        >
          <router-link to="/services" class="btn btn-outline">浏览照护服务</router-link>
        </EmptyState>
      </section>
    </template>

    <PetFormDialog
      :visible="showEditDialog"
      :pet="pet"
      :saving="saving"
      :server-error="serverError"
      @save="handleSave"
      @close="showEditDialog = false"
    />

    <AppDialog
      :visible="Boolean(viewingReport)"
      :title="viewingReport?.type_wsh === 'final' ? '寄养总结报告' : '健康报告'"
      size="wide"
      @close="viewingReport = null"
    >
      <template v-if="viewingReport">
        <time class="report-dialog-time">{{ formatDate(viewingReport.created_at_wsh) }}</time>
        <p class="report-dialog-content">{{ viewingReport.content_wsh || '暂无内容' }}</p>
      </template>
      <template #footer>
        <button type="button" class="btn btn-primary" @click="viewingReport = null">我知道了</button>
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAppStore } from '@/stores/app'
import { usePetDetail } from '@/composables/usePetDetail'
import { petPhoto } from '@/petcare/art'
import PageHeader from '@/components/common/PageHeader.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import PetFormDialog from '@/components/pet/PetFormDialog.vue'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()

const {
  loading,
  error,
  pet,
  orders,
  reports,
  formatAge,
  genderLabel,
  orderLabel,
  orderBadge,
  formatDate,
  load,
  retry,
  updateAvatar,
  updateProfile,
} = usePetDetail(route.params.id)

const showEditDialog = ref(false)
const viewingReport = ref(null)
const saving = ref(false)
const serverError = ref('')
const avatarUploading = ref(false)

const detailDescription = computed(() => {
  if (!pet.value) return loading.value ? '正在同步宠物档案…' : '查看照护要点、健康报告与服务记录。'
  return `${petTypeLabel(pet.value.type_wsh)} · ${pet.value.breed_wsh || '未知品种'}`
})

function petTypeLabel(type) {
  const labels = { dog: '狗', cat: '猫', rabbit: '兔子', bird: '鸟', fish: '鱼', hamster: '仓鼠', other: '其他' }
  return labels[String(type || 'other').toLowerCase()] || type || '其他'
}

async function onAvatarChange(event) {
  const file = event.target?.files?.[0]
  if (!file || avatarUploading.value) return
  avatarUploading.value = true
  try {
    await updateAvatar(file)
    appStore.addToast('头像更新成功', 'success')
  } catch (caught) {
    appStore.addToast('上传失败: ' + (caught.message || '未知错误'), 'error')
  } finally {
    avatarUploading.value = false
    event.target.value = ''
  }
}

async function handleSave(payload) {
  if (saving.value) return
  saving.value = true
  serverError.value = ''
  try {
    await updateProfile(payload)
    showEditDialog.value = false
    appStore.addToast('更新成功', 'success')
  } catch (caught) {
    serverError.value = caught.message || '保存失败'
  } finally {
    saving.value = false
  }
}

function viewReport(report) {
  viewingReport.value = report
}

function goBack() {
  router.push('/pets')
}

onMounted(load)
</script>

<style scoped>
.pet-detail-page {
  width: 100%;
}

.detail-card {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(0, 3fr);
  gap: var(--space-6);
}

.media-frame {
  position: relative;
  overflow: hidden;
  aspect-ratio: 4 / 5;
  background: var(--ref-sand);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-hero);
}

.media-image {
  width: 100%;
  height: 100%;
}

.media-image :deep(.media-image),
.media-image :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.media-image :deep(.media-placeholder) {
  color: var(--ref-muted);
  background: var(--ref-sand);
}

.file-input {
  display: none;
}

.media-upload {
  position: absolute;
  right: var(--space-3);
  bottom: var(--space-3);
}

.detail-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-4);
}

.detail-meta {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
}

.detail-badges {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.detail-facts {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-4);
  padding-top: var(--space-5);
  border-top: 1px solid var(--ref-line);
}

.detail-facts dt,
.note-row h3,
.report-head time {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-weight: 600;
}

.detail-facts dd {
  margin-top: var(--space-2);
  color: var(--ref-ink);
  font-size: var(--text-lg);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.detail-section {
  display: grid;
  gap: var(--space-4);
}

.section-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4);
}

.section-heading h2 {
  color: var(--ref-ink);
  font-size: var(--text-lg);
  line-height: var(--leading-tight);
}

.section-heading p {
  margin-top: var(--space-2);
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.notes-card {
  display: grid;
  gap: 0;
}

.note-row {
  padding-block: var(--space-4);
  border-bottom: 1px solid var(--ref-line);
}

.note-row:first-child {
  padding-top: 0;
}

.note-row:last-child {
  padding-bottom: 0;
  border-bottom: 0;
}

.note-row p {
  margin-top: var(--space-2);
  color: var(--ref-ink-soft);
  line-height: var(--leading-relaxed);
  white-space: pre-wrap;
}

.note-row .note-danger {
  color: var(--ref-danger);
}

.report-list {
  display: grid;
  gap: var(--space-3);
}

.report-card {
  display: grid;
  gap: var(--space-3);
}

.report-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
}

.report-head strong {
  color: var(--ref-ink);
  font-size: var(--text-base);
}

.report-head .btn {
  margin-left: auto;
}

.report-content {
  color: var(--ref-ink-soft);
  line-height: var(--leading-relaxed);
}

.order-list {
  padding-block: 0;
}

.order-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  padding-block: var(--space-4);
  color: var(--ref-ink);
  border-bottom: 1px solid var(--ref-line);
}

.order-row:last-child {
  border-bottom: 0;
}

.order-row:hover {
  color: var(--ref-brand-deep);
}

.order-main {
  display: grid;
  min-width: 0;
  gap: var(--space-1);
}

.order-main strong {
  font-size: var(--text-sm);
}

.order-main span {
  color: var(--ref-muted);
  font-size: var(--text-xs);
  font-variant-numeric: tabular-nums;
}

@media (max-width: 800px) {
  .detail-card {
    grid-template-columns: 1fr;
  }

  .media-frame {
    aspect-ratio: 4 / 3;
  }
}

@media (max-width: 560px) {
  .detail-facts {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .section-heading,
  .order-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
.report-dialog-time {
  color: var(--ref-muted);
  font-size: var(--text-xs);
}

.report-dialog-content {
  margin-top: var(--space-3);
  color: var(--ref-ink-soft);
  line-height: var(--leading-relaxed);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
</style>
