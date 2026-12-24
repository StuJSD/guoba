<template>
  <aside class="tb-dock" aria-label="快捷工具">
    <button
      v-for="item in dockItems"
      :key="item.label"
      type="button"
      class="tb-dock__item"
      @click="go(item.name)"
    >
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
        <path :d="item.path" />
      </svg>
      <span>{{ item.label }}</span>
    </button>
  </aside>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
const dockItems = [
  { label: '首页', name: 'P-01', path: 'M3 11 12 4l9 7v9h-6v-6H9v6H3v-9Z' },
  { label: '购物车', name: 'P-04', path: 'M3 5h2l2.2 10h10.4L20 8H6M9 20h.01M17 20h.01' },
  { label: '收藏夹', name: 'P-09', path: 'm12 3 2.8 5.7 6.2.9-4.5 4.4 1.1 6.2L12 17.3 6.4 20.2l1.1-6.2L3 9.6l6.2-.9L12 3Z' },
  { label: '我的淘宝', name: 'P-08', path: 'M4 7h16v13H4V7ZM9 7V5a3 3 0 0 1 6 0v2M9 13h6' },
  { label: '消息', name: 'P-09', path: 'M4 5h16v11H9l-5 4V5Z' },
  { label: '反馈', name: 'P-05', path: 'M4 4h16v12H9l-5 4V4ZM8 9h8M8 12h5' },
] as const

type RouteName = 'P-01' | 'P-04' | 'P-05' | 'P-08' | 'P-09'

function go(name: RouteName): void {
  void router.push({ name })
}
</script>

<style scoped lang="scss">
.tb-dock {
  position: fixed;
  top: 150px;
  right: 0;
  z-index: 40;
  display: flex;
  flex-direction: column;
  width: 46px;
  padding: 6px 0;
  border-radius: 10px 0 0 10px;
  background: #fff;
  box-shadow: -2px 4px 16px rgba(0, 0, 0, 0.08);

  &__item {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 3px;
    height: 56px;
    padding: 0;
    border: 0;
    background: transparent;
    color: #6b7280;
    font-size: 10px;
    cursor: pointer;

    svg {
      width: 19px;
      height: 19px;
    }

    &:hover {
      color: #e8552d;
      background: #fff5f1;
    }
  }
}

@media (max-width: 900px) {
  .tb-dock {
    display: none;
  }
}
</style>
