<template>
  <div class="empty-state" role="status">
    <span class="empty-state__icon" aria-hidden="true">○</span>
    <p class="empty-state__title">{{ title }}</p>
    <p v-if="description" class="empty-state__desc">{{ description }}</p>
    <button v-if="actionText" type="button" class="empty-state__action" @click="emit('action')">
      {{ actionText }}
    </button>
  </div>
</template>

<script setup lang="ts">
/** 通用空态：居中提示 + 主行动按钮（03-05 §5.2）。 */
withDefaults(
  defineProps<{
    title: string
    description?: string
    actionText?: string
  }>(),
  { description: '', actionText: '' },
)

const emit = defineEmits<{
  action: []
}>()
</script>

<style scoped lang="scss">
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 48px 16px;
  border: 1px solid #eee;
  border-radius: 4px;
  background: #fff;
}
.empty-state__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: #fff5f1;
  color: #ff5000;
  font-size: 26px;
}
.empty-state__title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #333;
}
.empty-state__desc {
  margin: 0;
  font-size: 12px;
  line-height: 1.5;
  color: #999;
  text-align: center;
}
.empty-state__action {
  min-height: 36px;
  margin-top: 8px;
  padding: 0 24px;
  border: 0;
  border-radius: 18px;
  background: linear-gradient(90deg, #ff9000, #ff5000);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
}
.empty-state__action:hover {
  background: linear-gradient(90deg, #ff8000, #e84326);
}
</style>
