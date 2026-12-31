<template>
  <router-link
    to="/dashboard"
    aria-label="返回栖屿宠护首页"
    class="flex items-center gap-2 whitespace-nowrap text-ink transition-colors duration-150 ease-out hover:text-action"
  >
    <img
      :src="LOGO_SRC"
      alt=""
      class="size-7 shrink-0 object-contain"
    >
    <span class="font-cute text-section">栖屿宠护</span>
    <span v-if="note" class="ml-2 font-sans text-note font-bold text-ink-2">{{ note }}</span>
  </router-link>
</template>

<script setup>
// 用变量绑定而不是静态 src：静态资源路径会被 vite 资源插件在 vitest 里改写成 file:///logo.svg 而报错
// logo 为矢量 SVG（透明底，画布紧贴笔画），size-7 时图形高约 23px，与 24px 名称文字同高
const LOGO_SRC = '/logo.svg'

defineProps({
  note: { type: String, default: '' },
})
</script>
