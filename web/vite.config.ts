import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// 编译器版本由 package.json 中固定的 @dcloudio/* 版本（vue3 dist-tag 快照）
// 与 @dcloudio/uvm 共同锁定；升级须走 uvm 并留存记录。
export default defineConfig({
  plugins: [uni()],
})
