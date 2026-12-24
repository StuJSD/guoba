<template>
  <TbTopBar v-if="!isHome" :variant="route.name === 'P-05' ? 'login' : 'default'" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import TbTopBar from '@/components/business/TbTopBar.vue'

/** 非首页统一淘宝风格顶部工具条；首页自带完整顶栏，不重复渲染。 */
const route = useRoute()
const isHome = computed(() => route.name === 'P-01')
</script>
