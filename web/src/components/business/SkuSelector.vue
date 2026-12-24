<template>
  <div class="sku-selector" role="group" aria-label="颜色分类">
    <p class="sku-selector__title">颜色分类</p>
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
          <span class="sku-selector__thumb">
            <img v-if="sku.imageUrl" :src="sku.imageUrl" :alt="sku.label" />
          </span>
          <span class="sku-selector__label">{{ sku.label }}</span>
          <span v-if="disabledReason(sku)" class="sku-selector__flag">{{ disabledReason(sku) }}</span>
          <i v-if="sku.skuId === props.selectedSkuId" class="sku-selector__tick" aria-hidden="true">✓</i>
        </button>
      </li>
    </ul>
  </div>
</template>

<script setup lang="ts">
/** P-03 颜色分类选择：淘宝风格规格卡片，零库存/下架 SKU 置灰且不可选（US-03）。 */
interface SkuOption {
  skuId: string
  label: string
  price: string
  available: number
  onSale: boolean
  imageUrl?: string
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
  gap: 10px;
}

.sku-selector__title {
  margin: 0;
  color: #999;
  font-size: 12px;
}

.sku-selector__list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.sku-selector__button {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  min-height: 42px;
  padding: 4px 10px 4px 4px;
  border: 1px solid #e8e8e8;
  border-radius: 3px;
  background: #fff;
  color: #333;
  font-size: 12px;
  text-align: left;
  cursor: pointer;
}

.sku-selector__button:hover:not(:disabled) {
  border-color: #ff5000;
}

.sku-selector__button--active {
  border: 2px solid #ff5000;
  background: #fff8f5;
  padding: 3px 9px 3px 3px;
}

.sku-selector__button--disabled {
  border-color: #eee;
  background: #fafafa;
  color: #bbb;
  cursor: not-allowed;
}

.sku-selector__thumb {
  display: inline-flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 2px;
  overflow: hidden;
  background: #f5f5f5;

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.sku-selector__label {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sku-selector__flag {
  margin-left: auto;
  color: #d93026;
  font-size: 11px;
}

.sku-selector__tick {
  position: absolute;
  right: 0;
  bottom: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  background: #ff5000;
  color: #fff;
  font-size: 10px;
  font-style: normal;
}
</style>
