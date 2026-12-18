/// <reference types="vite/client" />

/** 03-04 §2：环境文件只注入 VITE_API_BASE（同源 /api）。 */
interface ImportMetaEnv {
  readonly VITE_API_BASE?: string
  /** 本地联调代理目标，可选；未配置时 vite.config.ts 默认 127.0.0.1:30080。 */
  readonly VITE_PROXY_TARGET?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
