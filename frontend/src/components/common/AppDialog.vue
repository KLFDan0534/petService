<template>
  <div v-if="visible" class="app-dialog-overlay" @mousedown.self="onOverlayClick">
    <section
      ref="containerRef"
      class="app-dialog"
      :class="className"
      role="dialog"
      aria-modal="true"
      :aria-label="ariaLabel || undefined"
      :aria-labelledby="!ariaLabel && title ? titleId : undefined"
      :aria-describedby="description ? descriptionId : undefined"
      :style="containerStyle"
      tabindex="-1"
    >
      <header v-if="title || $slots.header || description" class="app-dialog__header">
        <div class="app-dialog__header-text">
          <slot name="header">
            <h2 v-if="title" :id="titleId">{{ title }}</h2>
          </slot>
          <p v-if="description" :id="descriptionId" class="app-dialog__description">{{ description }}</p>
        </div>
        <button
          v-if="showClose"
          type="button"
          class="app-dialog__close"
          aria-label="关闭"
          @click="emit('close')"
        >
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
            <line x1="18" y1="6" x2="6" y2="18" />
            <line x1="6" y1="6" x2="18" y2="18" />
          </svg>
        </button>
      </header>

      <div v-if="$slots.default" class="app-dialog__body">
        <slot />
      </div>

      <footer v-if="$slots.footer" class="app-dialog__footer">
        <slot name="footer" />
      </footer>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const SIZE_MAP = { sm: 400, md: 440, wide: 520, lg: 640, xl: 960 }
let dialogSequence = 0

function widthToSize(width) {
  if (width <= 400) return 'sm'
  if (width <= 440) return 'md'
  if (width <= 520) return 'wide'
  if (width <= 640) return 'lg'
  return 'xl'
}

const props = defineProps({
  visible: Boolean,
  title: { type: String, default: '' },
  description: String,
  width: { type: Number, default: 500 },
  size: { type: String, default: '' },
  showClose: { type: Boolean, default: true },
  closeOnOverlay: { type: Boolean, default: true },
  closeOnEsc: { type: Boolean, default: true },
  ariaLabel: { type: String, default: '' },
  className: { type: String, default: '' },
})

const emit = defineEmits(['close'])
const containerRef = ref(null)
const titleId = `app-dialog-title-${++dialogSequence}`
const descriptionId = `app-dialog-description-${dialogSequence}`
let previousFocus = null
let previousBodyOverflow = ''

const sizeKey = computed(() => props.size || widthToSize(props.width))
const containerStyle = computed(() => {
  const width = SIZE_MAP[sizeKey.value] || SIZE_MAP.wide
  return { maxWidth: `${width}px`, width: `min(${width}px, calc(100vw - 32px))` }
})

function focusableElements() {
  if (!containerRef.value) return []
  return [...containerRef.value.querySelectorAll(
    'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
  )].filter((element) => !element.hidden && element.getAttribute('aria-hidden') !== 'true')
}

function onOverlayClick() {
  if (props.closeOnOverlay) emit('close')
}

function onKeydown(event) {
  if (!props.visible) return
  if (event.key === 'Escape' && props.closeOnEsc) {
    event.preventDefault()
    emit('close')
    return
  }
  if (event.key !== 'Tab') return

  const focusable = focusableElements()
  if (focusable.length === 0) {
    event.preventDefault()
    containerRef.value?.focus()
    return
  }

  const first = focusable[0]
  const last = focusable[focusable.length - 1]
  if (event.shiftKey && (document.activeElement === first || document.activeElement === containerRef.value)) {
    event.preventDefault()
    last.focus()
  } else if (!event.shiftKey && document.activeElement === last) {
    event.preventDefault()
    first.focus()
  }
}

watch(
  () => props.visible,
  async (visible) => {
    if (visible) {
      previousFocus = document.activeElement
      previousBodyOverflow = document.body.style.overflow
      document.body.style.overflow = 'hidden'
      await nextTick()
      const preferred = containerRef.value?.querySelector('[autofocus]') || containerRef.value
      preferred?.focus?.({ preventScroll: true })
      return
    }

    document.body.style.overflow = previousBodyOverflow
    await nextTick()
    if (previousFocus instanceof HTMLElement && previousFocus.isConnected) {
      previousFocus.focus({ preventScroll: true })
    }
    previousFocus = null
  },
  { immediate: true },
)

onMounted(() => document.addEventListener('keydown', onKeydown))
onBeforeUnmount(() => {
  document.removeEventListener('keydown', onKeydown)
  document.body.style.overflow = previousBodyOverflow
})
</script>

<style scoped>
.app-dialog-overlay {
  position: fixed;
  inset: 0;
  z-index: var(--z-modal);
  display: grid;
  place-items: center;
  padding: var(--space-4);
  background: rgba(23, 19, 15, 0.56);
  animation: app-dialog-fade var(--transition-fast);
}

.app-dialog {
  width: min(520px, calc(100vw - 32px));
  max-height: min(90vh, 760px);
  padding: var(--space-6);
  overflow-y: auto;
  color: var(--ref-ink);
  background: var(--ref-surface);
  border: 2px solid var(--ink-outline);
  border-radius: var(--radius-wobble);
  box-shadow: var(--shadow-float);
  outline: none;
  animation: app-dialog-in var(--transition-normal);
}

.app-dialog__header {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
}

.app-dialog__header-text {
  min-width: 0;
  flex: 1;
}

.app-dialog__header h2 {
  color: var(--ref-ink);
  font-family: var(--font-cute);
  font-size: var(--text-section);
  font-weight: 400;
  line-height: var(--leading-tight);
}

.app-dialog__description {
  margin-top: var(--space-2);
  color: var(--ref-muted);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.app-dialog__close {
  display: grid;
  width: var(--control-height-xs);
  height: var(--control-height-xs);
  flex: 0 0 auto;
  place-items: center;
  color: var(--ref-muted);
  background: transparent;
  border: 2px solid transparent;
  border-radius: var(--radius-full);
  transition:
    color var(--transition-fast),
    background-color var(--transition-fast);
}

.app-dialog__close:hover {
  color: var(--ref-ink);
  background: var(--ref-sand);
}

.app-dialog__body {
  color: var(--ref-ink-soft);
  font-size: var(--text-sm);
  line-height: var(--leading-relaxed);
}

.app-dialog__footer {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: var(--space-3);
  margin-top: var(--space-6);
  padding-top: var(--space-4);
  border-top: 1px solid var(--ref-line);
}

@keyframes app-dialog-fade {
  from {
    opacity: 0;
  }
}

@keyframes app-dialog-in {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
}
</style>
