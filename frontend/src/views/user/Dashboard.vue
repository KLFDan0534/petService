<template>
  <div class="dashboard-page">
    <PopupNotice />
    <div class="overflow-hidden border-b-2 border-outline bg-sun">
      <div class="mx-auto grid max-w-page px-gutter md:grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)] md:gap-6">
        <div class="flex flex-col justify-center gap-5 pt-8 md:py-12">
          <div class="text-on-tint">
            <h1 class="font-cute text-title">
              {{ session.signedIn ? `${session.nickname}，今天带它去哪儿？` : '你出门，它有地方去' }}
            </h1>
            <p class="mt-1">寄养、洗澡、遛弯、上课、看医生，都在这条街上。</p>
          </div>
          <SearchBox value="" @search="onSearch" />
        </div>
        <img
          :src="ART.home"
          alt="柯基、布偶猫和金毛排着队走向小屋，仓鼠趴在窗口，鹦鹉站在屋顶"
          class="aspect-[3/2] w-full object-cover"
        >
      </div>
    </div>

    <Container class-name="pb-20">
      <main>
        <section aria-labelledby="kinds" class="pt-8">
          <h2 id="kinds" class="font-cute text-section">它今天需要什么</h2>
          <ul class="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-5">
            <li v-for="item in categories" :key="item.id_wsh">
              <AppLink
                :href="`/services?category=${item.id_wsh}`"
                :label="item.name_wsh"
                :class="`wobble-sm flex min-h-16 items-center gap-3 border-2 border-outline px-4 text-item font-bold text-on-tint hover:underline hover:decoration-2 hover:underline-offset-4 ${KIND_TINT[kindOf(item.code_wsh)]}`"
              >
                <KindIcon :kind="kindOf(item.code_wsh)" />
                {{ item.name_wsh }}
              </AppLink>
            </li>
          </ul>
        </section>

        <BannerStrip :banners="banners" />

        <section aria-labelledby="picks" class="pt-8">
          <div class="mb-5 flex flex-wrap items-baseline justify-between gap-3">
            <h2 id="picks" class="font-cute text-section">先看看这几样</h2>
            <AppLink
              href="/services?category="
              label="全部服务"
              class="font-bold underline decoration-2 underline-offset-4"
            >
              看全部服务
            </AppLink>
          </div>
          <Loaded :load="services" loading-label="正在挨家敲门" error-title="服务没有加载出来">
            <template #default="{ data }">
              <ul class="grid gap-x-7 gap-y-9 sm:grid-cols-2 lg:grid-cols-3">
                <ServiceCard
                  v-for="service in data"
                  :key="service.id_wsh"
                  :service="service"
                  :categories="categories"
                  :distance="distances[String(service.merchant_id_wsh)]"
                  :can-favorite="session.signedIn"
                />
              </ul>
            </template>
          </Loaded>
        </section>
      </main>
    </Container>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getActiveNotices } from '@/api/notice'
import { getMerchants } from '@/api/merchant'
import { getPublicServices } from '@/api/service'
import { useServiceDistance } from '@/composables/useServiceDistance'
import { useCategoryStore } from '@/stores/category'
import { ART } from '@/petcare/art'
import { KIND_TINT, kindOf } from '@/petcare/lib/kind'
import { normalizeList } from '@/petcare/lib/list'
import { useSession } from '@/petcare/lib/session'
import AppLink from '@/petcare/ui/AppLink.vue'
import BannerStrip from '@/petcare/ui/BannerStrip.vue'
import Container from '@/petcare/ui/Container.vue'
import KindIcon from '@/petcare/ui/KindIcon.vue'
import Loaded from '@/petcare/ui/Loaded.vue'
import PopupNotice from '@/petcare/ui/PopupNotice.vue'
import SearchBox from '@/petcare/ui/SearchBox.vue'
import ServiceCard from '@/petcare/ui/ServiceCard.vue'

const router = useRouter()
const session = useSession()
const categoryStore = useCategoryStore()
const { attachDistances } = useServiceDistance()

const categories = computed(() =>
  [...categoryStore.categories]
    .filter((item) => !item.parent_id_wsh)
    .sort(
      (a, b) =>
        Number(a.sort_order_wsh || 0) - Number(b.sort_order_wsh || 0) ||
        Number(a.id_wsh || 0) - Number(b.id_wsh || 0),
    )
    .slice(0, 5),
)

const banners = ref([])
const distances = ref({})
const services = reactive({ data: undefined, error: '', loading: false, retry: () => {} })

function onSearch(keyword) {
  router.push(`/services?keyword=${encodeURIComponent(keyword)}`)
}

async function loadBanners() {
  try {
    const response = await getActiveNotices({ type: 'banner' })
    if (response?.code === 200) banners.value = normalizeList(response.data)
  } catch {
    banners.value = []
  }
}

async function loadServices() {
  services.loading = true
  services.error = ''
  try {
    const response = await getPublicServices({ page_wsh: 1, size_wsh: 6, sort_wsh: 'default' })
    if (response?.code !== 200) throw new Error(response?.message || '服务没有加载出来')
    const list = normalizeList(response.data)
    services.data = list
    if (list.length) {
      const merchantResult = await getMerchants().catch(() => null)
      const merchants = merchantResult?.code === 200 ? normalizeList(merchantResult.data) : []
      void attachDistances(list, merchants).then(() => {
        const map = {}
        list.forEach((service) => {
          if (service.distance_m_wsh != null) map[String(service.merchant_id_wsh)] = service.distance_m_wsh
        })
        distances.value = map
      })
    }
  } catch (error) {
    services.error = error?.response?.data?.message || error?.message || '服务没有加载出来'
  } finally {
    services.loading = false
  }
}
services.retry = loadServices

onMounted(() => {
  void categoryStore.loadCategories()
  void loadBanners()
  void loadServices()
})
</script>
