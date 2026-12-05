# guoba（锅巴）CI/CD 与发布方案

| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 14 |
| 文档类型 | 运维 / CI-CD 与发布方案 |
| 负责角色 | 运维工程师 |
| 版本 | v0.2（草稿） |
| 日期 | 2026-12-05 |
| 状态 | 草稿（总裁裁决已同步） |

> 依据章程 6（M0.5 先出骨架、M9 补全）、5.2（测试拥有质量否决权）与总裁 2026-12-05 裁决：**代码托管只保留 GitHub 单一 monorepo**（原 CNB 主仓库 / GitHub 镜像 / Gitee 备选全部作废），CI 用 GitHub Actions，镜像推 `ghcr.io`；部署目标为 PVE 上的 3 节点 k3s 集群，清单在 `deploy/k3s/`。本地/服务器环境前置条件见 `08-环境搭建手册.md`，拓扑见 `26-开发测试服务器部署方案评估.md`。**PVE 未安装，所有验证项待执行/规划中，无实测通过结果。**

---

## 1. 目标与范围

| 项 | 结论 |
| :--- | :--- |
| 主线 | **GitHub 单一 monorepo** 运行完整流水线（GitHub Actions）；**完全弃用 CNB**，不设镜像仓库、不设 Gitee 备选 |
| 仓库结构 | monorepo：`docs/`、`services/`、`deploy/`、`tests/` 同仓（章程 7.4） |
| 镜像仓库 | **ghcr.io**：`ghcr.io/<owner>/guoba/<service>:sha-<短SHA>`，不可变；`latest` 仅作开发别名，部署一律固定 SHA |
| 最小闭环 | 一次 push → checkout → 编译 → 单元测试 → 接口冒烟 → 镜像构建推送 → 更新 k3s 清单 SHA → 集群内 GitOps 同步 → 部署后冒烟 |
| 部署目标 | PVE 上 3 台 k3s VM（1 控 2 工），`kubectl get nodes` 3 Ready 为门禁；有状态中间件在 k3s 外 |
| 门禁 | 任一阶段失败即整条流水线失败，禁止合并与发布；PR 门禁必须全绿；测试工程师拥有一票否决权 |
| Secrets | 平台 Secrets（GitHub Actions Secrets）→ K8s `imagePullSecrets` 与运行期 Secret；清单只引用 secret 名，禁止明文入库 |
| 版本口径 | 安装时取最新稳定版本，不锁定补丁号（D-07）；示例配置基线按 `docs/04` v1.0（Java 25 LTS / MySQL 8.4 LTS / Redis 8.12 / Nacos 3.3.x / ES 9.5.x / RabbitMQ 4.4.x） |
| 当前定位 | M0.5 骨架版：先打通 dev 环境闭环；test/prod 审批与监控在 M9 补全 |

---

## 2. 流水线阶段定义

| # | 阶段 | 输入 | 动作 | 产物 | 失败处理 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | checkout | GitHub push / PR / tag、分支或 tag | `actions/checkout` 拉取完整历史，`git rev-parse --short HEAD` 取短 SHA | 源码工作区、`CI_SHORT_SHA` | 中止流水线；通知提交人；不部署、不合并 |
| 2 | 编译 | 源码、`pom.xml`、Maven 缓存 | `./mvnw -B -ntp clean package -DskipTests`（缓存 `~/.m2`） | 各服务 jar / 依赖清单 | 中止；保留编译日志；PR 标记失败检查 |
| 3 | 单元测试 | 编译产物、测试源码 | `./mvnw -B -ntp test`，覆盖率报告上传 | Surefire/JaCoCo 报告 | 中止；测试工程师在 `19` 登记缺陷；不得合并 |
| 4 | 接口冒烟 | 单测产物、`tests/smoke/` | 起依赖容器（MySQL 8.4/Redis 8.12/Nacos 3.3/ES 9.5/RabbitMQ 4.4），起最小服务，执行冒烟脚本 | 冒烟报告、失败请求日志 | 中止；归档日志与容器状态；不进入部署 |
| 5 | 镜像构建 | 服务 jar、根目录 Dockerfile | 逐服务 `docker build`，按短 SHA 打标并推送 **ghcr.io** | `ghcr.io/<owner>/guoba/<service>:sha-<短SHA>` | 中止；清理本次半成品标签；不进入部署 |
| 6 | 部署 dev（k3s 清单） | 阶段 5 镜像、`deploy/k3s/` 清单与 Secrets | 把 `deploy/k3s/` 中 Deployment/Service 的 `image` 字段更新为 `sha-<短SHA>` 推回 main；集群内 Argo CD 拉取并同步（见第 4 节） | dev 运行环境、部署记录（SHA/时间/执行人） | 自动回滚到上一成功 SHA（第 7 节）；告警 |
| 7 | 部署后冒烟 | dev 服务健康端点、`tests/smoke/post-deploy` | **`kubectl get nodes` 3 Ready** + gateway Pod Ready + `curl -fsS http://gateway.guoba.test/actuator/health` + 核心接口校验 | 3 节点门禁记录、部署后冒烟报告 | 触发回滚并重新冒烟；仍失败则冻结 dev 并通知 |

**阶段约束**

- 阶段 1～5 在 PR 与 push 上均执行；阶段 6～7 仅在目标分支（M0.5 为 `main`）PR 合并通过后执行。
- 阶段 3、4 的报告是合并准入证据；**PR 门禁必须全绿**，没有报告的 PR 视为门禁未通过。
- 所有产物（日志、报告、镜像标签、清单 SHA）必须能反查到 `CI_SHORT_SHA`，保证可追溯。
- 部署不再使用 `docker compose -p guoba-dev up -d`；服务器统一由 `deploy/k3s/` 清单驱动，清单目录含 Deployment / Service / Ingress 三类，镜像字段由 SHA 唯一确定。
- M0.5 入口由 Nginx LXC + Gateway NodePort 30080 承担（k3s 安装时禁用 Traefik/ServiceLB）；`deploy/k3s/ingress/` 的 Ingress 清单先预留不启用，与 `26` §5.3 一致，test/prod 阶段再评估启用。

---

## 3. 流水线示例：GitHub Actions（唯一平台）

> 示例中的 owner / 账号按实际替换；YAML 语法以 GitHub Actions 当前官方文档为准，改动前先在 `dev` 分支试跑。Java 基线为 25（04 v1.0）；实际安装取最新稳定版本（D-07）。

### 3.1 `.github/workflows/ci.yml`

```yaml
name: guoba-ci

on:
  push:
    branches: [main]
    tags: ["v*"]
  pull_request:
    branches: [main]
  workflow_dispatch:

concurrency:
  group: guoba-${{ github.ref }}
  cancel-in-progress: true

env:
  IMAGE_REGISTRY: ghcr.io/<owner>/guoba

jobs:
  pipeline:
    name: checkout → 编译 → 单测 → 冒烟 → 镜像
    runs-on: ubuntu-latest
    steps:
      - name: checkout
        uses: actions/checkout@v4
      - name: setup JDK 25 LTS
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "25"
          cache: maven
      - name: 编译
        run: ./mvnw -B -ntp clean package -DskipTests
      - name: 单元测试
        run: ./mvnw -B -ntp test
      - name: 接口冒烟
        run: |
          docker compose --env-file deploy/.env -p guoba-ci -f deploy/docker-compose.yml up -d
          bash tests/smoke/wait-ready.sh
          bash tests/smoke/run.sh
      - name: 登录 ghcr.io
        if: github.event_name == 'push'
        uses: docker/login-action@v3
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}
      - name: 镜像构建并推送（按 SHA）
        if: github.event_name == 'push'
        env:
          CI_SHORT_SHA: ${{ github.sha }}
        run: bash deploy/ci/build-images.sh "${CI_SHORT_SHA:0:8}"
      - name: 上传测试报告
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: test-reports-${{ github.sha }}
          path: "**/target/surefire-reports/**"

  update-manifest:
    needs: pipeline
    if: github.ref == 'refs/heads/main' && github.event_name == 'push'
    runs-on: ubuntu-latest
    permissions:
      contents: write
    steps:
      - name: checkout
        uses: actions/checkout@v4
      - name: 更新 k3s 清单镜像 tag 为 sha-<短SHA>
        env:
          CI_SHORT_SHA: ${{ github.sha }}
        run: bash deploy/ci/update-manifest.sh "${CI_SHORT_SHA:0:8}"   # 只改 image 字段的 sha tag
      - name: 提交清单变更（供集群内 GitOps 拉取）
        run: |
          git config user.name "guoba-ci"
          git config user.email "ci@guoba.test"
          git commit -am "chore: deploy sha-${CI_SHORT_SHA:0:8}" || echo "no change"
          git push
```

> 集群内的 Argo CD 负责把 `deploy/k3s/` 清单同步到 k3s 并完成部署后冒烟（第 4、7 节）；GitHub Actions 不主动连入内网服务器。

### 3.2 本地 / CI 与服务器职责对齐

| 能力 | GitHub Actions（公网 Runner） | 服务器（内网 PVE / k3s） |
| :--- | :--- | :--- |
| PR 门禁 | 完整执行阶段 1～5，PR 状态必须全绿 | 不参与 |
| push main | 阶段 1～5 + 推送 ghcr.io 镜像 + 更新清单 SHA | Argo CD 拉取清单并同步（阶段 6～7） |
| 代码托管 | 唯一源：GitHub 单一 monorepo（无镜像仓库） | 只读拉取，禁止在服务器直接改代码 |
| 镜像链路 | 构建并推 `ghcr.io/<owner>/guoba/<service>:sha-<短SHA>` | 用 `imagePullSecrets` 拉取同一 SHA 标签，不重复构建 |
| tag 发布 | `v0.x.0` 触发同样的校验并更新 `CHANGELOG.md` | 按清单 SHA 部署，tag 仅作发布标记 |

---

## 4. 部署触发链路评估（运维 + 架构联合结论）

### 4.1 背景与约束

GitHub Actions Runner 在公网；目标服务器是**内网单网卡**的 PVE 宿主机（R7 4800H / 32G，管理段 `10.10.0.0/24`，无公网 IP、无 VPN）。因此 **GitHub Actions 无法主动连入这台服务器**，也不能从云端直连 k3s API。编译在公网 Runner / 总裁本机完成，部署必须换成"服务器侧主动拉取"或"打通入站通道"两类之一。此项技术选型由运维与架构师联合评估确定，不设平台层级偏好。

### 4.2 方案 A：Argo CD 拉取式 GitOps（推荐）

- 在 k3s 集群内部署 Argo CD，配置**只读 Git 凭据**（仅能读 monorepo / GitOps 目录），定时轮询 `deploy/k3s/` 清单；`image.tag` 变为 `sha-<短SHA>` 即自动同步到集群。
- 部署后由 PostSync Job 执行 `kubectl get nodes` 3 Ready + `curl -fsS http://gateway.guoba.test/actuator/health` 冒烟（阶段 7）。
- **无需公网入站**：服务器不开放任何端口给 GitHub，单网卡现状不变。
- 凭据是**集群内只读**、可随时轮换，泄露影响面小；镜像拉取凭据另用 K8s `imagePullSecrets`（第 6 节）。
- 成本：复用现有网络，无 VPN / 公网 IP / 证书 / 防火墙改造成本；代价是集群内多跑 Argo CD（约 1.5GB 内存，已计入 `26` §2.2 资源账）与一次 GitOps 清单更新提交。

### 4.3 方案 B：CI 推送式（备选）

- 由 GitHub Actions 直接 SSH/kubectl 连入内网 k3s 并 `kubectl apply`；或用 Webhook 从服务器侧触发。
- **必须打通入站**：VPN 或公网入站端口 + 防火墙/NAT + 密钥管理 + TLS 证书，运维与安全成本显著上升。
- 云端持有服务器写权限凭据，一旦泄露可直接改生产集群，攻击面比只读 Git 凭据大得多。
- 与"单网卡、不承诺物理隔离"的限制叠加，安全评审负担重。

### 4.4 联合结论

**采用方案 A（Argo CD 拉取式 GitOps）作为 M0.5 落地方式**：理由是与现有网络条件冲突最小、无需公网入站、凭据只读且可轮换、总体成本最低，且资源账已预留 Argo CD 份额。方案 B 作为**备选**，仅在 Argo CD 无法在 k3s 内部署、或网络策略发生变化时启用，启用前须补充 VPN/入站通道的安全评审。

> 该结论已与架构师联合确认，并与 `docs/04` v1.2 的 ADR-0024（触发机制：Argo CD 拉取式 GitOps）完全一致；`04` v1.1 亦已把 R-05、ADR-0006、§3.1、§6.1 的 CNB 旧口径清除为 GitHub 单一 monorepo + Actions + ghcr.io。本结论为运维与架构师联合技术评估，非待裁决项；后续若 `04` 有 ADR 修订，以 `04` 为准并同步回写本节与第 2、3 节。

---

## 5. 环境区分：配置来源、审批与触发

| 环境 | 配置来源 | 密钥来源 | 触发方式 | 审批 | 部署范围 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| dev | `deploy/k3s/`、`deploy/config/dev/` | GitHub Actions Secrets → K8s Secret / `imagePullSecrets`（`DEV_*`） | push 到 `main` 更新清单 SHA → Argo CD 同步 | 无（M0.5 阶段） | gateway 单服务 → 全服务逐步放开 |
| test | `deploy/k3s/overlays/test/`、`deploy/config/test/` | 平台 Secrets（`TEST_*`） | 手动 `workflow_dispatch` 或 tag `test-*` 更新清单 SHA | 测试工程师在 `10`/`19` 确认提测准出后批准 | 执行完整回归 + 接口自动化 |
| prod | `deploy/k3s/overlays/prod/`、`deploy/config/prod/` | 平台 Secrets（`PROD_*`），定期轮换 | tag `v0.x.0` + 手动确认更新清单 SHA | 测试报告通过、性能达标、回滚方案验证；单人项目由本人留评审记录 | 灰度 → 全量（M9 补全） |

**规则**

1. 配置按环境物理分离（不同 namespace / overlay），禁止用同一份配置改参数切环境；镜像产物跨环境保持一致，只换配置与 Secret 引用。
2. test/prod 使用 GitHub `environment` 保护规则指定审批人，未审批不得运行部署 job。
3. dev 可重建数据，test 使用脱敏数据，prod 变更必须先备份并导出到总裁本机。
4. 部署记录统一写入 `deploy/ci/record-deploy.sh` 产物：SHA、环境、时间、执行人、冒烟结果。
5. 3 节点门禁：各环境部署后均执行 `kubectl get nodes`（3 Ready）与冒烟，失败即回滚（第 7 节）。

---

## 6. 密钥管理

| 项 | 约定 |
| :--- | :--- |
| 存放位置 | DB 口令、Redis 密码、Nacos Token、ghcr.io 拉取凭据、GitHub Token 一律放 GitHub Actions Secrets / 平台 Secrets |
| 落位方式 | 平台 Secrets 生成 K8s `imagePullSecrets`（ghcr.io 拉取）与运行期 K8s Secret（DB 口令、Nacos Token 等）；**清单只引用 secret 名，不写明文** |
| 禁止入库 | 仓库中不得出现任何真实口令、Token、私钥、base64 凭据；历史误提交须立即轮换凭据 |
| 本地约定 | 提供 `deploy/.env.example`，只含变量名与占位符；真实 `.env` 加入 `.gitignore` |
| 注入方式 | CI 通过 `env:` / `secrets.` 注入；容器通过 `secretKeyRef` / `imagePullSecrets` 引用，禁止写进 Dockerfile 的 `ENV` 或清单明文 |
| 日志 | 禁止 `echo` 密钥；流水线日志与测试报告中脱敏 |
| 轮换 | prod 密钥至少每季度轮换一次；人员或设备变更后立即轮换；`imagePullSecrets` 轮换后需重新同步清单 |
| 校验 | 在流水线中加入密钥扫描步骤（如 `gitleaks`），命中即失败 |

`.env.example` 约定示例（**仅变量名与占位符**）：

```ini
MYSQL_ROOT_PASSWORD=change_me
REDIS_PASSWORD=change_me
NACOS_DB_PASSWORD=change_me
NACOS_AUTH_TOKEN=base64_secret_here
RABBITMQ_PASSWORD=change_me
GHCR_USER=your_account
GHCR_TOKEN=your_token
```

> 对应 K8s 侧：`imagePullSecrets: - name: ghcr-pull`（凭据由平台 Secrets 注入）；运行期 Secret 以 `secretKeyRef` 引用（如 `NACOS_AUTH_TOKEN`、`MYSQL_ROOT_PASSWORD`）。清单中**不得**出现上述值本身。

---

## 7. 镜像策略与回滚

### 7.1 打标规则

| 标签 | 示例 | 用途 | 是否可变 |
| :--- | :--- | :--- | :--- |
| 主标签 | `ghcr.io/<owner>/guoba/gateway:sha-a1b2c3d4` | 部署与回滚唯一依据 | 不可变，禁止覆盖 |
| 辅助标签 | `ghcr.io/<owner>/guoba/gateway:sha-a1b2c3d4-build.17` | 关联构建号，便于定位 | 不可变 |
| 别名 | `ghcr.io/<owner>/guoba/gateway:latest` | 本地开发拉取便利 | 可变，仅 local 允许；部署时不用 |

**禁止**：`deploy/k3s/` 清单写 `image: .../gateway:latest`；覆盖已有 SHA 标签；用 `v0.x.0` 代替 SHA 做部署定位（tag 可移动，仅作发布标记）。

### 7.2 回滚到上一个成功 SHA（dev）

| 步骤 | 操作 | 判定 |
| :--- | :--- | :--- |
| 1 | 从最近一次成功部署记录取 `PREV_SHA`（`deploy/ci/deploy-log` 或 GitHub 部署历史） | 记录存在且对应镜像仍在 ghcr.io |
| 2 | 把 `deploy/k3s/` 清单的 `image` 字段改回 `sha-$PREV_SHA` 并推回 main（或直接 `kubectl rollout undo deployment/<svc>`） | 清单与记录一致 |
| 3 | Argo CD 重新同步；或执行 `kubectl apply -f deploy/k3s/` | 相关 Pod 全部 Ready |
| 4 | 跑**同一套**部署后冒烟：`kubectl get nodes` 3 Ready + `curl -fsS http://gateway.guoba.test/actuator/health` + 核心接口校验 | 冒烟通过 |
| 5 | `bash deploy/ci/record-deploy.sh "sha-$PREV_SHA" rollback` 并在 `19` 登记事件 | 记录含 SHA/时间/执行人，可追溯 |

> 自动回滚：阶段 7 冒烟失败时由 `deploy/ci/rollback.sh` 执行第 1～4 步；若回滚也失败，冻结环境并通知，不允许"先放着不管"。test/prod 回滚同理，但需审批后执行并保留回滚前后快照。

---

## 8. 与质量门禁的关系

依据章程 5.2：测试工程师拥有质量否决权，门禁不通过不得合并、不得进入下一阶段、不得发布。

| 门禁点 | 强制检查 | 否决条件 | 证据文档 |
| :--- | :--- | :--- | :--- |
| 合并前（PR） | GitHub Actions 阶段 1～5 **全绿**、逐行 review 有评论 | 编译/单测/冒烟任一失败，或未逐行 review | `19`、`09` |
| 提测准入 | 开发自测通过、接口文档更新、变更说明完整 | 自测报告缺失或接口文档未同步 | `09`、`06` |
| 测试准出 | 用例执行率 100%、无阻断级缺陷、遗留缺陷有分级与责任人 | 任一不满足 | `10`、`19` |
| 上线准入 | 回归通过、性能达标、回滚方案已验证 | 缺性能报告或回滚未演练 | `18`、`11`、本文档第 7 节 |
| 3 节点门禁 | 部署后 `kubectl get nodes` 3 Ready + 冒烟成功 | 节点不足 3 Ready 或冒烟失败即回滚 | `08` 验收第 4/11 项、`19` |
| 发布后 | 部署后冒烟 + 监控观察（M9 补全） | 冒烟失败且回滚未成功 | `11`、`19` |

**落地方式**

1. 分支保护：GitHub 将 `main` 设为保护分支，要求上述 CI 状态检查全绿才允许合并（原 CNB/GitHub 双平台规则作废）。
2. 流水线失败时 PR 状态为红，测试工程师在 `19` 登记缺陷编号，缺陷关闭后才能重跑。
3. 质量数据化：每阶段记录通过率、缺陷密度、遗留风险；不用"感觉还行"判断。
4. 自动化优先：单元测试与接口冒烟必须进 CI，不接受"本地手工点过"作为通过依据。
5. 测试工程师对 M0.5 验收的"冒烟自动通过"与"回滚可行"两项保留一票否决权（`08` §1 第 11、12 项）。

---

## 9. 变更记录

| 版本 | 日期 | 变更人（角色） | 变更内容 |
| :--- | :--- | :--- | :--- |
| v0.1 | 2026-12-05 | 运维工程师 | 创建骨架；定义 7 阶段流水线、CNB/GitHub 双平台示例与职责对齐、dev/test/prod 环境规则、Secrets 管理、SHA 镜像与回滚步骤、质量门禁映射 |
| v0.2 | 2026-12-05 | 运维工程师 | 按总裁裁决与联合评估同步：代码托管改 GitHub 单一 monorepo、弃用 CNB/Gitee，镜像仓库改 ghcr.io，触发器改 GitHub Actions；部署由 `docker compose -p guoba-dev up -d` 改为 `deploy/k3s/` 清单（Deployment/Service/Ingress），镜像字段由 SHA 唯一确定；新增第 4 节部署触发链路联合评估（推荐 Argo CD 拉取式 GitOps，CI 推送式作备选）；Secrets 落位到 `imagePullSecrets`/K8s Secret，清单只引用 secret 名；回滚改为上一成功 SHA 清单重新 apply 或 `kubectl rollout undo` + 同一套冒烟并记录 SHA/时间/执行人；部署后门禁加 `kubectl get nodes` 3 Ready 与冒烟，保留测试工程师否决权；版本基线对齐 04 v1.0（Java 25 / MySQL 8.4 等），安装取最新稳定版本（D-07） |
