<template>
  <div class="merchant-pets-page">
    <PageHeader title="宠物" description="在店里约过服务的都在这儿。档案由主人填写，这里只能看。" />

    <LoadingSpinner v-if="loading" text="正在取数据..." />

    <EmptyState
      v-else-if="loadError"
      tone="error"
      icon="!"
      title="宠物没有加载出来"
      :description="loadError"
    >
      <button class="btn btn-primary" type="button" @click="loadPets">重新加载</button>
    </EmptyState>

    <EmptyState
      v-else-if="!pets.length"
      icon="宠"
      title="还没有服务过的宠物"
      description="等有顾客下单后，宠物档案会自动出现在这里。"
    />

    <template v-else>
      <div class="pets-toolbar">
        <label class="search-box">
          <AppIcon aria-hidden="true"><Search /></AppIcon>
          <input
            v-model.trim="keyword"
            type="search"
            aria-label="搜名字、主人或品种"
            placeholder="搜名字、主人或品种"
            autocomplete="off"
          >
        </label>
        <div class="type-chips" role="group" aria-label="种类">
          <button
            v-for="option in typeOptions"
            :key="option.value ?? 'all'"
            type="button"
            class="type-chip"
            :class="{ 'is-active': type === option.value }"
            :aria-pressed="type === option.value"
            @click="type = option.value"
          >
            {{ option.label }}
          </button>
        </div>
      </div>

      <DataTable :columns="columns" :data="pagedPets" row-key="id_wsh">
        <template #default="{ row }">
          <button class="btn btn-sm btn-outline" type="button" @click="viewing = row">查看</button>
        </template>
      </DataTable>
      <PaginationBar
        :page="currentPage"
        :page-size="pageSize"
        :total="total"
        :page-sizes="pageSizes"
        label="宠物列表分页"
        @update:page="setPage"
        @update:page-size="setPageSize"
      />

      <AppDialog :visible="!!viewing" :width="440" title="宠物档案" @close="viewing = null">
        <dl v-if="viewing" class="pet-detail">
          <div><dt>名字</dt><dd>{{ viewing.name_wsh || '-' }}</dd></div>
          <div><dt>种类</dt><dd>{{ petTypeLabel(viewing.type_wsh) }}</dd></div>
          <div><dt>品种</dt><dd>{{ viewing.breed_wsh || '-' }}</dd></div>
          <div><dt>年龄</dt><dd>{{ viewing.age_wsh ? viewing.age_wsh + ' 岁' : '-' }}</dd></div>
          <div><dt>体重</dt><dd>{{ viewing.weight_wsh != null ? viewing.weight_wsh + ' 公斤' : '-' }}</dd></div>
          <div><dt>主人</dt><dd>{{ viewing.owner_name_wsh || '-' }}</dd></div>
        </dl>
        <template #footer>
          <button class="btn btn-secondary btn-sm" type="button" @click="viewing = null">关闭</button>
        </template>
      </AppDialog>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/common/PageHeader.vue'
import DataTable from '@/components/common/DataTable.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
import AppDialog from '@/components/common/AppDialog.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getMerchantPets } from '@/api/pet'
import { petTypeLabel } from '@/domain/PetDomain'
import PaginationBar from '@/components/common/PaginationBar.vue'
import { usePagination } from '@/composables/usePagination'

const loading = ref(true)
const loadError = ref('')
const pets = ref([])
const keyword = ref('')
const type = ref(null)
const viewing = ref(null)

const typeOptions = computed(() => {
  const types = [...new Set(pets.value.map((pet) => pet.type_wsh).filter(Boolean))]
  return [
    { value: null, label: '全部' },
    ...types.map((value) => ({ value, label: petTypeLabel(value) })),
  ]
})

const filteredPets = computed(() => {
  const word = keyword.value.toLowerCase()
  return pets.value
    .filter((pet) => !type.value || pet.type_wsh === type.value)
    .filter((pet) => !word || `${pet.name_wsh || ''}${pet.owner_name_wsh || ''}${pet.breed_wsh || ''}`.toLowerCase().includes(word))
    .map((pet) => ({
      ...pet,
      type_wsh: petTypeLabel(pet.type_wsh),
      age_wsh: pet.age_wsh ? `${pet.age_wsh} 岁` : '—',
      weight_wsh: pet.weight_wsh != null ? `${pet.weight_wsh} 公斤` : '—',
      owner_name_wsh: pet.owner_name_wsh || '—',
    }))
})
const { currentPage, pageSize, pageSizes, total, paged: pagedPets, setPage, setPageSize } = usePagination(filteredPets)

const columns = [
  { label: '宠物', key: 'name_wsh' },
  { label: '种类', key: 'type_wsh' },
  { label: '年龄', key: 'age_wsh' },
  { label: '体重', key: 'weight_wsh' },
  { label: '主人', key: 'owner_name_wsh' },
]

async function loadPets() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await getMerchantPets()
    if (response.code !== 200) throw new Error(response.message || '请求失败')
    const payload = response.data
    pets.value = Array.isArray(payload?.list) ? payload.list : (Array.isArray(payload) ? payload : [])
  } catch (error) {
    loadError.value = error?.message || '网络不可用，请稍后重试。'
  } finally {
    loading.value = false
  }
}

onMounted(loadPets)
</script>

<style scoped>
.merchant-pets-page {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.pets-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-4);
  margin-bottom: var(--space-1);
}

/* 界面9 SearchBox：52 高、wobble-sm、左侧放大镜 */
.search-box {
  position: relative;
  display: flex;
  flex: 1 1 260px;
  max-width: 520px;
  align-items: center;
}

.search-box :deep(.el-icon) {
  position: absolute;
  left: var(--space-3);
  color: var(--ref-ink);
  font-size: 18px;
  pointer-events: none;
}

.search-box input {
  height: var(--control-height-lg);
  padding-left: calc(var(--space-8) + var(--space-1));
  border-radius: var(--radius-wobble-sm);
  font-size: var(--text-item);
}

.type-chips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.type-chip {
  display: inline-flex;
  height: var(--control-height);
  align-items: center;
  padding: 0 var(--space-3);
  color: var(--ref-ink-soft);
  background: transparent;
  border: 2px solid transparent;
  border-radius: var(--radius-wobble-sm);
  font-size: var(--text-body);
  white-space: nowrap;
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast);
}

.type-chip:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

.type-chip.is-active {
  color: var(--on-tint);
  background: var(--tint-sun);
  border-color: var(--ink-outline);
  font-weight: 700;
}

.pet-detail {
  display: grid;
  gap: var(--space-1);
}

.pet-detail div {
  display: flex;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-2) 0;
  border-bottom: 2px solid var(--ref-line);
}

.pet-detail div:last-child {
  border-bottom: 0;
}

.pet-detail dt {
  color: var(--ref-ink-soft);
  font-size: var(--text-body);
}

.pet-detail dd {
  margin: 0;
  color: var(--ref-ink);
  font-size: var(--text-body);
  text-align: right;
}
</style>
