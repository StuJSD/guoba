# 变更记录

本项目版本号遵循 `v0.x.0` 语义（见 `docs/01-规范章程/20` 第 7.4 节分支与发布规范）。文档自身的版本变更记录在各自文件内，本文件只记录**仓库级 / 发布级**变更。

## [Unreleased]

- 初始化 monorepo 骨架（`.gitignore`、`README.md`、`CODEOWNERS`、`CHANGELOG.md`）。
- 归档已验证产出：`docs/` 00～29、`services/gateway-minimal`（M0.5 本地层实测通过）、`services/parent-pom-trial`（父 POM 骨架试建验证）。

## v0.1.0（规划中，M0.5 全链路通过后发布）

- 里程碑：最小服务从提交代码到部署完成、冒烟测试自动通过、回滚成功；`kubectl get nodes` 3 Ready。
- 当前状态：本地开发层已通过；服务器层（PVE/k3s 3 节点、中间件、Argo CD GitOps）尚未验证，不提前宣称 M0.5 完成。
