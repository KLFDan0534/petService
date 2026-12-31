<template>
  <div :class="className">
    <IconButton plain label="打开导航" :aria-expanded="open" @click="open = true">
      <MenuIcon :size="24" :stroke-width="2.25" />
    </IconButton>
    <Dialog :open="open" :title="title" place="left" @close="open = false">
      <nav aria-label="全部导航" class="pb-6 pt-3" @click="onNavClick">
        <slot />
      </nav>
    </Dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { MenuIcon } from 'lucide-vue-next'
import Dialog from '../ui/Dialog.vue'
import IconButton from '../ui/IconButton.vue'

defineProps({
  title: { type: String, default: '去哪儿' },
  className: { type: String, default: '' },
})

const open = ref(false)

function onNavClick(event) {
  if (event.target.closest?.('a, button')) open.value = false
}
</script>
