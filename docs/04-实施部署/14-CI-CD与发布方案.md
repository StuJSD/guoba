# guoba（锅巴）CI/CD 与发布方案

| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 14 |
| 文档类型 | 运维 / CI-CD 与发布方案 |
| 负责角色 | 运维工程师 |
| 版本 | v0.5（草稿） |
| 日期 | 2026-12-08 |
| 状态 | 草稿（总裁裁决已同步；2026-12-08 B 方案口径） |

> 依据章程 6（M0.5 先出骨架、M9 补全）、5.2（测试拥有质量否决权）与总裁 2026-12-05 裁决：**代码托管只保留 GitHub 单一 monorepo**（原 CNB 主仓库 / GitHub 镜像 / Gitee 备选全部作废），CI 主线为 k3s-server-1 服务器本地编译并推内网 Registry 2（`192.168.1.61:30500`），GitHub Actions 退为备份/按需触发；部署目标为 PVE 上的 3 节点 k3s 集群，清单在 `deploy/k3s/`。本地/服务器环境前置条件见 `08-环境搭建手册.md`，拓扑见 `26-开发测试服务器部署方案评估.md`。**M0.5 实测状态口径**：PVE 9.3.1 已安装，k3s 3 节点（VM 100/101/102）均 Ready，最小服务 nginx-demo 已部署且 `curl` 通；MySQL 8.4.13 / Redis 8.12.0 / Nacos 3.3.1 已安装。阶段一（基础设施 + 最小服务 + 核心三件中间件）已独立核验 **8/8 通过**，可执行验收。

> **M0.5 链路状态（总裁 2026-12-06 裁决新口径）**：通过标准为**拉取代码 → 编译通过 → 自动部署 → 可访问**（`http://192.168.1.6:30080/actuator/health`）。"自动部署"实现方式经总裁 2026-12-06 二次裁决升级：**目标服务器视为云端编译环境**，k3s-server-1 拉 GitHub 源码 → JDK 25 + Maven 编译 → kaniko 打镜像 → 推入内网 Registry 2（`192.168.1.61:30500`，数据挂 2T 盘 `/mnt/guoba-data/registry`），k3s 从仓库拉镜像启动 Pod；云端 GitHub Actions 退为备份/按需触发（`workflow_dispatch`），Argo CD 拉取式 GitOps 仅作备选。冒烟自动通过、回滚不再作为 M0.5 门禁，列为后续完善项。

---

## 1. 目标与范围

| 项 | 结论 |
| :--- | :--- |
| 主线 | **GitHub 单一 monorepo**（唯一代码托管）；现行部署与 PR 预检主线均为 **k3s-server-1 服务器本地编译 + 内网 Registry 2（`192.168.1.61:30500`）**，GitHub Actions 退为备份/按需触发（`workflow_dispatch`），不作为合并门禁；CNB / Gitee 与 ghcr.io 主线均已弃用 |
| 仓库结构 | monorepo：`docs/`、`services/`、`deploy/`、`tests/` 同仓（章程 7.4） |
| 镜像仓库 | **内网轻量 Docker Registry 2**：`192.168.1.61:30500/guoba/<service>:sha-<短SHA>`，不可变；数据挂 2T 盘 `/mnt/guoba-data/registry`；`latest` 仅作开发别名，部署一律固定 SHA |
| 最小闭环 | k3s-server-1 拉 GitHub 源码 → JDK 25 + Maven 编译 → kaniko 打镜像 → 推内网 Registry → k3s 拉取并 `kubectl apply` → `http://192.168.1.6:30080/actuator/health` 可访问 |
| 部署目标 | PVE 上 3 台 k3s VM（1 控 2 工）；`kubectl get nodes` 3 Ready 为阶段一已达成前置，不再是 M0.5 门禁；有状态中间件在 k3s 外 |
| 门禁 | M0.5 门禁为拉取代码 → 编译通过 → 自动部署 → 可访问，四项全部达成才算通过；冒烟自动通过/回滚/备份导出不在门禁内。**PR 预检以服务器本地编译主线记录为准**：在 k3s-server-1 或总裁本机用 JDK 25 + Maven 执行 `./mvnw clean verify`，编译 + 单元测试 + 报告记录写入 `09` 并保留可追溯证据，测试工程师在 `19` 签署；GitHub Actions 因仓库 SHA-256 与 runner SHA-1 不兼容，不作为合并门禁，仅作备份/按需链路。PR 预检不含接口冒烟 / 镜像 / 部署；测试工程师拥有一票否决权 |
| Secrets | 平台 Secrets / 服务器安全存储 → K8s `imagePullSecrets`（内网 Registry 2）与运行期 Secret；GitHub Actions Secrets 仅备份链路使用；清单只引用 secret 名，禁止明文入库 |
| 版本口径 | 安装时取最新稳定版本，不锁定补丁号（D-07）；示例配置基线按 `docs/03-设计说明/04` （Java 25 LTS / MySQL 8.4 LTS / Redis 8.12 / Nacos 3.3.x / ES 9.5.x / RabbitMQ 4.4.x） |
| 当前定位 | M0.5 骨架版：先打通 dev 环境闭环；test/prod 审批与监控在 M9 补全 |

---

## 2. 流水线阶段定义

| # | 阶段 | 输入 | 动作 | 产物 | 失败处理 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | checkout | GitHub 源码（main / tag）/ 按需触发 | k3s-server-1 `git fetch`/`git clone` 拉取 monorepo，`git rev-parse --short HEAD` 取短 SHA；GitHub Actions 仅在备份/按需链路使用 `actions/checkout`，不作为合并门禁 | 源码工作区、`CI_SHORT_SHA` | 中止；通知提交人；不部署、不合并 |
| 2 | 编译（PR 预检的一部分） | 源码、`pom.xml`、Maven 缓存 | 在 k3s-server-1 或总裁本机用 JDK 25 + Maven 执行 `./mvnw clean verify`（细分步骤可保留 `./mvnw -B -ntp clean package -DskipTests`，缓存 `~/.m2`） | 各服务 jar / 依赖清单、本地预检记录 | 中止；保留编译日志；本地预检不通过，不得合并 |
| 3 | 单元测试（PR 预检的一部分） | 编译产物、测试源码 | `./mvnw clean verify` 覆盖单测与报告生成（细分步骤可保留 `./mvnw -B -ntp test`），报告写入 `09` | Surefire/JaCoCo 报告、本地预检记录 | 中止；测试工程师在 `19` 登记缺陷；不得合并 |
| 4 | 接口冒烟 | 单测产物、`tests/smoke/` | 起依赖容器（MySQL 8.4/Redis 8.12/Nacos 3.3/ES 9.5/RabbitMQ 4.4），起最小服务，执行冒烟脚本 | 冒烟报告、失败请求日志 | 中止；归档日志与容器状态；不进入部署 |
| 5 | 镜像构建 | 服务 jar、根目录 Dockerfile | k3s-server-1 逐服务用 **kaniko** 构建，按短 SHA 打标并推送 **内网 Registry 2（`192.168.1.61:30500`）** | `192.168.1.61:30500/guoba/<service>:sha-<短SHA>` | 中止；清理本次半成品标签；不进入部署 |
| 6 | 部署 dev（k3s 清单） | 阶段 5 镜像、`deploy/k3s/` 清单与 Secrets | 把 `deploy/k3s/` 中 Deployment/Service 的 `image` 字段更新为 `192.168.1.61:30500/guoba/<service>:sha-<短SHA>`，由服务器执行 `kubectl apply -f deploy/k3s/`；Argo CD 仅备选 | dev 运行环境、部署记录（SHA/时间/执行人） | 自动回滚到上一成功 SHA（第 7 节）；告警 |
| 7 | 部署后冒烟 | dev 服务健康端点、`tests/smoke/post-deploy` | 记录 `kubectl get nodes` 3 Ready（阶段一前置）+ gateway Pod Ready + `curl -fsS http://192.168.1.6:30080/actuator/health` + 核心接口校验 | 阶段一前置记录、可访问验收记录 | 触发回滚并重新验证；仍失败则冻结 dev 并通知 |

**阶段约束**

- 阶段 1～7 由 k3s-server-1 在 `main` 更新或按需触发时执行；**PR 预检以服务器本地编译主线为准**：在 k3s-server-1 或总裁本机用 JDK 25 + Maven 执行 `./mvnw clean verify`，覆盖阶段 1～3（checkout / 编译 / 单元测试）并产出报告记录，写入 `09`；GitHub Actions 以 `workflow_dispatch` 仅作备份/按需链路，不作为合并门禁；阶段 4 接口冒烟归服务器本地编译主线 / 部署后验证（阶段 7），不在 PR 合并门禁内；原 push main 自动部署链路作废。
- 阶段 3 的单测与覆盖率报告是 PR 合并预检证据（阶段 4 冒烟报告归部署后验证，非 M0.5 门禁）；**本地预检必须成功且有报告记录**，没有记录或本地预检失败的 PR 视为预检未通过，测试工程师在 `19` 签署后方可合并。
- 依据总裁 2026-12-08 B 方案裁决与总裁助理 2026-12-07 实测：三次 CI run 均失败，根因是仓库为 SHA-256 对象格式、GitHub Actions Ubuntu runner 使用 SHA-1 git，算法不匹配（mismatched algorithms）。故 PR 预检不走 GitHub Actions，GitHub Actions 仅保留为备份/按需链路，不作为合并门禁。
- 所有产物（日志、报告、镜像标签、清单 SHA）必须能反查到 `CI_SHORT_SHA` 或本地预检记录，保证可追溯。
- 部署不再使用 `docker compose -p guoba-dev up -d`；服务器统一由 `deploy/k3s/` 清单驱动，清单目录含 Deployment / Service / Ingress 三类，镜像字段由 SHA 唯一确定。
- M0.5 入口由 Nginx LXC + Gateway NodePort 30080 承担（k3s 安装时禁用 Traefik/ServiceLB）；`deploy/k3s/ingress/` 的 Ingress 清单先预留不启用，与 `26` §5.3 一致，test/prod 阶段再评估启用。

---

## 3. 流水线示例：GitHub Actions（历史备份/按需链路，不作合并门禁）

> 本节为备份/按需触发链路示例；PR 预检以服务器本地编译主线记录为准，GitHub Actions 因仓库 SHA-256 与 runner SHA-1 不兼容不作为合并门禁。现行部署与预检主线见第 2、4 节（k3s-server-1 本地编译 + 内网 Registry 2）。§3.1 示例中的接口冒烟、镜像构建与清单更新步骤属备份链路，**PR 预检不执行这些步骤**。YAML 语法以 GitHub Actions 当前官方文档为准，改动前先在 `dev` 分支试跑。Java 基线为 25（04）；实际安装取最新稳定版本（D-07）。

### 3.1 `.github/workflows/ci.yml`

> **本节 ci.yml 示例因仓库 SHA-256 与 Actions runner 不兼容，未落盘、不作为合并门禁；PR 预检以服务器本地记录为准**（依据总裁 2026-12-08 B 方案裁决与总裁助理 2026-12-07 实测）。以下 YAML 仅作历史设计留档。

```yaml
name: guoba-ci

on:
  workflow_dispatch:

concurrency:
  group: guoba-${{ github.ref }}
  cancel-in-progress: true

env:
  IMAGE_REGISTRY: 192.168.1.61:30500/guoba

jobs:
  pipeline:
    name: 备份/按需：checkout → 编译 → 单测 → 冒烟 → 镜像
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
      - name: 登录内网 Registry 2（备份链路）
        if: github.event_name == 'workflow_dispatch'
        uses: docker/login-action@v3
        with:
          registry: 192.168.1.61:30500
          username: ${{ secrets.REGISTRY_USER }}
          password: ${{ secrets.REGISTRY_TOKEN }}
      - name: 镜像构建并推送（按 SHA，备份链路）
        if: github.event_name == 'workflow_dispatch'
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
    if: github.event_name == 'workflow_dispatch'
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
      - name: 提交清单变更（备份链路；主线由服务器本地 apply）
        run: |
          git config user.name "guoba-ci"
          git config user.email "ci@guoba.test"
          git commit -am "chore: deploy sha-${CI_SHORT_SHA:0:8}" || echo "no change"
          git push
```

> 现行主线由 k3s-server-1 本地编译、推内网 Registry 2 并执行 `kubectl apply -f deploy/k3s/`；Argo CD 拉取式 GitOps 仅作备选，GitHub Actions 备份链路也不主动连入内网服务器（第 4、7 节）。

### 3.2 本地 / CI 与服务器职责对齐

| 能力 | GitHub Actions（备份/按需触发，不作合并门禁） | 服务器（内网 PVE / k3s，现行主线 + PR 预检证据来源） |
| :--- | :--- | :--- |
| PR 预检 | 因仓库 SHA-256 与 runner SHA-1 不兼容，不作为合并门禁；仅可按需做备份验证，PR 状态不得作为门禁依据；接口冒烟、镜像构建与部署不在 PR 预检门禁内（非 M0.5 门禁） | 在 k3s-server-1 或总裁本机执行 `./mvnw clean verify`，覆盖 checkout / 编译 / 单元测试 + 报告，记录写入 `09` 并由测试工程师在 `19` 签署；接口冒烟属服务器本地编译主线 / 部署后验证 |
| 触发 | `workflow_dispatch` 按需校验/备份镜像；原 push main 自动部署作废 | k3s-server-1 拉 GitHub 源码 → 编译 → kaniko → 推内网 Registry → 更新清单 → `kubectl apply`（阶段 6～7）；Argo CD 仅备选 |
| 代码托管 | 唯一源：GitHub 单一 monorepo（无第二托管平台） | 服务器主动只读拉取源码，禁止在服务器直接改代码 |
| 镜像链路 | 备份链路可构建并推 `192.168.1.61:30500/guoba/<service>:sha-<短SHA>` | 主线在 k3s-server-1 用 kaniko 构建并推同一内网 Registry；k3s 用 `imagePullSecrets` 拉取，不重复构建 |
| tag 发布 | `v0.x.0` 仅作发布标记并更新 `CHANGELOG.md`，不触发自动部署 | 按清单 SHA 部署，tag 仅作发布标记 |

---

## 4. 部署触发链路评估（运维 + 架构联合结论）

### 4.1 背景与约束

总裁 2026-12-06 二次裁决后，目标服务器视为云端编译环境：k3s-server-1（192.168.1.61）主动从 GitHub 拉源码，在本地完成 JDK 25 + Maven 编译、kaniko 打镜像，并推入内网 Registry 2（`192.168.1.61:30500`，数据挂 `/mnt/guoba-data/registry`），k3s 节点从内网 Registry 拉镜像启动 Pod。原"公网 Runner / 总裁本机编译、服务器不编译、Argo CD 为现行触发"前提作废；GitHub Actions 退为备份/按需触发，Argo CD 拉取式 GitOps 仅作备选。目标服务器仍为内网单网卡 PVE（R7 4800H / 32G，管理段 `10.10.0.0/24` 为规划值，无公网 IP、无 VPN），服务器主动出站拉源码，不需要公网入站。

### 4.2 方案 A：服务器本地编译 + 内网 Registry 2（现行主线）

- 在 k3s-server-1（192.168.1.61）以 `git` 拉 GitHub monorepo 源码，使用 JDK 25 + Maven 编译；容器化用 **kaniko** 构建镜像并推入内网 Registry 2（`192.168.1.61:30500`），数据落 `/mnt/guoba-data/registry`。
- 把 `deploy/k3s/` 清单的 `image` 字段更新为 `192.168.1.61:30500/guoba/<service>:sha-<短SHA>`，由服务器执行 `kubectl apply -f deploy/k3s/`；部署后记录 `kubectl get nodes` 3 Ready（阶段一前置）并 `curl -fsS http://192.168.1.6:30080/actuator/health` 判定可访问（阶段 7）。
- **无需公网入站**：服务器主动出站拉 GitHub 源码，不开放任何入站端口给 GitHub，单网卡现状不变。
- 镜像拉取凭据用 K8s `imagePullSecrets`（由平台 Secrets 注入内网 Registry 2 凭据，第 6 节）；源码只读凭据在服务器安全保管，清单只引用 secret 名。
- 成本：复用现有 2T 盘与 k3s 节点，无 VPN / 公网 IP / 证书 / 防火墙改造成本；代价是编译落在 k3s-server-1，需按 `26` §2.2 资源账控制并发编译与 JVM 堆。

### 4.3 方案 B：Argo CD / CI 推送式（备选）

- Argo CD 拉取式 GitOps 作为备选：在 k3s 集群内部署 Argo CD（约 1.5GB 内存，已计入 `26` §2.2 资源账），配置只读 Git 凭据，定时轮询 `deploy/k3s/` 清单；`image.tag` 变为 `sha-<短SHA>` 时同步到集群。
- GitHub Actions 推送式作为备份/备选：通过 `workflow_dispatch` 按需校验或备份镜像，不作为合并门禁；若未来要由云端直接 SSH/kubectl 连入内网 k3s 并 `kubectl apply`，必须打通入站。
- **必须打通入站（仅推送式启用时）**：VPN 或公网入站端口 + 防火墙/NAT + 密钥管理 + TLS 证书，运维与安全成本显著上升。
- 两者均不是现行主线；启用前须补充安全评审与资源核算，现行链路不依赖公网入站。

### 4.4 联合结论

**采用 4.2 服务器本地编译 + 内网 Registry 2 作为 M0.5 落地方式**：k3s-server-1 拉 GitHub 源码、JDK 25 + Maven 编译、kaniko 打镜像、推 `192.168.1.61:30500`、k3s 拉取并 `kubectl apply`，以 `http://192.168.1.6:30080/actuator/health` 可访问为可访问验收。4.3 的 Argo CD 拉取式 GitOps 与 GitHub Actions 推送式均为**备选/备份**，不是现行触发机制；GitHub Actions 因 SHA-256 不兼容不作为合并门禁；Argo CD 若启用需额外资源账。

> 该结论依据总裁 2026-12-06 二次裁决，并已与章程 §6 M0.5 行对齐；`docs/03-设计说明/04` 中 ADR-0024 的 Argo CD 拉取式 GitOps 与 ADR-0006 的 ghcr.io 结论为历史口径，已由架构师按统一规则回写为内网 Registry 2 + 服务器本地编译（Argo CD 降为备选、ghcr.io 仅备份）。本结论为运维与架构师联合技术评估，非待裁决项；后续若 `04` 有 ADR 修订，以总裁裁决与章程为准并同步回写本节与第 2、3 节。

---

## 5. 环境区分：配置来源、审批与触发

| 环境 | 配置来源 | 密钥来源 | 触发方式 | 审批 | 部署范围 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| dev | `deploy/k3s/`、`deploy/config/dev/` | 平台 Secrets / 服务器安全存储 → K8s Secret / `imagePullSecrets`（`DEV_*`，内网 Registry 2） | k3s-server-1 拉源码 → 编译 → kaniko → 推内网 Registry → 更新清单 → `kubectl apply`（阶段 6～7）；Argo CD 仅备选 | 无（M0.5 阶段） | gateway 单服务 → 全服务逐步放开 |
| test | `deploy/k3s/overlays/test/`、`deploy/config/test/` | 平台 Secrets（`TEST_*`） | 按需 `workflow_dispatch` 或 tag `test-*` 校验；主线仍由服务器本地编译后按 overlay apply | 测试工程师在 `10`/`19` 确认提测准出后批准 | 执行完整回归 + 接口自动化 |
| prod | `deploy/k3s/overlays/prod/`、`deploy/config/prod/` | 平台 Secrets（`PROD_*`），定期轮换 | tag `v0.x.0` + 手动确认；主线按服务器本地编译产物 apply | 测试报告通过、性能达标、回滚方案验证；单人项目由本人留评审记录 | 灰度 → 全量（M9 补全） |

**规则**

1. 配置按环境物理分离（不同 namespace / overlay），禁止用同一份配置改参数切环境；镜像产物跨环境保持一致，只换配置与 Secret 引用。
2. test/prod 使用 GitHub `environment` 保护规则指定审批人，未审批不得运行部署 job。
3. dev 可重建数据，test 使用脱敏数据，prod 变更必须先备份并导出到总裁本机。
4. 部署记录统一写入 `deploy/ci/record-deploy.sh` 产物：SHA、环境、时间、执行人、冒烟结果。
5. 3 节点前置：各环境部署后仍记录 `kubectl get nodes`（3 Ready）与可访问检查，但 3 Ready 不再是 M0.5 门禁；可访问失败即回滚（第 7 节）。

---

## 6. 密钥管理

| 项 | 约定 |
| :--- | :--- |
| 存放位置 | DB 口令、Redis 密码、Nacos Token、内网 Registry 2 拉取凭据、GitHub 源码只读凭据一律放平台 Secrets / 服务器安全存储；GitHub Actions Secrets 仅备份链路使用 |
| 落位方式 | 平台 Secrets 生成 K8s `imagePullSecrets`（从 `192.168.1.61:30500` 拉取）与运行期 K8s Secret（DB 口令、Nacos Token 等）；**清单只引用 secret 名，不写明文** |
| 禁止入库 | 仓库中不得出现任何真实口令、Token、私钥、base64 凭据；历史误提交须立即轮换凭据 |
| 本地约定 | 提供 `deploy/.env.example`，只含变量名与占位符；真实 `.env` 加入 `.gitignore` |
| 注入方式 | 服务器本地构建通过受控 `env` / 平台 Secrets 注入；容器通过 `secretKeyRef` / `imagePullSecrets` 引用，禁止写进 Dockerfile 的 `ENV` 或清单明文 |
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
REGISTRY_USER=your_account
REGISTRY_TOKEN=your_token
```

> 对应 K8s 侧：`imagePullSecrets: - name: registry-pull`（内网 Registry 2 凭据由平台 Secrets 注入）；运行期 Secret 以 `secretKeyRef` 引用（如 `NACOS_AUTH_TOKEN`、`MYSQL_ROOT_PASSWORD`）。清单中**不得**出现上述值本身。

---

## 7. 镜像策略与回滚

### 7.1 打标规则

| 标签 | 示例 | 用途 | 是否可变 |
| :--- | :--- | :--- | :--- |
| 主标签 | `192.168.1.61:30500/guoba/gateway:sha-a1b2c3d4` | 部署与回滚唯一依据 | 不可变，禁止覆盖 |
| 辅助标签 | `192.168.1.61:30500/guoba/gateway:sha-a1b2c3d4-build.17` | 关联构建号，便于定位 | 不可变 |
| 别名 | `192.168.1.61:30500/guoba/gateway:latest` | 本地开发拉取便利 | 可变，仅 local 允许；部署时不用 |

**禁止**：`deploy/k3s/` 清单写 `image: .../gateway:latest`；覆盖已有 SHA 标签；用 `v0.x.0` 代替 SHA 做部署定位（tag 可移动，仅作发布标记）。

### 7.2 回滚到上一个成功 SHA（dev）

| 步骤 | 操作 | 判定 |
| :--- | :--- | :--- |
| 1 | 从最近一次成功部署记录取 `PREV_SHA`（`deploy/ci/deploy-log` 或服务器部署历史） | 记录存在且对应镜像仍在内网 Registry 2（`192.168.1.61:30500`） |
| 2 | 把 `deploy/k3s/` 清单的 `image` 字段改回 `192.168.1.61:30500/guoba/<service>:sha-$PREV_SHA`，由服务器执行 `kubectl apply -f deploy/k3s/`（或直接 `kubectl rollout undo deployment/<svc>`） | 清单与记录一致 |
| 3 | 服务器执行 `kubectl apply -f deploy/k3s/`；Argo CD 仅备选，不作为现行回滚触发 | 相关 Pod 全部 Ready |
| 4 | 跑**同一套**部署后验证：记录 `kubectl get nodes` 3 Ready（阶段一前置）+ `curl -fsS http://192.168.1.6:30080/actuator/health` + 核心接口校验 | 健康端点可访问 |
| 5 | `bash deploy/ci/record-deploy.sh "sha-$PREV_SHA" rollback` 并在 `19` 登记事件 | 记录含 SHA/时间/执行人，可追溯 |

> 自动回滚：阶段 7 冒烟失败时由 `deploy/ci/rollback.sh` 执行第 1～4 步；若回滚也失败，冻结环境并通知，不允许"先放着不管"。test/prod 回滚同理，但需审批后执行并保留回滚前后快照。

---

## 8. 与质量门禁的关系

依据章程 5.2：测试工程师拥有质量否决权，门禁不通过不得合并、不得进入下一阶段、不得发布。

| 门禁点 | 强制检查 | 否决条件 | 证据文档 |
| :--- | :--- | :--- | :--- |
| 合并前（PR 预检） | **服务器本地编译主线预检通过**：在 k3s-server-1 或总裁本机用 JDK 25 + Maven 执行 `./mvnw clean verify`，编译 + 单元测试 + 报告记录写入 `09` 并保留可追溯证据；逐行 review 有评论；测试工程师在 `19` 完成门禁签署；GitHub Actions 因 SHA-256 不兼容不作为合并门禁，仅作备份/按需链路；PR 预检不含接口冒烟（冒烟属服务器本地编译主线 / 部署后验证） | 本地预检失败（编译 / 单测不通过或缺记录）或测试工程师未签署（逐行 review 未完成亦不得合并） | `09` 本地预检记录 + `19` 签署 |
| 提测准入 | 开发自测通过、接口文档更新、变更说明完整 | 自测报告缺失或接口文档未同步 | `09`、`06` |
| 测试准出 | 用例执行率 100%、无阻断级缺陷、遗留缺陷有分级与责任人 | 任一不满足 | `10`、`19` |
| 上线准入 | 回归通过、性能达标、回滚方案已验证 | 缺性能报告或回滚未演练 | `18`、`11`、本文档第 7 节 |
| 3 节点前置 | 部署后记录 `kubectl get nodes` 3 Ready（阶段一已达成前置）并验证可访问 | 健康端点不可访问即回滚；3 Ready 不再作为 M0.5 门禁 | `08` 验收第 4/11 项、`19` |
| 发布后 | 部署后冒烟 + 监控观察（M9 补全） | 冒烟失败且回滚未成功 | `11`、`19` |

**落地方式**

1. 分支保护：GitHub 将 `main` 设为保护分支，合并前须核对 **`09` 本地预检记录 + `19` 测试工程师签署**（与章程 §7.4 一致；GitHub Actions 因 SHA-256 不兼容不作为合并门禁，仅作备份/按需链路；原 CNB / Gitee / ghcr.io 旧规则作废，GitHub 仍为唯一代码托管）。
2. 服务器本地预检失败或无 `09` 记录时不得合并，测试工程师在 `19` 登记缺陷编号，缺陷关闭后重新执行 `./mvnw clean verify` 并留痕。
3. 质量数据化：每阶段记录通过率、缺陷密度、遗留风险；不用"感觉还行"判断。
4. 自动化优先：PR 预检为服务器本地编译主线执行 `./mvnw clean verify`，并留存编译 + 单元测试 + 报告记录到 `09`，不接受"本地手工点过"或无记录作为通过依据；GitHub Actions 因 SHA-256 不兼容不作为门禁证据，仅作备份/按需链路；接口冒烟随服务器本地编译主线（k3s-server-1 + 内网 Registry 2）执行，不在 PR 预检门禁内；M0.5 门禁仍为拉取代码 → 编译通过 → 自动部署 → 可访问。
5. 测试工程师对 M0.5 验收的"拉取代码、编译通过、自动部署、可访问"四项保留一票否决权（`08` §1）；原"冒烟自动通过"与"回滚可行"已由总裁 2026-12-06 裁决移出 M0.5 门禁。

---

## 9. 变更记录

| 版本 | 日期 | 变更依据 | 变更点 | 范围与里程碑影响 |
| :--- | :--- | :--- | :--- | :--- |
| v0.4 | 2026-12-07 | 总裁 2026-12-07 22:35 裁决（CI 范围只做 PR 预检：编译 + 单测 + 报告；冒烟 / 镜像 / 部署归服务器本地编译主线）；章程 `00` v1.5 §7.4、§5.2、§9 | ① §2 阶段约束与 §3.2 明确 PR 预检仅含阶段 1～3（checkout / 编译 / 单元测试）加报告，接口冒烟（阶段 4）归部署后验证 / 服务器本地编译主线，不在 PR 门禁；保留"预检必须全绿、没有报告视为未通过"；② §8 门禁表与分支保护对齐 `00` v1.5：预检失败或测试工程师未在 `19` 签署即否决；③ 文末新增本节记录；文档元信息升版至 v0.4 | 范围（第 1 节）与里程碑 / 架构决策不变，仅做文字口径对齐；§3.1 ci.yml 示例正文未改 |
| v0.5 | 2026-12-08 | 总裁 2026-12-08 B 方案裁决；总裁助理 2026-12-07 三次 CI run 失败实测（仓库 SHA-256 对象格式与 GitHub Actions Ubuntu runner SHA-1 不兼容，mismatched algorithms） | ① §1 门禁与主线、§2 阶段约束与流水线表：PR 预检改为服务器本地编译主线 `./mvnw clean verify`，记录写入 `09`，测试工程师在 `19` 签署；GitHub Actions 不作合并门禁，仅备份/按需链路；② §3 标题、导语与 §3.1 顶部加醒目注释，明确 ci.yml 因 SHA-256 与 runner 不兼容未落盘、不作合并门禁，示例仅历史设计留档；③ §3.2 与 §4.3/§4.4 对齐备份/非门禁口径；④ §8 门禁表与分支保护改为 `09` 本地预检记录 + `19` 签署，否决条件为本地预检失败或测试工程师未签署，逐行 review 保留；⑤ 元信息升版 v0.5、日期 2026-12-08 | 范围（第 1 节）与里程碑 / 架构决策实质内容不变；PR 预检证据来源口径对齐，未编造未执行的测试结论 |

