<template>
  <!-- 鼠标移到横幅上、或者键盘聚焦进来，都先停下自动轮播，让人看清楚再走 -->
  <section
    v-if="slides.length"
    class="campaign-banner"
    aria-label="平台广告"
    @mouseenter="pause"
    @mouseleave="resume"
    @focusin="pause"
    @focusout="resume"
  >
    <Transition name="campaign-fade" mode="out-in">
      <a
        :key="currentBanner.id_wsh"
        class="campaign-slide"
        :class="{ 'is-linked': safeCurrentLink }"
        :href="safeCurrentLink || undefined"
        :target="safeCurrentLink ? '_blank' : undefined"
        :rel="safeCurrentLink ? 'noopener noreferrer' : undefined"
        :aria-label="safeCurrentLink ? `查看广告：${currentBanner.title_wsh}` : undefined"
      >
        <MediaWithFallback
          class="campaign-media"
          :src="currentBanner.image_url_wsh"
          :alt="currentBanner.title_wsh || '平台广告图片'"
          :placeholder="currentBanner.title_wsh || '平台广告'"
          :fallback-src="HERO_IMAGE"
          loading="eager"
        />
        <span class="campaign-copy">
          <span class="campaign-label">平台广告</span>
          <strong>{{ currentBanner.title_wsh || '平台精选活动' }}</strong>
          <span v-if="safeCurrentLink" class="campaign-action">
            查看活动
            <AppIcon aria-hidden="true"><ArrowRight /></AppIcon>
          </span>
        </span>
      </a>
    </Transition>

    <!-- 只有一条广告时，左右箭头和圆点摆出来也没得点，索性不渲染 -->
    <template v-if="slides.length > 1">
      <button class="campaign-arrow campaign-prev" type="button" aria-label="上一条广告" @click="showPrevious">
        <AppIcon aria-hidden="true"><ArrowLeft /></AppIcon>
      </button>
      <button class="campaign-arrow campaign-next" type="button" aria-label="下一条广告" @click="showNext">
        <AppIcon aria-hidden="true"><ArrowRight /></AppIcon>
      </button>
      <div class="campaign-dots" aria-label="广告切换">
        <button
          v-for="(banner, index) in slides"
          :key="banner.id_wsh"
          type="button"
          :class="{ active: activeIndex === index }"
          :aria-label="`查看第 ${index + 1} 条广告`"
          :aria-current="activeIndex === index ? 'true' : undefined"
          @click="showSlide(index)"
        />
      </div>
    </template>
  </section>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import MediaWithFallback from '@/components/common/MediaWithFallback.vue'
import { HERO_IMAGE } from '@/data/localPhotos'

const props = defineProps({
  banners: { type: Array, default: () => [] },
})

// activeIndex 记当前停在第几条；timer 存定时器编号，想停的时候得靠它
const activeIndex = ref(0)
let timer = null

// 先把没有 id 的、被下架的广告剔掉，后面的下标都按这份干净列表来数
const slides = computed(() => props.banners.filter(banner => banner?.id_wsh && banner.status_wsh !== 0))
const currentBanner = computed(() => slides.value[activeIndex.value] || {})
const safeCurrentLink = computed(() => toSafeUrl(currentBanner.value.link_url_wsh))

// 为什么链接还要再验一遍？后台填的可能是一串 javascript: 开头的地址，直接塞进 href 点一下就执行脚本了
function toSafeUrl(value) {
  const rawUrl = String(value || '').trim()
  if (!rawUrl || typeof window === 'undefined') return ''

  try {
    const parsedUrl = new URL(rawUrl, window.location.origin)
    return ['http:', 'https:'].includes(parsedUrl.protocol) ? parsedUrl.href : ''
  } catch (_) {
    return ''
  }
}

// 点圆点、点箭头最后都落到这里；加长度再取余，是为了从最后一条往后翻能绕回第一条
function showSlide(index) {
  if (!slides.value.length) return
  activeIndex.value = (index + slides.value.length) % slides.value.length
  resume()
}

function showPrevious() {
  showSlide(activeIndex.value - 1)
}

function showNext() {
  showSlide(activeIndex.value + 1)
}

// 系统里开了「减少动态效果」的人，就别给他自动翻页了，晃着难受
function prefersReducedMotion() {
  return window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
}

// 停表：清掉定时器再把编号置空，不然下次判断不出到底还转不转
function pause() {
  if (timer) window.clearInterval(timer)
  timer = null
}

// 开表：先停旧的再起新的，这样连点几下箭头也不会同时有好几个定时器在跑
function resume() {
  pause()
  if (slides.value.length > 1 && !prefersReducedMotion()) {
    timer = window.setInterval(() => {
      activeIndex.value = (activeIndex.value + 1) % slides.value.length
    }, 6000)
  }
}

// 广告列表换了（比如接口数据刚回来），回到第一条重新开始转
watch(slides, () => {
  activeIndex.value = 0
  resume()
})

// 挂上去才开始转；卸载时一定要停，否则组件没了定时器还在后台一直跑
onMounted(resume)
onUnmounted(pause)
</script>

<style scoped>
.campaign-banner {
  position: relative;
  width: 100%;
  min-height: 132px;
  aspect-ratio: 7 / 1;
  overflow: hidden;
  background: var(--ref-inverse-surface);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
}

.campaign-slide,
.campaign-media {
  display: block;
  width: 100%;
  height: 100%;
}

.campaign-slide {
  position: absolute;
  inset: 0;
  color: var(--ref-inverse-ink);
  background: var(--ref-inverse-surface);
  cursor: default;
}

.campaign-slide.is-linked {
  cursor: pointer;
}

.campaign-slide::after {
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(36, 28, 20, 0.92) 0%, rgba(36, 28, 20, 0.58) 52%, rgba(36, 28, 20, 0.12) 82%);
  content: '';
  pointer-events: none;
}

.campaign-banner :deep(.media-placeholder) {
  color: color-mix(in srgb, var(--ref-inverse-ink) 28%, transparent);
  background: var(--ref-inverse-surface);
}

.campaign-banner :deep(.media-placeholder .el-icon) {
  color: color-mix(in srgb, var(--ref-inverse-ink) 24%, transparent);
  font-size: 26px;
}

.campaign-banner :deep(.media-placeholder > *) {
  display: none;
}

.campaign-copy {
  position: absolute;
  z-index: 1;
  bottom: var(--space-4);
  left: clamp(56px, 6vw, 80px);
  display: flex;
  max-width: min(520px, calc(100% - 120px));
  align-items: flex-start;
  flex-direction: column;
  gap: var(--space-1);
}

.campaign-label {
  color: color-mix(in srgb, var(--ref-inverse-ink) 72%, transparent);
  font-size: var(--text-xs);
  font-weight: 500;
}

.campaign-copy strong {
  font-family: var(--ref-font-sans);
  font-size: clamp(18px, 2vw, 22px);
  font-weight: 600;
  line-height: 1.3;
  text-wrap: balance;
}

.campaign-action {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  color: color-mix(in srgb, var(--ref-inverse-ink) 88%, transparent);
  font-size: var(--text-xs);
  font-weight: 500;
}

.campaign-arrow {
  position: absolute;
  z-index: 2;
  top: 50%;
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  color: var(--ref-inverse-ink);
  background: color-mix(in srgb, var(--ref-cream) 92%, transparent);
  border: 1px solid color-mix(in srgb, var(--ref-cream) 72%, transparent);
  border-radius: var(--radius-xs);
  transform: translateY(-50%);
  transition: background-color var(--transition-fast);
}

.campaign-arrow:hover {
  background: color-mix(in srgb, var(--ref-surface) 92%, transparent);
}

.campaign-prev { left: 12px; }
.campaign-next { right: 12px; }

.campaign-dots {
  position: absolute;
  z-index: 2;
  right: var(--space-4);
  bottom: var(--space-3);
  display: flex;
  gap: var(--space-2);
}

.campaign-dots button {
  width: 16px;
  height: 2px;
  padding: 0;
  background: color-mix(in srgb, var(--ref-inverse-ink) 42%, transparent);
  border: 0;
  border-radius: var(--radius-xs);
  transition: background-color var(--transition-fast);
}

.campaign-dots button.active {
  width: 24px;
  background: var(--ref-inverse-ink);
}

.campaign-fade-enter-active,
.campaign-fade-leave-active {
  transition: opacity 220ms ease-out;
}

.campaign-fade-enter-from,
.campaign-fade-leave-to {
  opacity: 0;
}

@media (max-width: 720px) {
  .campaign-banner {
    min-height: 180px;
    aspect-ratio: 16 / 9;
  }

  .campaign-slide::after {
    background: linear-gradient(0deg, rgba(36, 28, 20, 0.9) 0%, rgba(36, 28, 20, 0.14) 82%);
  }

  .campaign-copy {
    right: var(--space-4);
    bottom: var(--space-3);
    left: var(--space-4);
    max-width: none;
  }

  .campaign-arrow {
    top: var(--space-3);
    width: 36px;
    height: 36px;
    transform: none;
  }

  .campaign-prev { left: auto; right: 68px; }
  .campaign-next { right: 12px; }
}

@media (prefers-reduced-motion: reduce) {
  .campaign-arrow,
  .campaign-dots button,
  .campaign-fade-enter-active,
  .campaign-fade-leave-active {
    transition: none;
  }
}
</style>