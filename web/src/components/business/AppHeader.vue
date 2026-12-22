<template>
  <header class="home-header">
    <div class="home-header__brand">
      <h1 class="home-header__logo">锅巴</h1>
      <p class="home-header__slogan">好味道，逛出来</p>
    </div>
    <form class="home-search" role="search" @submit.prevent="onSubmit">
      <label class="home-search__label" for="home-search-input">搜索商品</label>
      <input
        id="home-search-input"
        v-model="keyword"
        class="home-search__input"
        type="search"
        placeholder="搜索商品"
        autocomplete="off"
        @input="hint = ''"
      />
      <button class="home-search__button" type="submit">搜索</button>
    </form>
    <p v-if="hint" class="home-search__hint" role="status">{{ hint }}</p>
  </header>
</template>

<script setup lang="ts">
import { ref } from 'vue'

/** P-01 顶部导航（品牌区 + 搜索入口）：纯展示组件，搜索提交抛事件给页面。 */
const emit = defineEmits<{
  search: [keyword: string]
}>()

const keyword = ref('')
const hint = ref('')

function onSubmit(): void {
  const value = keyword.value.trim()
  if (!value) {
    hint.value = '请输入商品关键词'
    return
  }
  hint.value = ''
  emit('search', value)
}
</script>

<style scoped lang="scss">
/* 色值取自 03-05 §4.2 token；样式自足，不依赖全局变量。 */
.home-header {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px;
  border-radius: 12px;
  background: #e8552d; /* --color-primary */
  color: #fff;
}
.home-header__brand {
  display: flex;
  flex-direction: column;
}
.home-header__logo {
  margin: 0;
  font-size: 20px;
  line-height: 1.4;
  font-weight: 600;
}
.home-header__slogan {
  margin: 4px 0 0;
  font-size: 12px;
  line-height: 1.5;
  opacity: 0.9;
}
.home-search {
  position: relative;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.home-search__label {
  flex: 0 0 100%;
  font-size: 12px;
  line-height: 1.5;
}
.home-search__input {
  flex: 1 1 180px;
  min-width: 0;
  height: 44px;
  padding: 0 12px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  background: #fff;
  color: #1f2329;
  font-size: 14px;
}
.home-search__button {
  flex: 0 0 auto;
  height: 44px;
  min-width: 64px;
  padding: 0 16px;
  border: 0;
  border-radius: 8px;
  background: #fff;
  color: #c8431f; /* --color-primary-hover */
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.home-search__hint {
  margin: 0;
  font-size: 12px;
  color: #fff;
}
</style>
