<template>
  <button
    type="button"
    class="favorite-toggle btn"
    :class="[isFavorited ? activeClass : inactiveClass, showText ? 'has-text' : 'is-icon-only']"
    :disabled="buttonDisabled"
    :aria-label="ariaLabel"
    @click.stop="handleClick"
  >
    <AppIcon class="favorite-toggle-icon">
      <StarFilled v-if="isFavorited" />
      <Star v-else />
    </AppIcon>
    <span v-if="showText">{{ isFavorited ? favoritedLabel : unfavoritedLabel }}</span>
  </button>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { Star, StarFilled } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { useFavoriteState } from '@/composables/useFavoriteState'
import { isFavoriteTargetType, normalizeFavoriteTargetType } from '@/constants/favorite'

const props = defineProps({
  // 要收藏的东西的 id，服务、商家、宠物都用这个字段
  targetId: {
    type: [Number, String],
    required: true,
  },
  // 收藏的类型，后端靠它决定写到哪张表
  targetType: {
    type: String,
    required: true,
  },
  // 要不要显示「收藏 / 已收藏」文字，关掉就只剩一颗星
  showText: {
    type: Boolean,
    default: true,
  },
  favoritedLabel: {
    type: String,
    default: '\u5df2\u6536\u85cf',
  },
  unfavoritedLabel: {
    type: String,
    default: '\u6536\u85cf',
  },
  activeClass: {
    type: String,
    default: 'is-favorited',
  },
  inactiveClass: {
    type: String,
    default: 'is-unfavorited',
  },
})

const route = useRoute()
const authStore = useAuthStore()
const appStore = useAppStore()

// id 统一转成数字，后端要的是数字
const targetId = computed(() => Number(props.targetId))
// 类型统一成小写，防止调用方写成 Service / SERVICE
const targetType = computed(() => normalizeFavoriteTargetType(props.targetType))
// id 有效、类型也认识，才算这颗按钮能正常用
const targetReady = computed(() => targetId.value > 0 && isFavoriteTargetType(targetType.value))
// 登录了、参数也合法，才去后端查收藏状态；否则只在本地显示个样子
const syncEnabled = computed(() => authStore.isLoggedIn && targetReady.value)

const {
  isFavorited,
  loading,   // 正在查收藏状态
  toggling,  // 正在提交收藏 / 取消收藏
  toggle,
} = useFavoriteState(targetId, targetType, { enabled: syncEnabled })

// 查询中、提交中、参数不对，三种情况都不让点
const buttonDisabled = computed(() => loading.value || toggling.value || !targetReady.value)
const ariaLabel = computed(() => (isFavorited.value ? props.favoritedLabel : props.unfavoritedLabel))

async function handleClick() {
  // 没登录：先记住当前页面，登录完还能跳回来
  if (!authStore.isLoggedIn) {
    appStore.loginRedirectPath = route.fullPath
    appStore.showLoginPrompt = true
    return
  }
  if (!targetReady.value) {
    appStore.addToast('\u4e0d\u652f\u6301\u7684\u6536\u85cf\u7c7b\u578b', 'error')
    return
  }
  try {
    await toggle()
    // 接口成功后，isFavorited 已经是新状态了，直接按它提示
    appStore.addToast(isFavorited.value ? '\u5df2\u6536\u85cf' : '\u5df2\u53d6\u6d88\u6536\u85cf', 'success')
  } catch {
    appStore.addToast('\u64cd\u4f5c\u5931\u8d25', 'error')
  }
}
</script>

<style scoped>
.favorite-toggle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  border: none;
  background: transparent;
  color: var(--ref-muted);
  cursor: pointer;
  white-space: nowrap;
  flex-shrink: 0;
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast),
    border-color var(--transition-fast);
}

/* 带文字：直角圆角按钮，宽度随文案自适应 */
.favorite-toggle.has-text {
  height: var(--control-height);
  padding: 0 var(--space-4);
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  background: var(--ref-surface);
  font-size: var(--text-sm);
  font-weight: 500;
  line-height: 1;
}

.favorite-toggle.has-text:hover {
  color: var(--ref-brand-deep);
  border-color: color-mix(in srgb, var(--ref-brand) 45%, var(--ref-line));
  background: var(--ref-cream);
}

/* 纯图标：40×40 方形按钮 */
.favorite-toggle.is-icon-only {
  width: var(--control-height);
  height: var(--control-height);
  padding: 0;
  border-radius: var(--radius-control);
}

.favorite-toggle.is-icon-only:hover {
  color: var(--ref-brand-deep);
  background: var(--ref-cream);
}

.favorite-toggle.is-favorited {
  color: var(--ref-brand-deep);
}

.favorite-toggle.has-text.is-favorited {
  border-color: color-mix(in srgb, var(--ref-brand) 45%, var(--ref-line));
  background: color-mix(in srgb, var(--ref-brand) 8%, var(--ref-surface));
}

.favorite-toggle.is-favorited .favorite-toggle-icon {
  color: var(--ref-brand-deep);
}

.favorite-toggle.is-unfavorited {
  color: var(--color-muted-foreground);
}

.favorite-toggle:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.favorite-toggle-icon {
  font-size: 20px;
  flex-shrink: 0;
}
</style>
