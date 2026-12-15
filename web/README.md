# guoba-web（前台 H5 骨架）

uni-app（Vue 3 + Vite）+ TypeScript + Pinia + SCSS 骨架，一期只输出 H5。

## Node 版本

必须使用 Node.js **26.14.0**（npm 11.21.3）。默认 PATH 中的 Node 版本不适用，执行前先置顶该目录：

```bash
export PATH="/c/Users/pc/.workbuddy/binaries/node/versions/26.14.0:$PATH"
node -v   # v26.14.0
```

编译器版本由 `package.json` 固定的 `@dcloudio/*` 版本与 `@dcloudio/uvm` 锁定，升级须走 `npm run uvm` 并记录。

## 启动与构建

```bash
npm install
npm run dev:h5     # 开发服务器
npm run build:h5   # 产出 dist/build/h5
```

## 目录口径

- `src/pages.json`：P-01～P-09 路由与四项 tabBar（路径为 uni-app 相对路径，H5 路由即 `/pages/...`）。
- `src/api/request.ts`：统一请求封装；业务接口只调用 `src/api/*.ts`，路径取自 `03-03` INF-01～INF-15。
- `src/stores/`：user / cart / product / search / order 五个 Pinia store。
- `.env.dev` / `.env.test` / `.env.prod`：仅 `VITE_API_BASE`（同源 `/api`）。
