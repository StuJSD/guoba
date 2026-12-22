<template>
  <nav class="category-nav" aria-label="商品分类">
    <ul class="category-nav__list">
      <li v-for="category in categories" :key="category.categoryId" class="category-nav__item">
        <button type="button" class="category-nav__button" @click="emit('select', category.categoryId)">
          {{ category.name }}
        </button>
        <ul v-if="category.children?.length" class="category-nav__sublist">
          <li v-for="child in category.children" :key="child.categoryId" class="category-nav__subitem">
            <button type="button" class="category-nav__subbutton" @click="emit('select', child.categoryId)">
              {{ child.name }}
            </button>
          </li>
        </ul>
      </li>
    </ul>
  </nav>
</template>

<script setup lang="ts">
import type { HomeCategoryNode } from '@/types'

/** P-01 一级/二级分类入口：纯展示组件，点击任意分类抛 categoryId 给页面。 */
defineProps<{
  categories: HomeCategoryNode[]
}>()

const emit = defineEmits<{
  select: [categoryId: string]
}>()
</script>

<style scoped lang="scss">
.category-nav {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.category-nav__list,
.category-nav__sublist {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.category-nav__item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.category-nav__button,
.category-nav__subbutton {
  min-height: 44px; /* 触控目标至少 44x44px */
  padding: 0 16px;
  border: 1px solid #e5e6eb; /* --color-border */
  border-radius: 8px;
  background: #fff; /* --color-surface */
  color: #1f2329; /* --color-text */
  font-size: 14px;
  cursor: pointer;
}
.category-nav__subbutton {
  font-size: 12px;
  color: #6b7280; /* --color-text-secondary */
}
.category-nav__button:hover,
.category-nav__subbutton:hover {
  border-color: #e8552d;
  color: #e8552d;
}
</style>
