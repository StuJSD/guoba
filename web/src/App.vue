<script setup lang="ts">
import { useRoute } from 'vue-router'
import GlobalLoading from '@/components/common/GlobalLoading.vue'
import GlobalToast from '@/components/common/GlobalToast.vue'
import TabBar from '@/components/common/TabBar.vue'

const route = useRoute()
</script>

<template>
  <GlobalToast />
  <GlobalLoading />
  <RouterView />
  <TabBar v-if="route.meta.tabBar === true" />
</template>

<style lang="scss">
/* 全局样式由 main.ts 引入 styles/index.scss */
</style>
