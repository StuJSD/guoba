# guoba-web（前台 H5）

纯 Vue 3 + Vite + Vue Router + Pinia + TypeScript + SCSS 骨架（ADR-0033），一期只输出 Web H5 静态包。

## Node 版本

必须使用 Node.js **26.14.0**（npm 11.21.3）。默认 PATH 的 Node 不适用，执行任何 npm/npx 命令前先置顶：

```bash
export PATH="/c/Users/pc/.workbuddy/binaries/node/versions/26.14.0:$PATH"
node -v   # v26.14.0
```

## 起停、构建与审计

```bash
npm ci                # 按 package-lock.json 精确安装
npm run dev           # 开发服务器（/api 代理到 VITE_PROXY_TARGET，默认 127.0.0.1:8080，见 .env.development）
npm run build         # vue-tsc --noEmit && vite build，产物 dist/
npm run preview       # 预览 dist/
npm audit --audit-level=info   # 全量审计（含 devDependencies），须 found 0 vulnerabilities
npx vue-tsc --noEmit            # 独立类型检查
```

停止开发服务器：在启动终端按 `Ctrl+C`。

## 目录口径

- `src/router/`：P-01～P-09 九条 History 路由（带前导 `/`）；P-06/P-08/P-09 登录守卫，P-05 豁免；tabBar 四项由 `src/components/common/TabBar.vue` 表达。
- `src/api/request.ts`：原生 fetch 统一封装；注入 `X-Client-Type` / `X-App-Version` / `Authorization` / `X-Trace-Id` / `X-Idempotency-Key`；`X-Seller-Id` 由网关注入，客户端不传；401/40101 清会话并 `router.replace` 到 P-05（模块级防重入）。
- `src/api/*.ts`：接口路径取自 `03-03` INF-01～INF-15，不手写未定稿字段。
- `src/stores/`：user / cart / product / search / order 五个 Pinia store，职责边界见 `03-04` §6.2。
- `.env.development` / `.env.test` / `.env.production`：按 Vite 默认 mode 命名（`dev` → `development`、`build` → `production`；`test` 需 `--mode test`）。三者均注入 `VITE_API_BASE=/api`（同源），`.env.development` 另配 `VITE_PROXY_TARGET=http://127.0.0.1:8080` 供本地 `/api` 代理；Token 不落仓库。
- 构建产物为 Vite 默认 `dist/`，部署需 Nginx `try_files` fallback 与 `/api/**` 反代。
