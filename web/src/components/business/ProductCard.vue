<template>
  <li class="product-card">
    <button type="button" class="product-card__hit" @click="emit('open', item.spuId)">
      <span class="product-card__media">
        <img
          v-if="item.imageUrl && !imageFailed"
          :src="item.imageUrl"
          :alt="item.title"
          class="product-card__image"
          @error="imageFailed = true"
        />
        <span v-else class="product-card__placeholder" aria-hidden="true">锅巴</span>
      </span>
      <span class="product-card__body">
        <span class="product-card__title">{{ item.title }}</span>
        <span class="product-card__price">¥{{ item.displayPrice }}</span>
      </span>
    </button>
  </li>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import type { HomeRecommendItem } from '@/types'

/** P-01 推荐商品卡片：纯展示组件，点击抛 spuId 给页面跳 P-03。 */
const props = defineProps<{
  item: HomeRecommendItem
}>()

const emit = defineEmits<{
  open: [spuId: string]
}>()

/** 图片加载失败（如 dev 环境无 /img 代理）时回退到原 CSS 渐变占位块，避免破版。 */
const imageFailed = ref(false)
watch(
  () => props.item.imageUrl,
  () => { imageFailed.value = false },
)
</script>

<style scoped lang="scss">
.product-card {
  width: 100%;
}
.product-card__hit {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
  min-height: 168px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 12px;
  background: #fff;
  text-align: left;
  cursor: pointer;
}
.product-card__media {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 96px;
  border-radius: 8px;
  overflow: hidden;
  background: #f7f8fa;
}
.product-card__image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.product-card__placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #f7f8fa, #e5e6eb);
  color: #6b7280;
  font-size: 14px;
  font-weight: 600;
}
.product-card__body {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.product-card__title {
  font-size: 14px;
  line-height: 1.5;
  font-weight: 600;
  color: #1f2329;
}
.product-card__price {
  font-size: 20px;
  line-height: 1.2;
  font-weight: 700;
  color: #e8552d;
}
</style>
