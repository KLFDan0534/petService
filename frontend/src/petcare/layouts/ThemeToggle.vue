<template>
  <IconButton plain :label="dark ? '换成浅色' : '换成深色'" @click="chooseTheme(dark ? 'light' : 'dark')">
    <SunIcon v-if="dark" :size="20" :stroke-width="2.25" />
    <MoonIcon v-else :size="20" :stroke-width="2.25" />
  </IconButton>
</template>

<script setup>
import { computed } from 'vue'
import { MoonIcon, SunIcon } from 'lucide-vue-next'
import { chooseTheme, useTheme } from '../hooks/useTheme'
import IconButton from '../ui/IconButton.vue'

const theme = useTheme()
const dark = computed(() => theme.value === 'dark')
</script>
