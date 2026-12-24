<template>
  <div class="qty-stepper" role="group" aria-label="数量">
    <button
      type="button"
      class="qty-stepper__button"
      aria-label="减少数量"
      :disabled="modelValue <= min"
      @click="decrease"
    >
      −
    </button>
    <span class="qty-stepper__value" aria-live="polite">{{ modelValue }}</span>
    <button
      type="button"
      class="qty-stepper__button"
      aria-label="增加数量"
      :disabled="modelValue >= max"
      @click="increase"
    >
      +
    </button>
  </div>
</template>

<script setup lang="ts">
/** P-03 / P-04 数量步进器：纯展示组件，超库存由 max 约束并抛 overLimit 事件。 */
const props = withDefaults(
  defineProps<{
    modelValue: number
    max: number
    min?: number
  }>(),
  { min: 1 },
)

const emit = defineEmits<{
  'update:modelValue': [value: number]
  overLimit: [max: number]
}>()

function decrease(): void {
  if (props.modelValue <= props.min) return
  emit('update:modelValue', props.modelValue - 1)
}

function increase(): void {
  if (props.modelValue >= props.max) {
    emit('overLimit', props.max)
    return
  }
  emit('update:modelValue', props.modelValue + 1)
}
</script>

<style scoped lang="scss">
.qty-stepper {
  display: inline-flex;
  align-items: center;
  border: 1px solid #d9d9d9;
  border-radius: 3px;
  overflow: hidden;
  background: #fff;
}
.qty-stepper__button {
  width: 28px;
  height: 28px;
  border: 0;
  background: #fafafa;
  color: #333;
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
}
.qty-stepper__button:hover:not(:disabled) {
  background: #fff5f1;
  color: #e8552d;
}
.qty-stepper__button:disabled {
  color: #c9cdd4;
  cursor: not-allowed;
}
.qty-stepper__value {
  min-width: 38px;
  height: 28px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-left: 1px solid #e8e8e8;
  border-right: 1px solid #e8e8e8;
  color: #333;
  font-size: 13px;
}
</style>
