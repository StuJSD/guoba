<template>
  <nav class="status-tabs" aria-label="订单状态筛选">
    <button
      v-for="tab in tabs"
      :key="tab.value"
      type="button"
      class="status-tabs__item"
      :class="{ 'status-tabs__item--active': tab.value === active }"
      :aria-current="tab.value === active ? 'true' : undefined"
      @click="emit('change', tab.value)"
    >
      {{ tab.label }}
    </button>
  </nav>
</template>

<script setup lang="ts">
/** 订单列表状态筛选 tabs：纯展示组件，切换抛事件给页面（03-05 §6.1）。 */
defineProps<{
  tabs: Array<{ value: string; label: string }>
  active: string
}>()

const emit = defineEmits<{
  change: [value: string]
}>()
</script>

<style scoped lang="scss">
.status-tabs {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 24px;
}
.status-tabs__item {
  position: relative;
  min-height: 44px;
  padding: 0 2px;
  border: 0;
  background: transparent;
  color: #333;
  font-size: 14px;
  cursor: pointer;
}
.status-tabs__item:hover {
  color: #ff5000;
}
.status-tabs__item--active {
  color: #ff5000;
  font-weight: 700;
}
.status-tabs__item--active::after {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  height: 2px;
  background: #ff5000;
  content: '';
}
</style>
