<script lang="ts">
import { defineComponent } from 'vue'

export default defineComponent({
  onLaunch() {
    // 占位：会话恢复 / 全局初始化（本轮不做业务实现）
  },
  onShow() {},
  onHide() {},
})
</script>

<template>
  <!-- GlobalToast / GlobalLoading 全局挂载点占位（本轮不做视觉实现） -->
  <slot />
</template>

<style lang="scss">
/* 全局样式由 main.ts 引入 styles/index.scss */
</style>
