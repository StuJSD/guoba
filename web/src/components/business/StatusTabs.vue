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
  gap: 8px;
  margin: 16px 0;
}
.status-tabs__item {
  min-height: 44px;
  padding: 0 16px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  background: #fff;
  color: #6b7280;
  font-size: 14px;
  cursor: pointer;
}
.status-tabs__item:hover {
  color: #e8552d;
  border-color: #e8552d;
}
.status-tabs__item--active {
  background: #e8552d;
  border-color: #e8552d;
  color: #fff;
  font-weight: 600;
}
.status-tabs__item--active:hover {
  color: #fff;
}
</style>
