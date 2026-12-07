# guoba（锅巴）

以 `C:\projects\guli\谷粒商城` 为学习参照、从零开发的一套电商学习项目。目标不是复刻教程代码，而是用真实项目的完整流程（立项 → 需求 → 设计 → 开发 → 测试 → 部署）串联学习，全程留下可追溯的 Markdown 文档。

当前阶段：**预研 / M0.5 本地开发基线**（M0.5 服务器层尚未验证，见下方状态）。

## 目录结构

```
guoba/
├── docs/                    # 全部 Markdown 文档（00～30），按类型分 6 个子目录，入口见 docs/README.md
├── services/                # 各微服务，一服务一目录
│   ├── gateway-minimal/     # 已验证的最小 Boot 4.2.0 工程（M0.5 本地层）
│   └── parent-pom-trial/    # 父 POM 分层骨架独立试建验证目录
├── deploy/                  # 容器编排、流水线、环境配置（待 M0.5 服务器层）
├── tests/                   # 接口自动化、压测脚本（待 M0.5 服务器层）
├── .github/workflows/       # CI 流水线（待建）
├── .gitignore
├── CODEOWNERS
└── CHANGELOG.md
```

## 技术基线（已实测，见 `docs/05-质量记录/09`）

| 项 | 版本 | 状态 |
| :--- | :--- | :--- |
| JDK | Temurin 25.0.5.1 LTS | 本机实测通过 |
| Maven | 3.10.2（wrapper 3.3.4） | 本机实测通过 |
| Spring Boot | 4.2.0 | `mvnw clean verify` BUILD SUCCESS、健康端点 UP |
| Node.js | 26.14.0 LTS / npm 11.21.3 | 本机实测通过 |
| Spring Cloud | 待 M2 前实测确定 | 试建用 2026.0.0 仅为验证临时值，**非选型结论** |

## 文档入口

**唯一入口：`docs/README.md`** —— 28 份文档按「类型 × 阶段」二维索引全量登记，从总览页可进入任一文档及大文档的章节。

常用文档：

- `docs/01-规范章程/00-项目章程.md`：范围、角色、里程碑、文档路线图（当前 v1.4）
- `docs/03-设计说明/03-系统架构设计.md`：工程结构与父 POM 分层设计（当前 v0.1）
- `docs/03-设计说明/04-技术选型与ADR决策记录.md`：ADR 与技术选型（当前 v1.5，已拆章节）
- `docs/05-质量记录/09-阶段开发与自测记录.md`：最小工程 + 父 POM 试建真实实测记录（当前 v0.2）
- `docs/01-规范章程/20-代码托管与协作规范.md`：GitHub 单一 monorepo 协作规范（当前 v0.3）
- `docs/01-规范章程/24-角色提示词手册.md`：总裁/助理治理层与角色提示词

## 快速开始

```bash
cd services/gateway-minimal
./mvnw clean verify
java -jar target/gateway-minimal-0.0.1-SNAPSHOT.jar
curl http://localhost:8080/actuator/health
```

> 注意：当前 Bash 会话可能需要显式指定 `JAVA_HOME`，详见 `docs/05-质量记录/09` §2。

## 协作规范

- 唯一代码托管：**GitHub 单一 monorepo**；完全弃用 CNB，Gitee 不再备选（总裁裁决）。
- `main` 为保护分支，只接受 PR；CI（编译 → 单测 → 冒烟 → 镜像构建）全绿方可合并。
- 生产镜像仓库为 k3s 内网 Docker Registry 2（`192.168.1.61:30500`，数据落 2T 盘），按 commit SHA 打标，禁止只依赖 `latest`；云端 GitHub Actions 仅作备份/按需归档。
- 服务器自动部署链路：`deploy/k3s/guoba-local-build.sh`（服务器拉源码 → Maven/JDK 25 编译 → kaniko 打包推内网仓库 → kubectl 重新部署）。
- 密钥走 GitHub Secrets，禁止入库。详见 `docs/01-规范章程/20`。
