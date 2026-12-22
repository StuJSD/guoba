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
  padding: 32px 16px;
  border: 1px dashed #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.empty-state__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: #f7f8fa;
  color: #6b7280;
  font-size: 24px;
}
.empty-state__title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #1f2329;
}
.empty-state__desc {
  margin: 0;
  font-size: 12px;
  line-height: 1.5;
  color: #6b7280;
  text-align: center;
}
.empty-state__action {
  min-height: 44px;
  margin-top: 4px;
  padding: 0 16px;
  border: 0;
  border-radius: 8px;
  background: #e8552d;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.empty-state__action:hover {
  background: #c8431f;
}
</style>
