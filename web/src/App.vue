<template>
  <GlobalToast />
  <GlobalLoading />
  <PageHeader />
  <RouterView />
</template>

<script setup lang="ts">
import GlobalLoading from '@/components/common/GlobalLoading.vue'
import GlobalToast from '@/components/common/GlobalToast.vue'
import PageHeader from '@/components/common/PageHeader.vue'
</script>

<style lang="scss">
/* 全局样式由 main.ts 引入 styles/index.scss */
</style>
