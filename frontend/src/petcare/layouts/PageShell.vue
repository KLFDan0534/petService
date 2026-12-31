<template>
  <div :data-theme="theme" class="min-h-screen bg-page font-sans text-body text-ink antialiased">
    <slot />
  </div>
</template>

<script setup>
import { useTheme } from '../hooks/useTheme'

const theme = useTheme()
</script>
