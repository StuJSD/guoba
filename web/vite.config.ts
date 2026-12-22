import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

// ADR-0033：纯 Vue + Vite，产物走 Vite 默认 dist/；/api 交同源 Nginx 反代到 Gateway。
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', '')
  const proxyTarget = env.VITE_PROXY_TARGET
  const imgProxyTarget = env.VITE_IMG_PROXY_TARGET
  console.log('proxyTarget:', proxyTarget)
  console.log('imgProxyTarget:', imgProxyTarget)
  return {
    base: '/',
    plugins: [vue()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      proxy: {
        '/api': {
          target: proxyTarget,
          changeOrigin: true,
        },
        '/img': {
          target: imgProxyTarget,
          changeOrigin: true,
        },
      },
    },
    build: {
      outDir: 'dist',
    },
  }
})
