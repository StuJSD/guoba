<template>
  <div class="sku-selector" role="group" aria-label="规格选择">
    <p class="sku-selector__title">选择规格</p>
    <ul class="sku-selector__list">
      <li v-for="sku in props.skus" :key="sku.skuId">
        <button
          type="button"
          class="sku-selector__button"
          :class="{
            'sku-selector__button--active': sku.skuId === props.selectedSkuId,
            'sku-selector__button--disabled': isDisabled(sku),
          }"
          :disabled="isDisabled(sku)"
          :aria-pressed="sku.skuId === props.selectedSkuId"
          @click="onSelect(sku)"
        >
          <span class="sku-selector__label">{{ sku.label }}</span>
          <span class="sku-selector__price">¥{{ sku.price }}</span>
          <span v-if="disabledReason(sku)" class="sku-selector__flag">{{ disabledReason(sku) }}</span>
        </button>
      </li>
    </ul>
  </div>
</template>

<script setup lang="ts">
/** P-03 规格选择：纯展示组件，零库存/下架 SKU 置灰且不可选（US-03）。 */
interface SkuOption {
  skuId: string
  label: string
  price: string
  available: number
  onSale: boolean
}

const props = defineProps<{
  skus: SkuOption[]
  selectedSkuId: string | null
}>()

const emit = defineEmits<{
  select: [skuId: string]
}>()

function isDisabled(sku: SkuOption): boolean {
  return !sku.onSale || sku.available <= 0
}

function disabledReason(sku: SkuOption): string {
  if (!sku.onSale) return '已下架'
  if (sku.available <= 0) return '售罄'
  return ''
}

function onSelect(sku: SkuOption): void {
  if (isDisabled(sku)) return
  emit('select', sku.skuId)
}
</script>

<style scoped lang="scss">
.sku-selector {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
}
.sku-selector__title {
  margin: 0;
  font-size: 14px;
  line-height: 1.5;
  font-weight: 600;
  color: #1f2329;
}
.sku-selector__list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.sku-selector__button {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 96px;
  min-height: 60px;
  padding: 8px 12px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  background: #fff;
  color: #1f2329;
  font-size: 14px;
  text-align: left;
  cursor: pointer;
}
.sku-selector__button:hover:not(:disabled) {
  border-color: #e8552d;
}
.sku-selector__button--active {
  border-color: #e8552d;
  background: #fff5f1;
}
.sku-selector__button--disabled {
  border-color: #e5e6eb;
  background: #f7f8fa;
  color: #6b7280;
  cursor: not-allowed;
}
.sku-selector__label {
  font-weight: 600;
}
.sku-selector__price {
  font-size: 12px;
  color: #e8552d;
}
.sku-selector__button--disabled .sku-selector__price {
  color: #6b7280;
}
.sku-selector__flag {
  position: absolute;
  top: 4px;
  right: 6px;
  font-size: 12px;
  color: #d93026;
}
</style>
