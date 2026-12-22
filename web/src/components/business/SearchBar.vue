<template>
  <form class="search-bar" role="search" @submit.prevent="onSubmit">
    <label class="search-bar__label" for="p02-search-input">搜索商品</label>
    <div class="search-bar__row">
      <input
        id="p02-search-input"
        class="search-bar__input"
        type="search"
        autocomplete="off"
        placeholder="搜索锅巴、薯片、坚果…"
        :value="modelValue"
        @input="onInput"
      />
      <button class="search-bar__button" type="submit">搜索</button>
    </div>
    <p v-if="hint" class="search-bar__hint" role="status">{{ hint }}</p>
  </form>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'

/** P-02 搜索框：纯展示组件，输入双向绑定，提交抛关键词给页面。
 * 视觉 token 取自 03-05 §4.2 / §4.4；输入框与按钮均 44px 触控高度。 */
const props = defineProps<{
  modelValue: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string]
  search: [keyword: string]
}>()

const hint = ref('')

watch(
  () => props.modelValue,
  () => { hint.value = '' },
)

function onInput(event: Event): void {
  emit('update:modelValue', (event.target as HTMLInputElement).value)
}

function onSubmit(): void {
  const value = props.modelValue.trim()
  if (!value) {
    hint.value = '请输入商品关键词'
    return
  }
  hint.value = ''
  emit('search', value)
}
</script>

<style scoped lang="scss">
.search-bar {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 16px;
}
.search-bar__label {
  font-size: 12px;
  line-height: 1.5;
  color: #6b7280;
}
.search-bar__row {
  display: flex;
  gap: 8px;
}
.search-bar__input {
  flex: 1 1 auto;
  min-width: 0;
  height: 44px;
  padding: 0 12px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  background: #fff;
  color: #1f2329;
  font-size: 14px;
}
.search-bar__button {
  flex: 0 0 auto;
  min-width: 72px;
  height: 44px;
  border: 0;
  border-radius: 8px;
  background: #e8552d;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.search-bar__button:hover {
  background: #c8431f;
}
.search-bar__hint {
  margin: 0;
  font-size: 12px;
  color: #d93026;
}
</style>
