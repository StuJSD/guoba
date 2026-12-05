# guoba（锅巴）技术选型与 ADR 决策记录

| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04 |
| 文档类型 | 技术选型与 ADR 决策记录 |
| 负责角色 | 架构师 |
| 版本 | v1.5 |
| 日期 | 2026-12-05 |
| 状态 | 草稿（按本轮派单要求回落；v1.3 原为"评审中"，本轮仅追加本地工具链实测，不新增评审或裁决结论） |
| 重写说明 | 因旧版（v0.1）调研不足、且版本基线已被总裁裁决推翻，依据总裁裁决与章程最新版（仓库实际文件为 v0.9，任务单所述 v0.8 以实际文件为准）**整份重写**：版本基线升到 Java 25 LTS + Spring Boot 4.2.x + Spring Cloud 2026.0.x，L1 架构级选型本次一并拍板，每项技术补齐五维度调研。 |
| v1.1 修订说明 | 依据 `27` §5 ADR 建议清单、`28` v0.2 总裁裁决对照与总裁最新裁决，在 v1.0 原文基础上**增量修订**：新增 ADR-0020～0025，更新 ADR-0005/0006/0018，明确 GitHub 单一 monorepo（完全弃用 CNB）、3 台 k3s VM 为 M0.5 门禁、ES 直接 VM、28G/余约 4G 内存口径（**该内存口径已于 v1.3 作废**）；不覆盖 v1.0 原有内容。 |
| v1.2 修订说明 | 依据运维 + 架构联合评估结论与 `14` v0.2 §4，将 ADR-0024 中"部署触发机制待评估"定稿为**Argo CD 拉取式 GitOps**（CI 推送式仅备选且需安全评审），同步 ADR-0006、R-10、ADR 汇总表、风险表 D-20、V-14 与第 7 节；其余裁决不变。 |
| v1.3 修订说明 | 依据总裁 2026-12-05 现场实测复核裁决，下调内存口径：32GB 标称实测 total 30Gi / available 28Gi，原 28G 分配 + 宿主余 4G 口径作废；统一为客机约 21.5G（k3s 3 VM 各 4G、ES VM 3G/heap 1.5G、MySQL LXC 2G、Redis 1G、RabbitMQ 1G、Nacos 1.5G/heap 768m、Nginx 1G）+ 宿主 4G ≈ 25.5G，留约 2.5G 缓冲；客机 vCPU 12（控制面 2 + worker 各 2 + MySQL/Redis/ES/RabbitMQ/Nacos/Nginx 各 1），宿主保留 1 核不计入超分，12/物理 8 = 1.5×；同步 R-11、ADR-0020～0023、风险表 D-17/D-22、V-12、第 6.1 节与第 7 节。3 节点门禁、ES 直接 VM、Argo CD GitOps 等裁决均不变。 |
| v1.4 修订说明 | 依据总裁 2026-12-05 最小开发工具链验证指令，在本机完成 Temurin JDK 25 / Maven 3.10.2 / Node.js 最新 LTS 26.14.0 的实际安装与命令实测，新增"M0.5 本地最小开发工具链实测结论"一节；只记录本机工具链，不代替后端最小 Spring Boot 4.2.x 工程验证；V-01～V-18 无新增闭环；元信息版本升 v1.4，状态按派单要求记为草稿。 |
| v1.5 修订说明 | 依据总裁 2026-12-05 批准的"父 POM 管理所有引用包"派单，在 v1.4 原文上**仅增量追加**：新增 ADR-0026（Maven 聚合工程与依赖版本管理方案：根 POM 同时作聚合器与父、dependencyManagement 只管版本、三层版本来源、pluginManagement、子模块禁写 version），同步 ADR 汇总表与变更记录；状态沿用 v1.4 实际值"草稿"，不擅改评审状态；V-02 与 MyBatis-Plus 对 Java 25 / Boot 4.2 的兼容性仍为"占位、实测后确定"，未写死版本号或适配结论；v1.4 实测章节及全部原有内容未删除、未覆盖。 |

> 本文件是 guoba 项目技术决策的唯一真相源。所有 ADR 均按"五维度调研 → 候选评估 → 结论 → 代价 → 回退方案"记录；版本号与维护状态以 2026-12-05 公开信息为准，无法确证者标注"待验证/待核实"，禁止臆造。
> v1.1 口径提醒：凡本文件与 `27` 中"先起 1 个 server、多节点仅验证""ES 先 LXC 受限再改 VM"等架构师建议不一致处，**一律以总裁裁决为准**；已废弃的旧代码托管双平台口径不再适用。
> v1.3 口径提醒：内存一律按现场实测 available 28Gi 与统一基准（客机约 21.5G + 宿主 4G ≈ 25.5G，缓冲约 2.5G）执行，旧"28G 分配 + 宿主余 4G"不再是现行结论；3 节点门禁与 ES 直接 VM 裁决不变。

---

## 1. 重写说明与总裁裁决条目

### 1.1 为什么重写

| 旧版（v0.1）问题 | 本次处理 |
| :--- | :--- |
| JDK 锁定 Java 17，与总裁裁决冲突 | 改为 Java 25 LTS（最新 LTS） |
| Spring Boot / Cloud 版本留白，"L1 待补充" | 同步升级到 Boot 4.2.x + Cloud 2026.0.x（Paddington）及配套 Framework 7.1 / Security 7.2 / Jakarta EE 11 |
| L1 只有占位编号，没有调研与结论 | 12 项 L1 架构级选型本次逐项拍板，每项补齐五维度 |
| 每项技术无开源许可证、维护状态、社区资源信息 | 全部补齐；发现多项许可证/维护状态重大变化（见第 7 节） |
| 未考虑多端与 BFF | 一期只做 Web 端；前端按 uni-app H5 输出预留；BFF 单列 ADR |

### 1.2 总裁裁决条目（本文档必须遵守）

| 编号 | 裁决内容 | 落实位置 |
| :--- | :--- | :--- |
| R-01 | JDK = Java 25 LTS（最新 LTS），不再用 Java 17 | ADR-0001 |
| R-02 | 框架同步升级：Spring Boot 4.2.x + Spring Cloud 2026.0.x（Paddington），连带 Spring Framework 7.1、Jakarta EE 11、Spring Security 7.2 | ADR-0002、ADR-0003、第 3 节版本矩阵 |
| R-03 | 一期只做 Web 端；多端（App/Web/小程序/鸿蒙）在需求文档列出但分期，多端文档归产品经理 | 本 ADR 不写多端需求；ADR-0019 BFF 只做最小预留 |
| R-04 | 前端按 uni-app 考虑（一期 Web 端用 uni-app H5 输出），后端需要 BFF 层处理多端登录/推送/支付回调差异 | ADR-0019 |
| R-05 | **（已被总裁最新裁决取代）**代码托管改为 **GitHub 单一 monorepo，完全弃用 CNB**；CI 用 GitHub Actions，镜像用 `ghcr.io`；章程 7.4 旧双平台口径由责任角色另行同步 | ADR-0006、ADR-0024 |
| R-06 | 每一项技术必须调研五维度：优势、竞品、是否开源（许可证）、是否继续维护（截至 2026-12 状态/最新版/节奏/EOL）、社区资源 | 全部 25 条 ADR |
| R-07 | 文档整份重写，只改 `04` 一个文件（v1.0）；v1.1 同样只增量修订 `04` | v1.0 / v1.1 交付 |
| R-08 | M0.5 采用 **3 台 k3s VM（1 server + 2 agent）为门禁**，`kubectl get nodes` 三节点 Ready 为验收条件；虚拟多节点是验收条件而非仅验证项（取代 `27` §4.1/§6.1 的节点数不作门禁建议） | ADR-0021、ADR-0023 |
| R-09 | Elasticsearch **直接 VM**（不是"先 LXC、受限再改 VM"）；`vm.max_map_count`/`memlock`/`ulimit` 在 VM 内封闭，数据保护用 ES Snapshot API | ADR-0022 |
| R-10 | 部署触发机制由运维/架构按"怎么方便便宜"**联合评估定稿**：采用 Argo CD 拉取式 GitOps，集群内只读 Git 凭据拉取 `deploy/k3s/` 清单，无需公网入站；CI 推送式仅备选，启用前须安全评审（见 `14` §4） | ADR-0024、`14` §4、V-14 |
| R-11 | 内存口径经总裁 2026-12-05 现场实测复核**下调**：原运维口径"静态分配 28G / 余约 4G（15 vCPU）"作废，按实测 total 30Gi / available 28Gi 执行，**客机约 21.5G + 宿主 4G ≈ 25.5G，缓冲约 2.5G**（客机 vCPU 12：控制面 2 + worker 各 2 + MySQL/Redis/ES/RabbitMQ/Nacos/Nginx 各 1；宿主保留 1 核不计入超分；12/物理 8 = 1.5×）；3 节点实际部署与压力验证仍待执行 | ADR-0022、ADR-0023、V-12 |
| R-12 | 预研阶段文档变更要求放宽，可快速迭代（`27` §7 D-01 已获批）；认可"学习验证环境 ≠ 生产 HA"界线（D-03） | ADR-0023 |
| R-13 | 安装版本按**安装时最新稳定版本**，不把 PVE 9.3 / k3s v1.37.3 写死为唯一目标；安装后记录精确版本与来源（D-07） | ADR-0020、ADR-0021、V-15 |
| R-14 | 新增 ADR-0020～0025 与更新 ADR-0005/0006/0018 均获批（D-05、纪要 M-03/M-04）；`24` 由总裁助理补建（D-08） | 第 4、5 节、变更记录 |

### 1.3 章程依据

| 章程条款 | 本文档中的落地 |
| :--- | :--- |
| 6.1 技术选型时机（L0/L1/L2 三层） | L0（ADR-0001～0007、ADR-0020～0024）M0 定方向、M0.5 验证；L1（ADR-0008～0019、ADR-0025）本次拍板，对应 M2 架构设计前；L2 继续增量追加。虚拟化与容器编排属 L0 平台级决策（总裁已裁决提前） |
| 7.4 代码托管规范 | **旧双平台口径已被总裁最新裁决取代**：GitHub 单一 monorepo、保护分支、GitHub Actions 门禁、平台 Secrets、commit SHA 镜像 tag（`ghcr.io`），写入 ADR-0006；章程原文由责任角色另行同步 |
| 5.4 总裁/助理治理层 | 裁决以总裁下发为准；本文档 v1.1 状态为评审中，须经阶段门终审后方可作为门禁依据；预研阶段文档变更要求放宽、可快速迭代（总裁 D-01） |
| 3.1 / 3.2 / 3.3 范围 | 一期 Web；本地开发仍用单机 Docker/Compose，M0.5 目标环境为 PVE + 3 节点 k3s + LXC/VM 中间件；**学习验证环境 ≠ 生产 HA / 多活**（总裁 D-03 已认可界线）；真实支付仍不在本 ADR 决策范围；相关章程变更文案已获总裁 D-01/D-03 批准，由责任角色同步 |

---

## 2. 选型原则与三层时点

| 序号 | 原则（章程 6.1） | 本文档落地方式 |
| :--- | :--- | :--- |
| 1 | 先定约束，再定选型 | 每条 ADR 先写"背景与约束"，再列候选与五维度 |
| 2 | 选型必须有结论和代价 | 每条 ADR 强制含候选表、结论、代价、回退方案 |
| 3 | 能验证的先验证 | L0 七项 + ADR-0020～0024 在 M0.5 用最小服务与 3 节点拓扑真跑一遍；L1 在 M4 起逐项验证 |
| 4 | 允许推迟 | L2（锁实现、序列化、幂等、接口文档工具等）仍按业务阶段增量追加 |
| 5 | 不倒补文档 | 先写 ADR 再动手；阶段门核对 ADR 状态 |

| 层级 | 决策内容 | 时点 | 主笔 | 本文档状态 |
| :--- | :--- | :--- | :--- | :--- |
| L0 平台级 | JDK、Spring Boot、Spring Cloud、构建工具、容器、托管/CI、数据库、**虚拟化平台 PVE、容器编排 k3s、中间件承载边界、M0.5 部署基线范围、镜像/Secrets/回滚链路** | M0 定方向（总裁已裁决提前），M0.5 验证 | 架构师 + 运维 | **已拍板（ADR-0001～0007、ADR-0020～0024）** |
| L1 架构级 | 远程调用、注册/配置、网关、缓存、搜索、消息、限流、事务、锁、对象存储、反向代理、BFF、**最外层入口边界** | M1 后、M2 前 | 架构师 | **已拍板（ADR-0008～0019、ADR-0025）** |
| L2 组件级 | 具体客户端库、锁与幂等实现、序列化、接口文档与测试工具 | 对应业务阶段开工前 | 架构师 + 后端 | 增量追加，不在本次范围 |

---

## 3. 版本矩阵总表（截至 2026-12-05）

> 这是本次裁决的**目标组合**。所有模块版本必须通过 BOM 管理，子模块禁止手写版本号。

### 3.1 核心框架与平台

| 组件 | 目标版本 | 关键约束 / 状态 | 依据 |
| :--- | :--- | :--- | :--- |
| JDK | **Java 25 LTS** | GA 2025-09-16；Oracle Premier 至 2030-09-30、Extended 至 2033-09-30；Oracle NFTC 免费更新至 2028-09，之后转 OTN 商业许可 → 生产建议 Eclipse Temurin 25 | Oracle Java SE Support Roadmap / Oracle JDK FAQ / endoflife.date |
| Spring Boot | **4.2.x**（基线 4.2.0 GA 2026-11-19） | 支持 Java 17～27；4.1.x OSS 至 2027-07-31、4.0.x OSS 至 2026-12-31；4.2.x OSS EOL **待验证** | Spring 官方 / endoflife.date |
| Spring Cloud | **2026.0.x（Paddington）**，GA 2026-11-20 | 基于 Boot 4.2.0；各模块 5.1.0；OSS 支持至 2027-12-31，商业支持至 2028-12-31；Cloud Bus 并入 Stream | spring.io Blog / endoflife.date |
| Spring Framework | **7.1.x**（7.1.0 随 Boot 4.2.0） | 由 Boot BOM 传递管理，禁止单独锁定 | Spring 版本兼容性资料 |
| Spring Security | **7.2.x**（7.2.0 随 Boot 4.2.0） | 同上；注意 7.x 的 lambda DSL 与弃用 API | Spring 版本兼容性资料 |
| Jakarta EE | **11**（Platform GA 2025-06-26） | Java SE 17+ 基线；新增 Jakarta Data 1.0、Records/虚拟线程支持；EE 12 计划 2026-07（状态待验证） | Eclipse Foundation / 规范发布记录 |
| 构建工具 | **Maven 3.10.2**（2026-11-18）+ `mvnw` | Maven 4.0.0-rc-7 仍为 preview，**不用于生产**；3.9.16 为上一稳定线 | maven.apache.org / endoflife.date |
| 容器 | **Docker Engine 29.x（29.10.1, 2026-11） + Compose v5.8.1（2026-11）** | Engine/CLI/Compose 为 Apache 2.0；Docker Desktop 为商业订阅（小企业/个人免费） | Docker 官网 / endoflife.date |
| 托管 / CI | **GitHub 单一 monorepo + GitHub Actions；镜像仓库 `ghcr.io`；完全弃用 CNB**（总裁最新裁决，取代章程 7.4 旧口径） | 额度与配额以官网实时为准（章程 7.4 历史记录值仅供参照，**待验证**）；内网能否拉取 `ghcr.io` 见 V-13 | 总裁最新裁决；ADR-0006 |
| 数据库 | **MySQL 8.4 LTS**（8.4.13, 2026-10） | **MySQL 8.0 已于 2026-04-30 EOL，禁止新项目使用**；8.4 LTS Premier 至 2029-04-30、Extended 至 2032-04-30 | MySQL 官方release公告 / endoflife.date |
| 虚拟化平台 | **Proxmox VE：安装时最新稳定大版本**（2026-12-05 查询时 9.3 为最新稳定线，不作为唯一目标） | AGPL-3.0；9 线受支持、8 线 2026-08-31 结束；9 线官方 EOL 写 `tba`，**待核实** | `27` §3.1 / S1～S3；ADR-0020 |
| 容器编排 | **k3s：安装时最新稳定版**（查询时 v1.37.3+k3s1 / 2026-12-02，不写死为唯一目标） | Apache-2.0；单二进制、API 兼容上游；**3 台 VM（1 server + 2 agent）为 M0.5 门禁**；自身固定 EOL 与上游 1.37 支持窗口**待核实** | `27` §3.2 / S4～S9；ADR-0021 |
| 中间件承载 | k3s 节点 = VM；MySQL / Redis / RabbitMQ / Nacos = LXC；**ES = VM（总裁直接裁决）**；Nginx = LXC 最外层入口 | 禁止在 PVE 宿主直接跑 Docker；内存按现场实测 available 28Gi 执行：**客机约 21.5G + 宿主 4G ≈ 25.5G，缓冲约 2.5G**（ES VM 3G/heap 1.5G）；3 节点与压力验证待执行 | 总裁裁决；`28` 共识 C-09；ADR-0022 / ADR-0023 / ADR-0025 |

### 3.2 L1 组件版本矩阵

| 组件 | 目标版本（2026-12 可查最新稳定版） | 许可证 | 维护状态要点 |
| :--- | :--- | :--- | :--- |
| OpenFeign | Spring Cloud OpenFeign 5.1.0 / Feign 13.14 | Apache 2.0 | 随 Cloud 2026.0.0 GA，活跃 |
| Nacos | Server **3.3.1**（2026-11-27）；3.3 Server 需 Java 17+ | Apache 2.0 | 活跃；2.5.5 为 Java 8 兼容线；未公布 EOL |
| Spring Cloud Alibaba | **2025.1.x**（适配 Boot 4.0.x / Cloud 2025.1.x）；适配 Boot 4.2 的 2026.x 线 **待验证** | Apache 2.0 | 活跃；不得假设其已支持 Cloud 2026.0 |
| Spring Cloud Gateway | **5.1.0**（2026-11-20） | Apache 2.0 | 随 Cloud 2026.0.0 GA；4.3.x OSS 已于 2026-06 截止 |
| Redis | **8.12**（2026-11-22） | AGPLv3 / RSALv2 / SSPLv1（8.0 起）；**7.2 是最后 BSD 线** | 活跃；8.0 线 EOL 2026-12-01，8.2 安全维护至 2030-09-01；Valkey 为 BSD 分叉 |
| Elasticsearch | **9.5.7**（2026-11-23） | 默认 ELv2（非 OSI 开源）／源码可选 AGPLv3、SSPL | 活跃；9.x 维护至约 2027-10-15；8.x 维护至 2027-01-15 |
| RabbitMQ | **4.4.1**（2026-11-16） | MPL 2.0 | 活跃；4.4 社区支持至 2027-07-31；4.3 至 2027-01-31 |
| Sentinel | **1.8.10**（2026-05-21） | Apache 2.0 | 维护中但节奏慢（1.8.8→1.8.9 隔 1 年多）；未公布 EOL |
| Seata | **2.6.0-incubating**；2.7.0 于 2026-10～11 投票中（发布状态待验证） | Apache 2.0（**Apache Incubating**，尚未毕业） | 活跃孵化中；构建发布需 JDK 21+ |
| Redisson | **4.8.0**（2026-10-02） | 社区版 Apache 2.0；PRO 商业许可 | 活跃；支持 Redis 8 / Valkey / Java 21+ 虚拟线程 |
| 对象存储 | **SeaweedFS 4.47**（2026-09-14）本地；**阿里云 OSS** 可选云端 | SeaweedFS Apache 2.0；OSS 商业按量计费 | **MinIO 社区版已停止维护、仓库归档、Docker Hub 下架，禁止选用**（见 ADR-0017） |
| Nginx | **1.30.8 stable / 1.31.10 mainline**（2026-11-23） | BSD-2-Clause；NGINX Plus 商业 | 活跃；每年 4 月切新 stable 分支，旧分支停止维护 |
| BFF | 独立 BFF 服务（Spring Boot 4.2.x），一期仅 Web H5 透传 | 随 Spring Boot（Apache 2.0） | 自建服务，由本项目维护 |

---

## 4. ADR 汇总表

| 编号 | 主题 | 层级 | 结论 | 状态 |
| :--- | :--- | :--- | :--- | :--- |
| ADR-0001 | Java 版本 | L0 | Java 25 LTS，统一基线 | 草稿 |
| ADR-0002 | 应用框架 | L0 | Spring Boot 4.2.x | 草稿 |
| ADR-0003 | 微服务版本列车 | L0 | Spring Cloud 2026.0.x（Paddington） | 草稿 |
| ADR-0004 | 构建工具 | L0 | Maven 3.10.2 + `mvnw` wrapper | 草稿 |
| ADR-0005 | 容器与本地编排 | L0 | 本地 Docker Engine 29.x + Compose v5.x；M0.5 目标环境用 k3s 3 节点（ADR-0021），以 OCI 镜像衔接 | 已评审（v1.1 更新） |
| ADR-0006 | 代码托管与 CI/CD | L0 | GitHub 单一 monorepo + Actions + `ghcr.io`；完全弃用 CNB；部署阶段补 k3s 清单与 Secret 注入 | 已评审（总裁裁决更新） |
| ADR-0007 | 关系数据库 | L0 | MySQL 8.4 LTS（非 8.0） | 草稿 |
| ADR-0008 | 远程调用 | L1 | Spring Cloud OpenFeign 5.1.0 | 草稿 |
| ADR-0009 | 注册中心 + 配置中心 | L1 | Nacos 3.3.x（Spring Cloud Alibaba 适配待验证） | 草稿 |
| ADR-0010 | 网关 | L1 | Spring Cloud Gateway 5.1.0 | 草稿 |
| ADR-0011 | 缓存 | L1 | Redis 8.x（AGPLv3 许可需登记；备选 Valkey） | 草稿 |
| ADR-0012 | 搜索 | L1 | Elasticsearch 9.5.x（ELv2 许可需登记） | 草稿 |
| ADR-0013 | 消息队列 | L1 | RabbitMQ 4.4.x | 草稿 |
| ADR-0014 | 限流熔断 | L1 | Sentinel 1.8.10（规则持久化二期） | 草稿 |
| ADR-0015 | 分布式事务 | L1 | Seata（AT 模式，版本以 SCA 适配矩阵为准） | 草稿 |
| ADR-0016 | 分布式锁 | L1 | Redisson 4.8.x（社区版） | 草稿 |
| ADR-0017 | 对象存储 | L1 | 本地 SeaweedFS + 可选阿里云 OSS；**不选用 MinIO** | 草稿 |
| ADR-0018 | 反向代理 / 静态资源 | L1 | Nginx 1.30 stable；补注 k3s 内置 Traefik 禁用、Nginx 唯一最外层入口（结论不变） | 已评审（v1.1 补注） |
| ADR-0019 | BFF 层方案 | L1 | 独立 BFF 服务（不用网关聚合做主方案） | 草稿 |
| ADR-0020 | 虚拟化平台：Proxmox VE | L0 | 选 PVE，安装时最新稳定大版本，AGPL-3.0 | 已评审（总裁 D-07） |
| ADR-0021 | 容器编排：轻量 k3s | L0 | k3s，3 节点（1 server + 2 agent）为 M0.5 门禁，Apache-2.0；HA/多活仍范围外 | 已评审（总裁 D-05/D-07） |
| ADR-0022 | 有状态中间件承载边界 | L0 | k3s 节点 VM；MySQL/Redis/RabbitMQ/Nacos LXC；ES 直接 VM；Nginx LXC；禁止宿主直跑 Docker | 已评审（总裁裁决取代 `27` 建议） |
| ADR-0023 | M0.5 部署基线范围与 HA 界线 | L0 | 学习验证环境、非生产 HA；3 节点仅调度演练但为验收条件 | 已评审（总裁 D-01/D-03） |
| ADR-0024 | k3s 下镜像、Secrets 与回滚链路 | L0 | `ghcr.io` + SHA tag + imagePullSecrets + K8s Secret；回滚 = 上一成功 SHA 重新 apply + 冒烟；触发实现 = Argo CD 拉取式 GitOps | 已评审（触发机制联合定稿） |
| ADR-0025 | 网关入口：Nginx + Gateway | L1 | Nginx LXC 唯一最外层，k3s 禁用内置 Traefik/ServiceLB；ADR-0018 结论不变 | 已评审（纪要 C-09，总裁 M-03/M-04 批准） |
| ADR-0026 | Maven 聚合工程与依赖版本管理 | L0 | 根 pom 同时作聚合器与父；dependencyManagement 只声明版本，子模块禁写 version；继承 Boot → import Cloud BOM → 自有属性三层叠加 | 草稿（v1.5 新增，待阶段门评审） |

---

## 5. 逐项 ADR 正文

> 每条 ADR 统一结构：背景与约束 → 五维度调研 → 候选评估表 → 结论 → 代价 → 回退方案 → 验证方式。"维护状态"一律以 2026-12 事实描述。

### ADR-0001 Java 版本（L0）

**背景与约束**：总裁裁决 R-01 要求最新 LTS；章程 3.1 需要覆盖电商全链路，属长期演进项目；参照项目谷粒商城为 Java 8 体系，只借鉴思路。全项目禁止多 JDK 混用。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | Java 25 是当前最新 LTS（2025-09-16 GA），支持到 2030-09（Premier）/2033-09（Extended）；提供虚拟线程正式化、结构化并发后续演进、紧凑对象头、Scoped Values 等现代特性；Spring Boot 4.2.x 官方支持 Java 17～27，Java 25 位于支持区间中部，不会刚发布就面临升级压力。 |
| 竞品 | ① Java 21 LTS：生态成熟、教程最多，但 2028-09 结束 Premier，寿命短于 25；② Java 17：旧版基线，Premier 已于 2026-09 结束；③ Java 27（非 LTS）：6 个月支持期，不适合作为项目基线；④ 混用多版本：构建与排障成本过高。 |
| 是否开源 | OpenJDK 源码为 GPLv2+Classpath Exception；Eclipse Temurin / Red Hat Build of OpenJDK 等为自由发行版。Oracle JDK 25 使用 **NFTC（No-Fee Terms and Conditions）**，个人/商业/生产可免费使用，但免费更新仅到 2028-09，之后需 OTN 商业许可。 |
| 是否继续维护 | 截至 2026-12 处于 Premier Support（至 2030-09-30），季度 CPU/PSU 更新；最新补丁 25.0.5（2026-10）。LTS 每两年一版，节奏稳定。 |
| 社区资源 | 英文：OpenJDK 官网、Oracle JDK 文档、Inside Java 博客；中文：OpenJDK 中文社区、华为/阿里 JDK 发行版文档、大量 Java 25 新特性解读；主流 IDE 与 CI 镜像均已支持。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Java 25 LTS | 最新 LTS、寿命最长、框架原生适配 | 部分老 SDK 需升级 | **采用** |
| Java 21 LTS | 教程最多 | 支持期更短 | 否 |
| Java 17 | 旧版兼容 | Premier 已结束，与总裁裁决冲突 | 否 |
| Java 27 非 LTS | 最新特性 | 半年支持期 | 否 |

**结论**：全项目统一 **Java 25 LTS**，CI/容器基础镜像锁定 Temurin 25 或同等级自由发行版；不使用 Oracle JDK 作为唯一依赖以免 2028 后产生许可问题。

**代价**：本机需安装 JDK 25；部分旧教程的 JVM 参数/强封装行为不同；学习资料相对 Java 17/21 少，需以官方文档为准；旧代码生成器可能出现 `InaccessibleObjectException`，需升级依赖或 `--add-opens`。

**回退方案**：若 M0.5 发现关键依赖无法在 Java 25 运行，临时回退 Java 21（仍在 Premier 支持内），新增 ADR 写明取代关系；禁止回退 Java 8/17 而不经总裁批准（与裁决冲突）。

**验证方式**：M0.5 `java -version` 为 25；最小服务本地与容器内启动、单测通过；CI 使用同一 JDK 版本。

---

### ADR-0002 应用框架：Spring Boot 4.2.x（L0）

**背景与约束**：R-02 要求 Boot 4.2.x；需要 monorepo 多模块、容器化、BOM 统一版本；Spring Boot 4.x 的 Jakarta 命名空间与 Spring 6/7 差异需在架构设计前定死。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | Boot 4.2.0 GA（2026-11-19/20），是 Cloud 2026.0.x 的配套基线；内置 Framework 7.1、Security 7.2、Batch 6.1；支持 Java 17～27；新的 Buildpacks 构建器与转发头安全默认值，减少配置错误；自动配置 + Starter 降低学习项目的样板代码。 |
| 竞品 | ① Boot 3.5.x：OSS 已于 2026-06-30 EOL，且无法承接 Cloud 2026.0；② Boot 4.0.x/4.1.x：OSS 分别到 2026-12-31 / 2027-07-31，生命周期短；③ Quarkus / Micronaut：启动快、原生镜像友好，但学习资料与 Spring Cloud 生态不匹配；④ 纯 Spring Framework 手写配置：无自动化收益。 |
| 是否开源 | Apache License 2.0。 |
| 是否继续维护 | 截至 2026-12 为最新 GA 线，活跃维护；4.1.3、4.0.10 同日发布补丁。4.2.x 具体 OSS EOL 日期官方尚未公布（**待验证**）；按 Boot 惯例约 1 年主支持窗口规划。 |
| 社区资源 | 英文：spring.io 官方参考文档、Spring Blog、GitHub Issues、Stack Overflow；中文：Spring 中文社区、 springside4j、CSDN/InfoQ 大量 Boot 4 迁移文章；Spring Initializr 可直接生成 4.2 骨架。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Spring Boot 4.2.x | 最新、与 Cloud 2026.0 配套 | 新版本资料尚在积累 | **采用** |
| Spring Boot 3.5.x | 资料最多 | OSS 已 EOL，版本代际落后 | 否 |
| Quarkus / Micronaut | 云原生/启动快 | 生态与裁决冲突 | 否 |
| 纯 Spring Framework | 可控 | 无自动配置，成本高 | 否 |

**结论**：采用 **Spring Boot 4.2.x**，由 `spring-boot-dependencies` BOM 管理全部 Spring 依赖版本；禁止子模块单独声明 Spring 版本。

**代价**：需要从 `javax.*` 全面转向 `jakarta.*`（Boot 3 起已如此）；Security 7.x 的弃用 API 需重写；Boot 4 新特性（如模块化自动配置）对老教程不兼容；M0.5 需重新验证容器基础镜像与构建插件。

**回退方案**：若 4.2.x 出现阻塞性缺陷，退到同代 4.1.x（OSS 至 2027-07-31）并同步把 Spring Cloud 降到 2025.1.x 列车；新增 ADR 说明取代关系，**不得跨列车混用 Boot 与 Cloud 版本**。

**验证方式**：M0.5 用 `./mvnw -q clean verify` 构建最小 Boot 4.2 服务并启动成功；确认实际解析到的 Framework 7.1 / Security 7.2 版本。

---

### ADR-0003 微服务版本列车：Spring Cloud 2026.0.x（L0）

**背景与约束**：R-02 指定 Paddington 列车；需要与 Boot 4.2 严格配对；Cloud Bus 已并入 Stream，影响架构设计文档的组件清单。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | Cloud 2026.0.0 GA（2026-11-20），基于 Boot 4.2.0，模块统一 5.1.0；OSS 支持至 2027-12-31、商业支持至 2028-12-31；修复了 Config/Gateway/Kubernetes/Function/Netflix/Stream 多项 CVE；Gateway MVC 支持 WebSocket，Config 客户端支持 OAuth 2。 |
| 竞品 | ① Cloud 2025.1.x（Oakwood）：配套 Boot 4.0/4.1，OSS 至 2027-07-31，代际落后；② Cloud 2025.0.x：OSS 已于 2026-06-30 结束；③ Dubbo / Service Mesh（Istio）：治理能力强但偏离学习目标与裁决；④ 不用列车、逐个自选版本：必然产生版本冲突。 |
| 是否开源 | Apache License 2.0。 |
| 是否继续维护 | 截至 2026-12 为最新 GA 列车，活跃；按列车制约每年一版、OSS 支持约 1 年。2026.0.x 之后列车为 2027.x（**待验证**）。 |
| 社区资源 | 英文：spring.io/cloud 官网、各子项目 GitHub、Spring Blog 发布公告；中文：Spring Cloud 中文文档翻译、掘金/CSDN 版本适配文章；注意本次版本较新，中文原创资料可能滞后，以官方发布说明为准。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Cloud 2026.0.x | 最新、配套 Boot 4.2、CVE 已修 | 新列车，中文资料少 | **采用** |
| Cloud 2025.1.x | 稳定 | 与 Boot 4.2 不配套 | 否 |
| Dubbo / Istio | 治理强 | 偏离学习路线 | 否 |
| 自选模块版本 | 灵活 | 兼容性不可控 | 否 |

**结论**：采用 **Spring Cloud 2026.0.x**，通过 `spring-cloud-dependencies` BOM 导入；`spring-cloud-bus` 依赖可保留原坐标但视为 Stream 的一部分；Reactive Kafka Binder、Schema Registry、Function 的 RSocket/gRPC 模块已弃用，禁止在新代码中使用。

**代价**：Spring Cloud Alibaba 当前公开线（2025.1.x）适配的是 Boot 4.0.x / Cloud 2025.1.x，**尚无确证适配 Boot 4.2 + Cloud 2026.0 的 SCA 版本（待验证）**，直接影响 Nacos/Sentinel/Seata 的接入方式；需在 M2 前完成 SCA 兼容性验证。列车制要求未来升级必须整体升级。

**回退方案**：若 SCA 无法适配，L1 改为"Spring Cloud 原生组件 + Nacos 原生 SDK/Spring Boot Starter"组合，或整体降到 Cloud 2025.1.x + Boot 4.1.x；两条路径均需新增 ADR 并重跑 M0.5 验证。

**验证方式**：M2 前用 `mvn dependency:tree` 确认 Cloud 模块全部为 5.1.0；写一个最小服务验证注册/配置/网关调用链路；记录 SCA 适配实测结论。

---

### ADR-0004 构建工具（L0）

**背景与约束**：monorepo 多模块（章程 7.4）；CI 必须可复现；L0 需在 M0.5 用干净环境验证。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | Maven 3.10.2（2026-11-18）为当前推荐版，父 POM + `dependencyManagement` 天然适合多模块与 BOM 统一；`mvnw` wrapper 入仓后 CI 与本地版本一致；插件生态与 Spring 官方示例完全对齐。 |
| 竞品 | ① Gradle 9.x（Kotlin DSL）：增量构建更快、脚本更灵活，但 DSL 与版本升级学习成本高、CI wrapper 配置更繁琐；② Maven 4.0.0-rc-7：仍是 preview，官方明确"不适合生产"；③ Ant/Ivy：无依赖管理现代实践。 |
| 是否开源 | Apache License 2.0（Maven 与 Gradle 均为开源项目）。 |
| 是否继续维护 | Maven 3.10.x 与 3.9.x 两条线均受支持（3.8.x 及更早已 EOL）；每月左右有补丁发布，节奏稳定。Gradle 亦活跃（具体最新版本**待验证**，不影响本决策）。Maven 4.x 转正式版的时间待验证。 |
| 社区资源 | 英文：maven.apache.org 官方文档、Sonatype 指南；中文：Maven 中文文档、大量多模块实战教程；Spring Initializr 默认生成 Maven 工程。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Maven 3.10.2 + wrapper | 稳定、资料多、BOM 友好 | XML 冗长、增量慢 | **采用** |
| Gradle 9.x | 构建快 | 学习/维护成本高 | 否 |
| Maven 4.0.0-rc | 新特性 | 官方标注不适合生产 | 否 |
| Ant/Ivy | 极简可控 | 无现代依赖管理 | 否 |

**结论**：采用 **Maven 3.10.2**，固定 `mvnw` wrapper；CI 一律通过 wrapper 调用，禁止依赖本机已装 Maven；父 POM 统一管理 Spring Boot / Spring Cloud / SCA BOM。

**代价**：XML 冗长；增量构建慢于 Gradle；wrapper 与依赖升级需人工发起 ADR；多模块依赖冲突需显式排查（建议 CI 加 `dependency:tree` 检查）。

**回退方案**：`pom.xml` 保持为依赖唯一真相源；若切 Gradle，新增 ADR 并双轨构建验证一个迭代后再删 POM，禁止长期并存两套构建脚本。

**验证方式**：M0.5 在干净环境执行 `./mvnw -q clean verify` 成功，CI 用同一命令复现。

---

### ADR-0005 容器与本地编排（L0）

**状态 / 日期**：已评审（v1.1 更新）/ 2026-12-05。**层级 / 阶段**：L0 / M0.5。

**背景与约束**：章程 3.1 要求容器化；总裁最新裁决将 M0.5 目标环境提前为 PVE + 3 台 k3s VM + LXC/VM 中间件；本地开发仍保留 Docker/Compose；两者靠 OCI 镜像衔接。本 ADR 只管**本地开发与回退编排**，M0.5 目标编排由 ADR-0021 负责。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | Docker Engine 29.x 与 Compose v5.x 是事实标准：一条 `docker compose up` 拉起全栈；OCI 镜像可无缝迁移到 CI、Testcontainers 与 k3s；Compose 文件入 `deploy/` 与代码同仓，符合 monorepo 约定。 |
| 竞品 | ① Podman + Compose：无守护进程、更贴近 K8s rootless，但 Windows 本机体验与中文资料弱于 Docker；② 裸进程 `java -jar`：无法保证环境一致性；③ k3s：M0.5 目标编排（总裁裁决已提前），不再是"二期再说"；minikube 不采用；④ Docker Desktop：仅本机开发使用，非编排方案。 |
| 是否开源 | Docker Engine / CLI / Compose 为 **Apache 2.0**；Docker Desktop 为**商业订阅**（个人、教育、非商业开源、年收入 < $1000 万且员工 < 250 的小企业免费，其余需付费）。 |
| 是否继续维护 | Engine 29 线活跃（29.10.1，2026-11），28 线已于 2026-05 EOL；Compose v5.8.1（2026-11）活跃，几乎每月一个小版本；无传统固定 EOL，按版本线维护。 |
| 社区资源 | 英文：docs.docker.com 官方文档、Compose Specification；中文：Docker 官方文档中文版、大量部署实战文章；Stack Overflow 活跃度高。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Docker + Compose（本地/回退） | 生态最大、资料多、OCI 通用 | Desktop 商业许可、本机资源占用 | **采用（限本地开发与回退）** |
| Podman | rootless、无守护进程 | Windows 体验/资料弱 | 备选，不采用 |
| 裸进程 | 最轻 | 环境不一致 | 否 |
| k3s（M0.5 目标编排） | 声明式 API、调度演练、与生产 K8s API 一致 | 学习/资源成本高，需 3 台 VM | **采用，由 ADR-0021 决策** |
| minikube | 单节点 K8s | 与目标 3 节点拓扑不符 | 否 |

**结论**：**本地开发用 Docker Engine 29.x + Compose v5.x**；**M0.5 目标环境用 k3s 3 节点（1 server + 2 agent，见 ADR-0021）**；两者以同一套 OCI 镜像衔接，镜像按 commit SHA 打标签（`ghcr.io/<owner>/<service>:sha-<短SHA>`）。v1.0 中"K3s/minikube 超范围、二期再说"及"Kubernetes 属二期/M9，本次不决策"的时点表述**由 ADR-0021 取代**；Compose 文件继续保留为本地与应急回退路径，不作为 M0.5 目标环境通过证据。

**代价**：Compose 与 k3s 在网络/存储/健康探针语义上不一致，需分别维护两套清单但共用镜像；Docker Desktop 占用本机资源；镜像 tag 需与流水线同步维护；基础镜像必须按版本+摘要固定以防供应链风险。

**回退方案**：目标环境部署异常时，应急用 `java -jar` + 本机进程临时跑通功能，但须记入 `08`，且**不算通过 M0.5 环境一致性门禁**；换 Podman 前须重跑完整验证清单。

**验证方式**：本地 `docker compose -f deploy/docker-compose.yml up -d` 起最小服务 + MySQL 8.4 冒烟通过；M0.5 目标环境的 3 节点部署与冒烟按 ADR-0021 / ADR-0024 验证。

**关联文档**：`08`、`14`、`27`、`28`；ADR-0021、ADR-0024。

---

### ADR-0006 代码托管与 CI/CD（L0）

**状态 / 日期**：已评审（总裁最新裁决更新）/ 2026-12-05。**层级 / 阶段**：L0 / M0.5。

**背景与约束**：总裁最新裁决：**代码托管完全弃用 CNB，只留 GitHub 单一 monorepo；CI 用 GitHub Actions；镜像用 `ghcr.io`**。该裁决取代 v1.0 依据章程 7.4 写下的旧双平台口径；章程原文由责任角色另行同步。章程 5.1 要求 DevOps 骨架 M0.5 先出、M9 补全；5.2 要求"编译 → 单测 → 接口冒烟 → 镜像构建"进 CI；目标服务器不编译（纪要 C-06）。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | GitHub monorepo 一份真相源、无跨仓库同步；Actions 的 workflow/缓存/Marketplace 生态最完整，与 `mvnw`、Testcontainers、镜像构建天然衔接；`ghcr.io` 与 Actions 登录/推送凭据同源，镜像 tag 直接用 commit SHA，可追溯到唯一提交。 |
| 竞品 | ① CNB：已被总裁完全弃用，不再作为候选；② Gitee：国内访问快但协作与 Actions 生态不匹配，不采用；③ GitLab SaaS：免费额度低于 GitHub，不采用；④ 自建 GitLab/Jenkins：运维成本超出学习项目；⑤ 双平台并存：配置与评审记录分散，已被裁决否定。 |
| 是否开源 | GitHub、GitHub Actions、`ghcr.io` 均为**商业 SaaS 服务**（非开源软件）；Git 仓库内容与构建脚本由本项目掌控，可随时导出完整历史与镜像。额度与条款以官网实时为准。 |
| 是否继续维护 | 截至 2026-12 GitHub Actions 与 `ghcr.io` 均正常运营并持续迭代；章程 7.4 记录的历史额度数值仅作参照，**时效性与当前额度待验证**（V-08）。 |
| 社区资源 | 英文：GitHub Docs、Actions Marketplace、海量开源 workflow 示例、`ghcr.io` 官方文档；中文：GitHub Actions 中文教程丰富；国内访问速度与内网拉取连通性需实测（V-13）。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| GitHub 单一 monorepo + Actions + `ghcr.io` | 一份真相源、生态最大、SHA 可追溯 | 国内访问与内网拉取需验证 | **采用（总裁裁决）** |
| 旧双平台并存方案 | 曾兼顾国内访问 | 配置分散、已被裁决取代 | **弃用** |
| CNB 独立托管 | 国内快 | 与裁决直接冲突 | 弃用 |
| Gitee / GitLab SaaS / 自建 | 各有特点 | 生态/额度/运维不匹配 | 否 |

**结论**：**GitHub 单一 monorepo**（文档与代码同仓）；`main` 保护分支只接受 PR；短生命周期分支 `feat/`、`fix/`、`chore/`、`docs/` 合并即删；合并前由 GitHub Actions 跑 CI（编译 → 单测 → 接口冒烟 → 镜像构建）；PR 逐行 review；用 `v0.x.0` tag 发布并同步 `CHANGELOG.md`；口令/Token 走平台 Secrets；镜像推到 `ghcr.io`，tag 为 commit SHA（`sha-<短SHA>`），禁止只依赖 `latest`。**部署阶段补充**：`deploy/k3s/` 维护 Deployment/Service 清单，CI 注入 `IMAGE_TAG`（短 SHA），平台 Secrets 生成 `imagePullSecrets` 与运行期 K8s Secret，清单只引用 secret 名；**部署触发机制已由运维与架构联合评估定稿：采用 Argo CD 拉取式 GitOps**（集群内只读 Git 凭据拉取 `deploy/k3s/` 清单，无需公网入站）；CI 推送式仅作备选，启用前须补安全评审（见 `14` §4、ADR-0024、V-14）。

**代价**：国内访问速度可能低于国内平台；内网能否拉取 `ghcr.io` 尚未验证，失败会影响 M0.5 门禁；单一平台无平台级冗余，但完整 Git 历史与镜像可由本地重建；部署触发链路未定稿，`14` 需在评估后同步改写。

**回退方案**：若 `ghcr.io` 不可达，先按 ADR-0024 的回退方案评估镜像同步方式并新增 ADR，**不得静默改回已弃用的双平台口径**；构建步骤尽量收敛到 Dockerfile + 平台无关 shell 脚本，Secrets 只引用平台变量；本地保留完整 Git 历史可从任一副本重建。

**验证方式**：M0.5 一次提交触发 GitHub Actions 全流程通过；镜像 tag 为 commit SHA 且推送 `ghcr.io` 成功；仓库内无明文口令；目标机拉取 `ghcr.io` 镜像成功一次；`14` §4 已落笔 Argo CD 拉取式 GitOps 联合结论；Argo CD 同步与回滚演练列为待验证项（V-14），未实测不得写"已通过"。

**关联文档**：`08`、`14`、`20`、`27`、`28`；ADR-0005、ADR-0024。

---

### ADR-0007 关系数据库（L0）

**背景与约束**：章程 3.1 含 MySQL 分库，表结构/索引归 DBA 在 M3 `05` 产出；本 ADR 只定类型与基线版本。总裁裁决写"MySQL 8.x"，需结合 2026-12 维护事实收敛到具体版本。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | MySQL 8.4 LTS 是当前 8.x 唯一受支持 LTS（8.4.13，2026-10）；InnoDB、utf8mb4、事务与参照项目数据模型契合；容器镜像成熟，初始化脚本简单；中文资料极多。 |
| 竞品 | ① **MySQL 8.0：已于 2026-04-30 EOL，禁止新项目使用**；② MySQL 9.7 LTS（2026-04 GA）：新一代 LTS，生态与教程尚少；③ PostgreSQL 18：社区治理、特性强，但与参照业务模型/分库资料差异大；④ MariaDB：兼容性细节差异，增加学习成本。 |
| 是否开源 | MySQL Community Edition 为 **GPLv2**；企业版/HeatWave 为商业许可。本项目使用社区版。 |
| 是否继续维护 | 8.4 LTS：Premier 至 2029-04-30、Extended 至 2032-04-30；季度补丁；8.0 仅 Oracle 云上延续到 2027-04 的过渡性安全补丁，社区版已 EOL。 |
| 社区资源 | 英文：dev.mysql.com 官方文档、MySQL 论坛；中文：MySQL 中文手册、DBA 社区、谷粒商城参照资料中关于 SPU/SKU 与分库的丰富笔记。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| MySQL 8.4 LTS | 受支持至 2032、资料多 | 需确认驱动兼容 | **采用** |
| MySQL 8.0 | 教程最多 | **已 EOL（2026-04）** | 否 |
| MySQL 9.7 LTS | 新 LTS | 生态资料少 | 否 |
| PostgreSQL / MariaDB | 特性/治理 | 偏离参照模型 | 否 |

**结论**：采用 **MySQL 8.4 LTS** 容器化，统一 `utf8mb4` + InnoDB；项目内写"MySQL 8.x"时一律指 8.4 LTS。分库分表归 L1/L2 与 M3 `05`，本次不拍板。

**代价**：`caching_sha2_password` 认证插件与老客户端不兼容；8.4 移除/弃用了若干旧参数与特性（如部分认证插件、旧 `NO_AUTO_CREATE_USER` 模式），需按官方升级说明调整初始化脚本；排序规则与老版本差异需校验。

**回退方案**：若某依赖只支持 8.0，短期可用 8.0.46 容器做过渡，但必须在 `05`/`08` 标注"临时、已 EOL、需限期升级"；换 PostgreSQL 需另开 ADR 并评估迁移成本。

**验证方式**：M0.5 容器启动成功、建库建表脚本可执行、最小服务完成一次读写与事务回滚验证。

---

### ADR-0008 远程调用：OpenFeign（L1）

**背景与约束**：微服务间需同步调用（商品↔库存↔订单）；Spring Cloud 2026.0.0 的 OpenFeign 模块已随列车 GA；不引入 Dubbo 等 RPC 体系。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 声明式接口 + 注解即可完成服务间 HTTP 调用，天然与注册中心、负载均衡、熔断集成；Cloud 2026.0.0 中 Feign 已升级到 13.14，`@SpringQueryMap` 支持嵌套对象查询参数；学习成本远低于手写 RestClient + 服务发现。 |
| 竞品 | ① Spring `RestClient` / `WebClient` + `@LoadBalanced`：更轻量、官方新推，但无声明式契约，重复代码多；② Dubbo：性能高、治理强，但引入新协议栈，偏离 Spring Cloud 学习路线；③ Retrofit / OkHttp：与 Spring Cloud 服务发现集成弱。 |
| 是否开源 | Spring Cloud OpenFeign 与 Feign 均为 **Apache 2.0**。 |
| 是否继续维护 | 截至 2026-12 随 Cloud 2026.0.0（2026-11-20）GA，模块 5.1.0，活跃维护；OSS 支持至 2027-12-31。 |
| 社区资源 | 英文：Spring Cloud OpenFeign 官方参考文档、GitHub Issues；中文：Spring Cloud 教程中 Feign 章节极多；需注意 Boot 4 时代中文资料可能仍基于旧版。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| OpenFeign 5.1.0 | 声明式、生态整合好 | 接口契约需人工对齐 | **采用** |
| RestClient/WebClient | 官方新推、轻量 | 重复代码多 | 备选 |
| Dubbo | 性能/治理 | 偏离路线 | 否 |
| Retrofit | 成熟 | 集成弱 | 否 |

**结论**：采用 **Spring Cloud OpenFeign 5.1.0**（BOM 管理）；统一超时、重试、日志级别与降级回退配置；接口定义在调用方模块，服务端 controller 实现同一契约。

**代价**：接口签名变更需双端同步，缺少强契约校验（可在 L2 引入 Spring Cloud Contract 或 OpenAPI 校验）；Feign 默认不传某些请求头，需显式配置拦截器传递 traceId/鉴权信息；过度使用会使调用链不透明。

**回退方案**：若 Feign 与 Boot 4.2 出现阻塞兼容问题，改用 `@LoadBalanced RestClient` + 自建轻量接口封装；调用点集中在 service 层，迁移成本可控。需新增 ADR 记录。

**验证方式**：M4 起在两个最小服务间完成一次 Feign 调用 + 超时降级验证；`dependency:tree` 确认 Feign 13.14。

---

### ADR-0009 注册中心 + 配置中心：Nacos（L1）

**背景与约束**：章程 3.1/6.1 要求注册发现与配置中心；本地开发用单机 Docker/Compose，M0.5 目标环境 Nacos 在 k3s 外的 LXC 中（见 ADR-0022）；Nacos 3.x Server 需 Java 17+，与 JDK 25 匹配。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 一个组件同时解决服务注册、健康检查与动态配置，减少运维组件数；支持命名空间/分组隔离 dev/test/prod；配置热更新免重启；控制台中文友好；3.3.x 已适配 Spring Boot 4.0 客户端与 Jackson 2/3。 |
| 竞品 | ① Eureka：纯注册中心，配置需配 Spring Cloud Config，组件更多；② Consul：注册+配置+DNS，但中文资料少、本地部署较重；③ Spring Cloud Config + Git：配置方案成熟但无注册能力、无热更新体验；④ Kubernetes Service/ConfigMap：M0.5 已有 k3s，但 K8s 原生能力不承担业务注册/配置中心职责（见 ADR-0023），ConfigMap 只放非敏感部署配置。 |
| 是否开源 | **Apache License 2.0**（alibaba/nacos）。 |
| 是否继续维护 | 截至 2026-12 活跃：3.3.1（2026-11-27），3.3 线 2026-10-29 起；2.5.5（Java 8 兼容线）同期发布；未公布 EOL。 |
| 社区资源 | 中文：nacos.io 官网中文文档、电子书《Nacos 架构与原理》、阿里开发者社区大量实战文章，中文资料是同类中最丰富的；英文：GitHub README、官方英文站；社区活跃（Star 3.3 万+）。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Nacos 3.3.x | 注册+配置一体、中文资料强 | SCA 适配需实测 | **采用** |
| Eureka + Config | Spring 原生 | 组件多、无热更新体验 | 否 |
| Consul | 功能全 | 中文资料少 | 否 |
| K8s Service/ConfigMap | 云原生 | 二期才用 | 否 |

**结论**：采用 **Nacos 3.3.x**（Server 与 Console 用 Java 17+ 镜像）；`namespace` 按 dev/test/prod 隔离，服务发现与配置的 namespace 必须分别配置；配置加载用 `spring.config.import=nacos:...`，不依赖 `bootstrap.yml`。**风险前置**：Spring Cloud Alibaba 公开线（2025.1.x）适配 Boot 4.0.x / Cloud 2025.1.x，适配 Cloud 2026.0 的版本**待验证**；M2 前若验证不通过，按 ADR-0003 回退方案处理。

**代价**：需额外部署 Nacos Server（单机 dev 模式仅适合学习）；3.x 的安全配置（鉴权 token、控制台与引擎拆分）必须显式配置，否则有暴露风险；若走 SCA 适配，存在依赖树冲突风险；配置加密需外部 KMS 或自行实现。

**回退方案**：短期用 Nacos 2.5.5（Java 8 基线但可在 JDK 25 上运行客户端）+ 原生 SDK；若 SCA 完全不可用，注册发现暂用 Spring Cloud 原生 DiscoveryClient 静态配置、配置用环境变量，待适配成熟再切回。所有回退须新增 ADR。

**验证方式**：M4 完成"服务注册→控制台可见→改配置→客户端热更新"闭环；验证鉴权开启后未授权访问被拒绝。

---

### ADR-0010 网关：Spring Cloud Gateway（L1）

**背景与约束**：统一入口、路由、鉴权前置；Cloud 2026.0.0 中 Gateway 5.1.0 已 GA；Nginx 只做最外层反向代理（见 ADR-0018），不承担微服务路由。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 与 Spring Cloud 生态原生集成，自动对接服务发现；断言/过滤器链可覆盖路径、Header、限流、鉴权、重写；非阻塞模型并发能力强；5.x 同时提供 WebFlux 与 MVC 两版，MVC 版对习惯 Servlet 栈的学习者更友好；2026.0.0 中新增 MVC WebSocket 支持与 LocalResponseCache。 |
| 竞品 | ① Netflix Zuul 1/2：已停止维护/生态萎缩，不推荐；② Kong / APISIX：性能强、插件多，但引入 Lua/etcd 运维栈，偏离 Java 学习路线；③ Nginx 纯路由：无服务发现与 Java 过滤器链；④ 自建 Servlet 转发层：重复造轮子。 |
| 是否开源 | **Apache License 2.0**。 |
| 是否继续维护 | 截至 2026-12：5.1.0（2026-11-20）随 Cloud 2026.0.0 GA；4.3.x 的 OSS 支持已于 2026-06 结束；活跃维护，OSS 支持至 2027-12-31。 |
| 社区资源 | 英文：Spring Cloud Gateway 官方参考文档、GitHub 源码与 Issue；中文：Spring Cloud 网关教程极多；5.x 新特性（MVC 版、WebSocket）中文资料较少，以官方发布说明为准。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Spring Cloud Gateway 5.1.0 | 生态原生、双栈可选 | 非阻塞调试门槛 | **采用** |
| Zuul | 老资料多 | 停止维护 | 否 |
| Kong / APISIX | 性能强 | 运维栈重、偏离路线 | 否 |
| Nginx 纯路由 | 简单高性能 | 无服务发现/Java 治理 | 否 |

**结论**：采用 **Spring Cloud Gateway 5.1.0**，一期优先 WebFlux 版（与 Cloud 生态最匹配），如团队调试成本过高可在 L2 切 MVC 版并记录 ADR；网关承载统一鉴权、路由、链路 ID 透传，**不承担 BFF 聚合职责**（见 ADR-0019）。注意 2026.0.0 修复了 WebSocket 同源与响应缓存泄露等 CVE，必须使用 5.1.0 及以上。

**代价**：WebFlux 的响应式调试与异常传播对学习者不友好；转发头默认不信任不可信代理，需显式配置；网关为单实例（学习验证环境非生产 HA，见 ADR-0023，可接受）；LocalResponseCache 需谨慎配置避免缓存敏感响应。

**回退方案**：若响应式模型阻塞开发，切 Gateway MVC 版（同列车内）；极端情况用 Nginx 静态路由 + 服务直连临时绕开，须新增 ADR 并说明鉴权补偿方案。

**验证方式**：M4 起验证路由转发、鉴权拦截、服务发现动态刷新、WebSocket（若启用）与 forwarded headers 行为。

---

### ADR-0011 缓存：Redis（L1）

**背景与约束**：商品详情、首页分类、会话与验证码需要缓存；章程 3.2 二期涉及缓存击穿与分布式锁（锁方案见 ADR-0016）。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 数据结构丰富（String/Hash/List/Set/ZSet/Stream），既能做缓存也能做会话、限流、队列；生态与 Spring Boot 集成成熟；本地开发用单机 Docker 启动极快，目标环境在 k3s 外的 LXC 中（见 ADR-0022）。 |
| 竞品 | ① Valkey：Linux 基金会旗下、BSD 3-Clause、API 兼容 Redis 7.2 分叉，许可证更宽松，云厂商支持好；② Memcached：仅 KV、无持久化与数据结构，能力不足；③ Caffeine（本地缓存）：无共享语义，不能替代分布式缓存；④ Hazelcast / Ignite：偏计算网格，学习成本高。 |
| 是否开源 | **许可证重大变化**：Redis 7.2 是最后一个 BSD-3-Clause 版本；7.4 起为 RSALv2 / SSPLv1；**8.0 起增加 AGPLv3** 作为第三选项。8.x 是"source-available + AGPLv3"而非纯 BSD 开源，需在合规台账登记。 |
| 是否继续维护 | 截至 2026-12 活跃：8.12（2026-11-22）；8.0 线 EOL 2026-12-01、8.2 安全维护至 2030-09-01、7.2/7.4 安全维护至 2029-12-01；发布节奏约每季度一个 minor。 |
| 社区资源 | 中文：Redis 中文文档（redis.cn）、《Redis 设计与实现》、大量缓存穿透/击穿/雪崩实战文章；英文：redis.io 官方文档、Redis University；Stack Overflow 活跃度极高。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Redis 8.x | 生态最成熟、资料最多 | AGPLv3/SSPL 许可变化 | **采用（登记许可）** |
| Valkey | BSD 许可、API 兼容 | 中文资料较少、生态迁移中 | 备选 |
| Memcached | 简单快 | 无数据结构/持久化 | 否 |
| Caffeine | 本地极低延迟 | 非分布式 | 仅作二级缓存 |

**结论**：采用 **Redis 8.12 容器化**用于缓存与会话；在合规台账登记 AGPLv3/RSALv2/SSPLv1 许可事实；应用侧只使用标准 Redis 命令，不依赖 Redis Stack 专有模块，以便必要时切换 Valkey。缓存 key 规范、过期与穿透/击穿策略在 L2 与 M6 细化。

**代价**：许可证不再是宽松 BSD，若未来对外提供 Redis 服务需法务评估；8.0 线已 EOL，必须锁 8.12 或后续受支持版本；需要单独考虑持久化和内存容量规划；Redisson 等客户端对 RESP3 的支持需实测。

**回退方案**：若合规不能接受 AGPLv3/SSPL，切 **Valkey**（BSD-3-Clause，兼容 Redis 7.2 API），通过 Docker 镜像替换 + 客户端配置变更完成；需重跑缓存与锁相关用例。禁止回退到已 EOL 的 Redis 6/7.0。

**验证方式**：M6 前验证容器启动、基本读写、过期、缓存预热与失效；记录 `redis-cli info server` 版本。

---

### ADR-0012 搜索：Elasticsearch（L1）

**背景与约束**：商品搜索需要全文检索、中文分词与分析聚合；章程 3.1 明确 ES 落地；一期学习环境 ES 在 PVE VM 中承载（总裁直接裁决，见 ADR-0022），本地开发仍可用容器。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 基于 Lucene，倒排索引 + 分析器 + 聚合能力成熟；与 Spring Data Elasticsearch 集成；中文分词可装 IK 插件；学习资料（含谷粒商城参照）极其丰富。 |
| 竞品 | ① OpenSearch：Apache 2.0、基金会治理、AWS 托管，无 copyleft，但 API 与 ES 9 已分叉多年，迁移需测试；② Solr：成熟但生态热度下降；③ Meilisearch / Typesense：轻量易用，但复杂聚合与分析能力弱；④ 数据库 `LIKE` + 全文索引：无法满足学习与分析需求。 |
| 是否开源 | **许可证需注意**：默认下载发行版为 **Elastic License 2.0（ELv2，非 OSI 开源）**，限制将其作为托管服务对外提供；源码另有 **AGPLv3 / SSPL** 选项（自 8.16 起）；客户端库为 Apache 2.0。 |
| 是否继续维护 | 截至 2026-12 活跃：9.5.7（2026-11-23）；Elastic 策略为主要版本维护 30 个月或下一大版本 GA 后 18 个月，9.x 维护至约 2027-10-15、8.x 至 2027-01-15；约每季度一个 minor。 |
| 社区资源 | 中文：Elastic 中文文档、IK 分词器中文资料、谷粒商城 ES 专题笔记；英文：elastic.co 官方文档、Discuss 论坛、GitHub；社区活跃。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Elasticsearch 9.5.x | 能力最强、资料最多 | ELv2 许可限制 | **采用（登记许可）** |
| OpenSearch 3.x | Apache 2.0 | 与 ES 9 分叉，资料少 | 备选 |
| Solr | 成熟 | 热度下降 | 否 |
| Meilisearch | 轻量 | 能力不足 | 否 |

**结论**：采用 **Elasticsearch 9.5.x** 容器化，配合 Kibana 做索引调试；在项目合规台账记录"默认发行版为 ELv2，源码可选 AGPLv3，本项目为内部学习用途、不对外提供搜索托管服务"；IK 分词器版本必须与 ES 9.5 严格匹配（**待验证**是否有兼容构建）。

**代价**：许可证不是纯开源，若未来商业化需重新评估；单机内存占用较高（需限制 JVM heap）；IK 分词器等插件必须与小版本对齐；ES 9.x 的 API 与老教程（7.x/8.x）有差异。

**回退方案**：若插件兼容或许可不可接受，切 **OpenSearch 3.x**（Apache 2.0），使用兼容 REST API 的客户端封装层隔离差异；需重跑索引与搜索用例并新增 ADR。

**验证方式**：M6 验证容器启动、索引创建、IK 中文分词、商品数据同步与搜索结果；记录 ES 版本与插件版本。

---

### ADR-0013 消息队列：RabbitMQ（L1）

**背景与约束**：订单创建、库存扣减、支付回调通知需要异步解耦与延迟队列（二期关单）；章程 3.1 明确 RabbitMQ。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | Exchange/Queue/Binding 模型灵活，支持直连、主题、扇出与延迟消息（TTL + 死信或插件）；管理 UI 直观；Spring AMQP 集成成熟；本地开发用单机 Docker 启动快，目标环境在 k3s 外的 LXC 中（见 ADR-0022）。 |
| 竞品 | ① Kafka：高吞吐日志流，适合大数据场景，但对学习项目的队列/确认/重试语义过重；② RocketMQ：阿里系、事务消息强，但运维组件多且 SCA 绑定版本；③ ActiveMQ：老牌但生态热度下降；④ Redis Stream：轻量但缺成熟管理界面与生态。 |
| 是否开源 | **MPL 2.0**（RabbitMQ Server）；管理插件与客户端库亦为开源许可，商业支持由 Broadcom 提供。 |
| 是否继续维护 | 截至 2026-12 活跃：4.4.1（2026-11-16）；4.4 社区支持至 2027-07-31、4.3 至 2027-01-31；4.2/4.1/4.0 社区支持均已结束。约每 6 个月一个 minor。 |
| 社区资源 | 中文：RabbitMQ 中文文档、Spring AMQP 中文教程、"延迟队列/死信队列"实战文章极多；英文：rabbitmq.com 官方文档、GitHub；社区活跃。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| RabbitMQ 4.4.x | 队列语义完整、资料多 | 4.4 社区支持期约 1 年 | **采用** |
| Kafka | 高吞吐 | 运维重、语义不符 | 否 |
| RocketMQ | 事务消息 | 组件多 | 否 |
| Redis Stream | 轻量 | 生态/管理弱 | 否 |

**结论**：采用 **RabbitMQ 4.4.x** 容器化（含 management 插件）；一期用于异步解耦与模拟支付回调，二期用于延迟关单；消息必须带全局唯一业务 ID 并消费端幂等。注意 4.3 起元数据存储已切换为 Khepri（Raft），单机学习无影响。

**代价**：需要维护 Exchange/Queue 声明与绑定关系；消息可靠投递需生产者确认 + 消费者 ACK + 重试策略，代码量增加；4.4 社区支持至 2027-07，需在支持期内升级；Erlang 运行时镜像较大。

**回退方案**：若 RabbitMQ 不可用，短期用 Redis Stream 承载简单队列（需丢掉延迟消息与部分确认语义），或改用数据库表 + 定时扫描；均需新增 ADR 并重跑异步链路测试。

**验证方式**：M7 验证消息发布/消费、ACK、失败重试与幂等；M8 验证延迟队列关闭超时订单。

---

### ADR-0014 限流熔断：Sentinel（L1）

**背景与约束**：章程 3.2 二期要求限流与降级；总裁清单明确 Sentinel；与 Nacos 规则数据源配合。Sentinel 发布节奏偏慢，需如实登记风险。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 以"资源"为粒度在进程内做 QPS/并发/线程数限流、熔断降级、系统自适应保护；Dashboard 可视化规则与监控；支持 Java/Go/C++/Rust 多语言，但核心与控制台以 Java 为主；与 Nacos 数据源结合可做规则热更新。 |
| 竞品 | ① Resilience4j：轻量函数式库、Spring Cloud CircuitBreaker 默认集成（Cloud 2026.0 中升到 2.4.0），但无控制台与规则热更新体验；② Hystrix：已停止维护；③ Service Mesh sidecar（Istio/Envoy）：可保护未进入进程前的流量，但超出本项目范围；④ Spring Cloud Gateway 内置 RequestRateLimiter：仅网关层。 |
| 是否开源 | **Apache License 2.0**。 |
| 是否继续维护 | 截至 2026-12：最新稳定版 **1.8.10（2026-05-21）**；1.8.9 为 2025-10-17、1.8.8 为 2024-06-05，节奏偏慢但仓库仍在维护；未公布 EOL。Spring Cloud Alibaba 2025.1.x 已在 2026-07 将托管版本升到 1.8.10。 |
| 社区资源 | 中文：Sentinel 官方中文 Wiki、阿里云开发者社区大量限流实战文章，中文资料质量高；英文：GitHub README、官方 Wiki；Stack Overflow 问答量中等。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Sentinel 1.8.10 | 控制台+规则热更新、中文资料强 | 发布节奏慢、SCA 适配待验证 | **采用** |
| Resilience4j 2.4.0 | 轻量、官方 CircuitBreaker 集成 | 无控制台 | 备选（可叠加） |
| Hystrix | 老资料多 | 停止维护 | 否 |
| Mesh sidecar | 前置防护 | 超范围 | 否 |

**结论**：采用 **Sentinel 1.8.10**，一期只在核心接口（下单、搜索）埋点，规则先本地 JSON + Dashboard 管理；二期接 Nacos 数据源做规则持久化。**若 SCA 无法适配 Cloud 2026.0，改用 Resilience4j（已被 Cloud 2026.0 官方集成，版本 2.4.0）承担熔断，限流用 Gateway 过滤器**，并新增 ADR。

**代价**：1.8.x 版本长期未大版本升级，适配 Spring Boot 4.2 的 Spring MVC/RestClient 适配器需实测；规则默认存内存，重启丢失，必须做持久化；控制台本身需单独部署；进程内限流无法挡住未进入应用的恶意流量。

**回退方案**：切 Resilience4j + Gateway RequestRateLimiter（见上）；保留业务侧限流接口抽象（`RateLimiter` 门面），避免代码直接耦合 Sentinel API。

**验证方式**：M8 验证 QPS 限流触发、熔断降级返回、规则热更新与重启持久化。

---

### ADR-0015 分布式事务：Seata（L1）

**背景与约束**：章程 3.2 二期涉及下单分布式事务与库存锁定/解锁；总裁清单明确 Seata；一期的下单链路先用本地事务 + 消息补偿。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 提供 AT（自动补偿）、TCC、SAGA、XA 多种模式；AT 模式对业务代码侵入低，适合学习项目；可与 Nacos 注册/配置集成；中文资料丰富。 |
| 竞品 | ① 本地事务 + 消息队列最终一致性：实现简单、无额外组件，但需自行处理补偿与幂等；② TCC 自研：一致性可控但代码侵入大；③ Atomikos/JTA XA：性能低、Spring Cloud 场景不友好；④ 不改、接受不一致：不可接受。 |
| 是否开源 | **Apache License 2.0**；项目目前为 **Apache Seata (Incubating)**，尚在孵化器，未毕业。 |
| 是否继续维护 | 截至 2026-12 活跃：Apache 发布目录登记 2.6.0-incubating（2026-01-28）；2.7.0 于 2026-09～11 经历多轮发布投票（最终 GA 状态**待验证**）。从源码构建需要 JDK 8+，部分 Maven 发布流程需 JDK 21+。 |
| 社区资源 | 中文：seata.apache.org 中文文档、阿里开发者社区大量 AT 模式实战；英文：Apache 邮件列表、GitHub Issues；社区活跃但孵化期发布流程较长。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Seata AT | 低侵入、中文资料多 | 孵化期、版本待验证 | **采用（二期落地）** |
| 本地事务 + MQ | 简单 | 补偿逻辑自研 | 一期方案 |
| TCC 自研 | 可控 | 侵入大 | 否 |
| JTA XA | 标准 | 性能/体验差 | 否 |

**结论**：架构上确定采用 **Seata AT 模式**作为二期分布式事务主方案；一期先用本地事务 + RabbitMQ 最终一致性保证主链路可运行。**具体版本不由本 ADR 写死**：以 Spring Cloud Alibaba 适配矩阵的 Seata 版本为准（当前 SCA 2025.1.x 对应 Seata 2.5.0，2.7.0 是否已 GA 待验证），在 M8 前以 L2 ADR 追加锁定。Seata Server 需 undo_log 表与独立部署。

**代价**：引入 Seata Server 与 undo_log 表，运维与数据模型复杂度上升；AT 模式存在全局锁竞争，高并发下性能下降；孵化期依赖版本可能与 Boot 4.2 / Cloud 2026.0 不匹配；需要额外的异常与回滚测试矩阵。

**回退方案**：若 Seata 无法接入，回退到"本地事务 + 可靠消息 + 幂等消费 + 定时对账"的最终一致性方案（即一期方案的强化版），保证下单不出现脏数据；回退须新增 ADR 并由测试工程师验证一致性用例。

**验证方式**：M8 验证正常提交、异常全局回滚、库存不超卖、undo_log 清理；记录实际使用的 Seata 与 SCA 版本。

---

### ADR-0016 分布式锁：Redisson（L1）

**背景与约束**：章程 3.2 二期缓存击穿与库存并发控制需要分布式锁；一期不做秒杀，但要预留实现路径。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 提供 `RLock`（Watchdog 自动续期）、`RReadWriteLock`、信号量、限流器、分布式集合等；API 与 Java `Lock` 类似，学习曲线平缓；支持单机/主从/哨兵/集群；4.7+ 支持 Java 21+ 虚拟线程与 Redis 8/Valkey。 |
| 竞品 | ① `SET NX EX` + Lua 自研：可控但需自行处理续期、误删、可重入，学习项目易踩坑；② ZooKeeper/Curator 锁：CP 语义强但需额外组件；③ 数据库行锁/乐观锁：简单可靠，但高并发下 DB 压力大；④ Redis 官方 Redlock 算法：争议较大，Redisson 提供 MultiLock 实现。 |
| 是否开源 | 社区版 **Apache License 2.0**；**Redisson PRO** 为商业许可（额外支持与高级特性）。本项目只用社区版。 |
| 是否继续维护 | 截至 2026-12 活跃：4.8.0（2026-10-02），约每 1～2 个月一个 minor；4.7 引入虚拟线程与 Redis 8/Valkey 支持；无 EOL 公布。 |
| 社区资源 | 中文：Redisson 中文文档与大量分布式锁踩坑文章；英文：redisson.org 官方文档、GitHub；Stack Overflow 活跃。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Redisson 4.8.x 社区版 | Watchdog/可重入/API 友好 | PRO 商业边界需区分 | **采用** |
| SET NX EX + Lua | 无依赖 | 自研风险高 | 否 |
| Curator/ZK 锁 | 强一致 | 额外组件 | 否 |
| DB 乐观锁 | 简单 | DB 压力大 | 作为补充 |

**结论**：采用 **Redisson 4.8.x 社区版**作为分布式锁实现；只使用 `RLock` 与 `tryLock(wait, lease, TimeUnit)` 显式租约，Watchdog 仅用于短临界区；库存扣减同时保留数据库乐观锁作为最终防线。锁的 key 规范、超时与防误删在 L2/M8 细化。

**代价**：依赖 Redis 可用性，Redis 故障会影响锁获取；Watchdog 续期在长 GC/网络分区下有风险，必须设置最大持有时间；社区版不支持 PRO 的高级监控与 SLA；比自研 `SET NX` 多一个客户端依赖。

**回退方案**：若 Redisson 与 Redis 8 的组合出现兼容问题，退回 `SET NX EX` + Lua 脚本（按 ADR-0011 切 Valkey 时同样适用），或改为数据库乐观锁 + 消息队列串行化；须新增 ADR 并压测验证。

**验证方式**：M8 验证锁互斥、可重入、超时释放、并发下单不超卖；记录 Redisson 与 Redis 版本组合。

---

### ADR-0017 对象存储：SeaweedFS / 阿里云 OSS（L1）

**背景与约束**：商品图片、文件需要对象存储；章程 3.1 含对象存储，3.3 不接真实支付/物流；总裁清单写"MinIO/阿里云 OSS"，必须结合 2026-12 维护事实重新评估。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | S3 兼容 API 可让应用侧只依赖一套 SDK；本地用容器即可开发，云端可切阿里云 OSS；图片访问可走 Nginx 静态代理或 OSS 公网域名。 |
| 竞品 | ① **MinIO 社区版：2021 年改 AGPLv3；2025-05 移除控制台；2025-10 起仅源码发布；2025-12 进入维护模式；2026-02 README 标注"不再维护"；2026-04 仓库归档；2026-09 从 Docker Hub 下架——截至 2026-12 不可选用**；② SeaweedFS：Apache 2.0、活跃（4.47，2026-09-14）、Go 实现、单机可跑；③ Garage：AGPLv3、Rust、轻量但生态较小；④ RustFS：Apache 2.0、新星项目、迭代中；⑤ Ceph RGW：成熟但运维极重。 |
| 是否开源 | SeaweedFS **Apache 2.0**；Garage AGPLv3；RustFS Apache 2.0；MinIO 社区版 AGPLv3 但**已停止维护**；阿里云 OSS 为**商业按量计费服务**（非开源）。 |
| 是否继续维护 | SeaweedFS 活跃（2026-09 仍有 4.47 发布）；阿里云 OSS 持续运营；MinIO 社区版**维护已终止**，官方转向 AIStor Free/Enterprise（专有许可，Free 限单节点 10 TiB 且仅开发测试）。 |
| 社区资源 | 中文：MinIO 中文资料曾很多但已失效；SeaweedFS 中文资料较少（以 GitHub README 与英文文档为主）；阿里云 OSS 中文文档非常完善；S3 SDK 通用资料丰富。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| SeaweedFS（本地） | Apache 2.0、活跃、S3 兼容 | 中文资料少 | **采用（本地）** |
| 阿里云 OSS | 免运维、中文文档好 | 商业计费、需账号 | **可选（云端）** |
| MinIO 社区版 | 曾经最流行 | **已归档/下架/停止维护** | **禁止选用** |
| Garage / RustFS / Ceph | 各有特点 | 生态/运维不匹配 | 否 |

**结论**：一期本地开发环境采用 **SeaweedFS（S3 兼容模式）**容器；预留阿里云 OSS 作为可选的"云端存储"实现，二者通过统一的 `ObjectStorage` 接口 + S3 SDK 切换（endpoint/bucket/凭证走配置与 Secrets）。**明确不采用 MinIO**：其社区版已停止维护且镜像下架，任何"照旧教程装 MinIO"的做法在 M0.5/M6 阶段门不予通过。

**代价**：SeaweedFS 中文资料少，需自行验证 S3 API 覆盖（桶策略、版本控制等）；切换 OSS 需处理凭证与网络差异；S3 SDK 抽象层需自研少量代码；MinIO 相关旧教程必须过滤。

**回退方案**：若 SeaweedFS 不满足需求，短期用本地文件系统 + Nginx 静态目录（仅开发），或直接用阿里云 OSS；替换只动 `ObjectStorage` 实现，不动业务代码。禁止回退到 MinIO 镜像（即使 quay.io 仍有旧副本）。

**验证方式**：M5/M6 验证图片上传、读取、删除与 URL 访问；记录实际 endpoint 与存储实现；确认仓库与部署脚本中无 MinIO 镜像引用。

---

### ADR-0018 反向代理 / 静态资源：Nginx（L1）

**状态 / 日期**：已评审（v1.1 补注，结论不变）/ 2026-12-05。**层级 / 阶段**：L1 / M0.5～M3。

**背景与约束**：uni-app H5 构建产物需要静态托管；部署需要统一入口与 HTTPS 终止位置；M0.5 不引入 K8s Ingress，最外层入口边界见 ADR-0025。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 静态文件服务与反向代理性能高、内存占用低；配置语法直观，适合学习；与 Docker Compose 集成简单；可承担 gzip、缓存头、HTTPS 终止和前端 history 路由 fallback。 |
| 竞品 | ① Caddy：自动 HTTPS 配置更友好，但中文资料少、生态小；② Apache HTTP Server：模块多但配置更重；③ 直接用 Gateway 托管静态资源：可行但浪费 Java 线程且不专业；④ 云 CDN：二期再说，需公网域名。 |
| 是否开源 | **BSD-2-Clause**（NGINX Open Source）；NGINX Plus 为商业订阅。 |
| 是否继续维护 | 截至 2026-12 活跃：1.30.8 stable、1.31.10 mainline（均 2026-11-23）；nginx.org 维护 mainline（奇数）与 stable（偶数）两支，每年 4 月切新 stable 分支，旧分支停止维护；无传统固定 EOL 日期。 |
| 社区资源 | 中文：nginx.org 中文文档、Nginx 中文指南、大量反向代理/静态资源配置示例；英文：官方文档与 Wiki；社区极大。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Nginx 1.30 stable | 稳定、资料最多 | 每年需关注分支切换 | **采用** |
| Caddy | 自动 HTTPS | 中文资料少 | 备选 |
| Apache HTTP Server | 模块丰富 | 配置重 | 否 |
| Gateway 直出静态 | 少一个组件 | 浪费 Java 资源 | 否 |

**结论**：采用 **Nginx 1.30 stable**：对外 80/443 入口，静态托管 uni-app H5 产物（含 `try_files` 支持 history 路由），`/api/**` 反向代理到 Spring Cloud Gateway（k3s Service/NodePort `30080`）；一期不引入 HTTPS 证书自动化（本地自签或明文），二期再评估 Caddy/证书方案。

**v1.1 补注（ADR-0025 / 纪要 C-09，结论不变）**：目标环境以 **Nginx LXC 为唯一最外层入口**；k3s 安装时带 `--disable traefik --disable servicelb` 禁用内置 Traefik 与 ServiceLB，不设双入口、不发生证书与 Header 语义分裂。该口径为**运维对齐架构师意见形成的共识**（纪要 C-09），并非总裁单方裁决；总裁已批准纪要 M-03/M-04（含本 ADR 文案）。日后若改用 Traefik，须新增 ADR 并更新本条，不得在此处直接改结论。

**代价**：多一层网络跳转，需统一转发真实 IP 与 Header；Nginx 配置改动需 reload；stable 分支每年更替，需关注官方安全公告；静态资源与前端构建产物的发布需纳入 CI。

**回退方案**：若本机资源紧张，开发期可让 Gateway 直接托管静态目录（仅 dev），生产语义仍以 Nginx 为准；换 Caddy 需重跑静态与代理用例并新增 ADR。

**验证方式**：M0.5/M3 验证 H5 产物可访问、刷新子路由不 404、`/api/**` 经 Nginx LXC 正确转发到 Gateway `30080` 且客户端 IP / Header 透传；确认 `kubectl get deploy -A` 中无内置 Traefik / ServiceLB 工作负载（V-16）。

**关联文档**：`08`、`14`、`27`、`28`；ADR-0010、ADR-0025。

---

### ADR-0019 BFF 层方案（L1）

**背景与约束**：总裁裁决 R-03/R-04：一期只做 Web 端（uni-app H5 输出），多端分期；后端需 BFF 处理多端登录、推送、支付回调差异。本 ADR 只定架构方案，不承担产品经理的多端需求文档职责。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | BFF（Backend For Frontend）把"面向 UI 的聚合与适配"从领域服务中剥离：登录态差异（Web Cookie vs App Token vs 小程序 code2session）、推送通道差异、支付回调验签与路由差异都收敛到独立层；前端拿到裁剪后的 DTO，减少请求数与字段冗余；独立部署，不污染领域服务。 |
| 竞品 | ① 网关聚合（Spring Cloud Gateway 自定义 Filter/内置聚合）：省一个服务，但网关会混入业务逻辑、路由规则膨胀，且难以做复杂编排与事务；② 前端直接调各微服务：最快，但多端差异散落在前端，重复且难维护；③ GraphQL BFF：查询灵活，但引入新查询语言与 N+1 治理成本，超出学习范围；④ Node.js BFF：与前端同语言，但增加技术栈与运维复杂度。 |
| 是否开源 | 独立 BFF 服务基于 **Spring Boot 4.2.x（Apache 2.0）** 自建，无额外开源/商业许可；若后续引入 GraphQL（Java 版）也是 Apache 2.0，但本次不采用。 |
| 是否继续维护 | 作为本项目自研服务，随项目生命周期维护；依赖的 Spring Boot 4.2.x 维护状态见 ADR-0002。无上游 EOL 风险。 |
| 社区资源 | 英文：Spring 官方 Gateway/Cloud 文档、Sam Newman 的 BFF 模式论述、微服务聚合层实践文章；中文：BFF 模式介绍文章较多，落地示例以 Node.js 为主；Java BFF 可复用 Spring 全部资料。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| 独立 BFF 服务 | 隔离多端差异、可独立演进 | 多一个服务与部署单元 | **采用** |
| 网关聚合 | 少一个服务 | 网关混入业务逻辑 | 否（仅保留简单路由） |
| 前端直调微服务 | 最简单 | 多端差异散落 | 否 |
| GraphQL / Node BFF | 灵活 | 新语言/新栈 | 否 |

**结论**：采用**独立 BFF 服务**（Spring Boot 4.2.x，注册到 Nacos，经 Gateway 路由），一期只实现 Web H5 所需的最小能力：聚合首页/详情接口、统一登录态解析与错误码映射；为多端预留 `clientType` 维度与登录/推送/支付回调的适配接口，且各端 DTO 与适配实现必须相互隔离，避免某一端技术栈变化波及 Web 与其他端；但**不实现 App/小程序/鸿蒙的具体逻辑**（由产品经理的需求文档分期定义）。网关只做路由与横切，不做业务聚合。

**代价**：多一个服务需要部署、监控与联调；BFF 容易演变成"万能聚合层"，必须限定其只做 UI 适配与编排，不下沉领域规则；一期多端预留代码会有一部分暂时无消费者；需要为每个端维护 DTO 映射与安全边界。

**回退方案**：若一期资源不足，可暂时把 BFF 能力合并到 Gateway 的简单 Filter 中（仅限首页聚合与登录态透传），但必须在多端启动前拆出独立服务并新增 ADR；禁止让领域服务直接感知 `clientType` 的业务分支长期存在。

**验证方式**：M4/M7 验证 H5 通过 BFF 获取聚合数据、登录态解析正确、`clientType` 适配接口可被替换；确认领域服务不出现多端条件分支。

---

### ADR-0020 虚拟化平台：Proxmox VE（L0）

**状态 / 日期**：已评审（总裁 D-07）/ 2026-12-05。**层级 / 阶段**：L0 / M0.5。

**背景与约束**：目标机为单台 R7 4800H（8 核 16 线程）/ 32G / 512G + 2T SSD / 单有线网卡，只做部署与测试，编译外移（纪要 C-06）；需在同一物理机上承载 k3s VM 与中间件 LXC/VM；章程 4.3 允许部署基础设施前置到 M0.5；总裁 D-07 裁决按**安装时最新稳定版本**，不锁定具体版本号。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 单平台集成 KVM 全虚拟化、LXC 系统容器、软件定义存储/网络、Web UI、备份与集群 HA；ISO 安装 + APT 滚动升级，便于把一台机器切成「k3s 节点 + 中间件节点」；AMD-V/SVM 需在 BIOS 开启（未验证，V-17）。 |
| 竞品 | ① VMware vSphere/ESXi（商业授权）；② Microsoft Hyper-V（Windows Server 生态）；③ XCP-ng；④ oVirt；⑤ Incus（Apache-2.0，系统容器 + VM 管理器）。竞品 2026-12 版本/维护状态未逐一核实，仅作候选登记，不作为结论依据。 |
| 是否开源 | **是，AGPL-3.0**（PVE 代码）；企业订阅是支持服务而非功能解锁（S1/S2/S3）。 |
| 是否继续维护 | 活跃。查询时 9.3（2026-11-25）为最新稳定线，基于 Debian 13.8 / Linux 7.0 / QEMU 11.1 / LXC 7.0 / ZFS 2.4；9 线受支持、8 线 2026-08-31 结束（S2/S3）。官方 FAQ 对 PVE 9 的 EOL 写 `tba`，仅承诺至少与对应 Debian 安全支持期相当，**具体 EOL 待核实**。 |
| 社区资源 | 官方 Wiki/FAQ/论坛（S2 称社区 25 万+成员）、Proxmox Backup Server / Datacenter Manager 生态、官方培训与视频；中文以官方论坛中文板块及国内技术博客为主（规模待核实）。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Proxmox VE（安装时最新稳定大版本） | KVM + LXC 一体、AGPL-3.0、资料充足 | 单物理机无故障域隔离；EOL `tba` 待核实 | **采用** |
| ESXi / Hyper-V | 成熟、企业生态 | 商业授权、偏离开源学习路线 | 否 |
| XCP-ng / oVirt | 开源 | 运维与中文资料成本更高，未核实 | 否（仅登记） |
| Incus | Apache-2.0、轻量 | 与本方案 KVM + LXC 一体化管理不匹配 | 否（仅登记） |

**结论**：选 **Proxmox VE**，**安装时以最新稳定大版本为准**；2026-12-05 查询到的 9.3 仅为参照，不写死为唯一目标。安装后记录 `pveversion -v` 精确输出与来源（D-07/V-15）。禁止在 PVE 宿主直接跑 Docker（见 ADR-0022）。

**代价**：宿主要预留资源（v1.3 统一基准：宿主保留 4G，不再按旧口径约 3G）；单盘无 RAID、单网卡，PVE 集群 HA 在 M0.5 不启用；AGPL-3.0 若二次分发需履行源码义务（本项目内部使用）；现场已实测 AMD-V/SVM 开启、PVE 9.3.1 / Debian 13 / 内核 7.0.14-30-pve，磁盘健康与 2T 盘初始化由运维继续确认。

**回退方案**：若目标机不支持 AMD-V/SVM 或安装失败，暂停 VM 拓扑并按章程 4.3 回到 Docker/Compose 方案，新增 ADR 记录，不得把失败环境写成 M0.5 通过；若大版本安装异常，退到同线上一稳定大版本并记 ADR。

**验证方式**：PVE 安装成功；`egrep '(vmx|svm)' /proc/cpuinfo` 有输出；`pveversion -v` 记录版本；`free -h` / `pvesh` 实测资源并与 v1.3 统一基准（total 30Gi / available 28Gi、客机约 21.5G + 宿主 4G ≈ 25.5G、缓冲约 2.5G）比对；硬件层 SVM 与内存已实测，3 节点部署与压力验证仍未执行（V-12 部分闭环）。

**关联文档**：`08`、`26`、`27`、`28`；ADR-0021、ADR-0022。

---

### ADR-0021 容器编排：轻量 k3s（L0）

**状态 / 日期**：已评审（总裁 D-05/D-07）/ 2026-12-05。**层级 / 阶段**：L0 / M0.5。

**背景与约束**：总裁裁决将 PVE → k3s **提前到 M0.5**，并明确 **3 台 k3s VM（1 server + 2 agent）为门禁**，`kubectl get nodes` 三节点 Ready 为验收条件；虚拟多节点是**验收条件**而非仅验证项。这取代 `27` §4.1/§6.1 C2 的"先起 1 个 server、多节点仅验证"建议，冲突处以总裁裁决为准。HA/多活仍在章程 3.3 范围外。D-07 要求安装时最新稳定版本，不锁具体版本号。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 单二进制 <70MB，server/agent 同二进制；默认 SQLite，内置 containerd、Flannel、CoreDNS、Traefik、ServiceLB、local-path-provisioner 等且可 `--disable`；API 与上游 Kubernetes 完全一致，manifest/Helm/kubectl 可复用；最低 Server 2C/2G、Agent 1C/512M（不含工作负载，S8）；适合在 32G 上做 3 节点调度演练。 |
| 竞品 | ① `kubeadm` 标准 K8s：控制面组件分散、搭建成本高；② RKE2（SUSE，偏生产合规）；③ k0s；④ MicroK8s；⑤ Docker Compose：无调度与声明式 API；⑥ 托管 EKS/GKE/AKS：与本机目标不符。②③④ 的 2026-12 版本/维护状态**待核实**，不作为结论依据。 |
| 是否开源 | **是，Apache-2.0**（k3s 仓库 LICENSE，S7）；SUSE/Rancher 提供可选商业支持，开源版无付费墙。CNCF Sandbox 状态为二手资料，**待官方核实**。 |
| 是否继续维护 | 活跃。查询时最新 release v1.37.3+k3s1（2026-12-02，对应上游 K8s v1.37.3），docs.k3s.io 页面 2026-12-04 更新；升级遵循上游版本倾斜策略，**禁止跨 minor 升级**。**k3s 自身固定 EOL 未公布，endoflife.date 无对应页面（404），上游 K8s 1.37 支持窗口未在本次核实，均为待核实，不得写死**。 |
| 社区资源 | 官方文档 docs.k3s.io（架构/安装要求/HA/升级）、GitHub Issues/Releases、Rancher Slack；中文以 `docs.k3s.com.cn` 与社区博客为主（覆盖度待核实）。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| k3s 3 台 VM（1 server + 2 agent） | 声明式 API、可演练调度、OCI 镜像与 kubectl 通用 | 内存压力更大（v1.3 基准：server 4G + 2×worker 4G = 12G）；单 server 控制面无 HA | **采用（总裁门禁）** |
| 先起 1 个 server、多节点仅验证（`27` 建议） | 内存压力最小 | 与总裁 3 节点门禁裁决冲突，无法演练调度 | **不采用（已被裁决取代）** |
| kubeadm / RKE2 / k0s / MicroK8s | 更贴近生产或合规 | 搭建/运维成本、版本状态待核实 | 否（仅登记） |
| Docker Compose | 最简 | 无调度与声明式 API | 仅本地开发/回退（ADR-0005） |
| 托管 K8s | 免运维控制面 | 与本机部署目标不符 | 否 |

**结论**：采用 **k3s，安装时最新稳定版本**（v1.37.3+k3s1 仅为 2026-12-02 查询参照，不写死为唯一目标）；M0.5 基线拓扑为 **3 台 VM：1 server + 2 agent**，三节点 Ready 为门禁通过条件。server 默认可调度，agent 承载无状态业务 Pod；HA/多活仍属章程 3.3 范围外，单物理机上的多节点**不构成生产 HA**（见 ADR-0023）。本 ADR **取代 ADR-0005 中"K3s/minikube 二期再说"与"Kubernetes 属二期/M9"的时点表述**；k3s EOL 与上游 1.37 支持窗口保持"待核实"。

**代价**：3 节点比单节点多占内存/CPU（v1.3 统一基准：server 4G + 2×worker 4G = 12G，客机 vCPU 12 / 物理 8 = 1.5×（宿主保留 1 核不计入超分）；三节点实际部署与压力验证仍未执行）；单 server 的嵌入式 SQLite 无控制面 HA，etcd 多 server + 外部 DB 不在范围；升级不可跨 minor；内置 Traefik/ServiceLB 需显式禁用（ADR-0025）；节点上 `docker ps` 看不到 Pod，排障改用 `kubectl`。

**回退方案**：若实测内存无法支撑 3 节点，须先按总裁裁决裁剪中间件规格/复核 v1.3 统一内存基准（客机约 21.5G + 宿主 4G，缓冲约 2.5G），不得单方面把门禁降为 1 节点；如总裁另行撤回 3 节点裁决，再按替代方案（仅 1 个 server 的轻量拓扑）新增 ADR 并重跑 M0.5 验证。安装到不兼容版本时退回安装时上一稳定版并记录精确版本。

**验证方式**：`kubectl get nodes` 显示 3 个节点 Ready；跨节点调度一个最小服务的 2 个副本并验证 Service 可达；`kubectl version` 与安装来源记录归档；升级演练遵守不跨 minor；k3s EOL / 上游 1.37 窗口核实结果写入 V-15。

**关联文档**：`08`、`14`、`26`、`27`、`28`；ADR-0005、ADR-0022、ADR-0023。

---

### ADR-0022 有状态中间件承载边界（L0）

**状态 / 日期**：已评审（总裁裁决取代 `27` 建议）/ 2026-12-05。**层级 / 阶段**：L0 / M0.5。

**背景与约束**：总裁裁决采纳"k3s 承载无状态微服务、中间件在 k3s 外"方向；**ES 直接 VM**（取代 `27` 的"LXC 优先、受限再改 VM"）；D-04 同步确认"LXC 优先 + ES/k3s 节点用 VM"；内存采用总裁 2026-12-05 现场实测复核后的统一基准：实测 total 30Gi / available 28Gi，原运维口径 28G 分配 + 宿主余 4G 作废，改为**客机约 21.5G + 宿主 4G ≈ 25.5G，缓冲约 2.5G；客机 vCPU 12 / 物理 8 = 1.5×，宿主保留 1 核不计入超分）**；禁止在 PVE 宿主直接跑 Docker（S1）。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | LXC（PVE `pct`）共享宿主内核、开销低、秒级启动，与 PVE 网络/存储/防火墙/备份集成，适合 MySQL/Redis/RabbitMQ/Nacos 单实例；KVM VM 独立内核与故障隔离，可自主调整 `vm.max_map_count`、`memlock`、cgroup，适合 k3s 节点与 ES。 |
| 竞品 | ① KVM/QEMU VM（本方案内并存）；② Incus / LXD（Incus Apache-2.0，7.0 LTS 支持至 2031-06）；③ Docker/OCI 应用容器（进程级，适合微服务而非完整 OS）；④ 中间件裸机安装（无隔离、重建成本高）。 |
| 是否开源 | LXC 主体 **LGPLv2.1+**，部分为 GPLv2 / BSD-2-Clause（S10）；PVE 的 `pct` 随 PVE 为 AGPL-3.0；KVM/QEMU 许可证细节未逐一核实（待核实）；Incus Apache-2.0。 |
| 是否继续维护 | LXC 官方页列 6.0 LTS 至 2029-06-01、5.0 至 2027-06-01；PVE 9.3 内置 LXC 7.0，Linux Containers 公告称 LXC/Incus 7.0 LTS 至 2031-06；两处口径不一致，**以 PVE 实际内置版本与 Linux Containers 最新公告为准，LXC 7.0 官方 LTS 页面待核实**。 |
| 社区资源 | linuxcontainers.org 文档/论坛、Proxmox Wiki「LXC vs Docker」FAQ、PVE 中文社区；ES/MySQL 在 LXC/VM 内的实战资料以社区博客为主，质量未核实。 |

| 承载对象 | 结论形态 | 理由 / 风险 |
| :--- | :--- | :--- |
| k3s server / agent（3 台） | **VM（KVM）** | 需运行 containerd/cgroup/Flannel；LXC 需 privileged + nesting，故障域与升级风险高；禁止宿主直跑 Docker |
| MySQL 8.4 / Redis 8.12 / RabbitMQ 4.4 / Nacos 3.3 | **LXC** | 开销低、与 PVE 备份/快照集成好，单实例学习足够 |
| Elasticsearch 9.5.x | **VM（总裁直接裁决，承载不变）** | 隔离 `vm.max_map_count ≥ 262144` / `memlock` / `ulimit`，避免宿主被单中间件改参数；配额 **VM 3G、JVM heap 1.5G（≤ 50% VM 内存，余量留给 Lucene/页缓存）**，heap 需在 VM 内显式固定 `-Xms1.5g -Xmx1.5g` 并实测；**不是 LXC 优先 / VM 兜底** |
| Nginx（H5 静态 + `/api/**` 反代） | **LXC（唯一最外层入口）** | 无状态、资源占用低，见 ADR-0025 / 纪要 C-09 |
| 业务微服务（Gateway / BFF / 领域服务） | **k3s Pod** | 镜像按 SHA 部署，必须走编排层；不直接放 LXC |

**结论**：按上表落位；有状态中间件一律留在 k3s 外，以固定 IP / PVE 网络别名 / Service 无 selector / ExternalName 访问；**禁止在 PVE 宿主直接跑 Docker**。资源采用 v1.3 统一配额（总裁裁决下调，运维按同一基准执行）：

| 组件 | 承载 | 内存 |
| :--- | :--- | :--- |
| PVE 宿主保留 | 宿主 | 4G |
| k3s 控制面 VM | VM | 4G |
| k3s worker-1 VM | VM | 4G |
| k3s worker-2 VM | VM | 4G |
| Elasticsearch | VM | 3G（heap 1.5G） |
| MySQL | LXC | 2G |
| Redis | LXC | 1G |
| RabbitMQ | LXC | 1G |
| Nacos | LXC | 1.5G（heap 768m） |
| Nginx | LXC | 1G |

客机合计约 **21.5G** + 宿主 **4G** ≈ **25.5G**，在实测 available 28Gi 内留约 **2.5G** 缓冲；ES 仍为 VM（总裁裁决不变），heap 固定 1.5G；MySQL 由 2.5G 下调为 2G、Nacos 保持 1.5G，均须按新配额收紧数据库缓冲池与 JVM 参数。3 节点实际部署与压力验证仍未执行，M0.5 必须用 `free -h` / `pvesh` / `kubectl top` 复核（V-12 部分闭环）。

**代价**：VM 比 LXC 多占内存与 I/O，3 节点 + 五中间件按实测 available 28Gi 执行（客机约 21.5G + 宿主 4G），仅余约 2.5G 缓冲，全服务阶段扩容空间有限；LXC 与 VM 两套运维方式需分别备份；LXC 7.0 LTS 口径冲突待核实；ES 整机快照不可替代 ES Snapshot API（数据保护须用后者）。

**回退方案**：若 LXC 内的 MySQL/Redis/Nacos/RabbitMQ 出现内核能力限制，单个改为 VM 并新增 ADR；ES 已直接 VM，不再有"先 LXC 再改"路径；内存超限时**先降副本/JVM heap（含 ES heap 1.5G 下限评估）并新增 ADR**，再考虑加物理内存，**不得擅自取消 3 节点门禁**；禁止因资源紧张改回宿主直跑 Docker。

**验证方式**：PVE 中确认 3 台 k3s VM、4 个中间件 LXC、1 台 ES VM、1 台 Nginx LXC 全部运行；`free -h` / `pvesh` / `kubectl top` 实测与统一配额表（客机约 21.5G + 宿主 4G、缓冲约 2.5G）比对；核对 ES VM 3G / heap 1.5G、MySQL 2G、Nacos 1.5G 实际占用；ES 内核参数在 VM 内生效并用 ES Snapshot API 完成一次备份/恢复演练；LXC 备份恢复演练一次。3 节点部署与压力验证未执行前不得写"已通过"（V-12）。

**关联文档**：`08`、`26`、`27`、`28`；ADR-0007、ADR-0009、ADR-0011～ADR-0013、ADR-0021。

---

### ADR-0023 M0.5 部署基线范围与 HA 界线（L0）

**状态 / 日期**：已评审（总裁 D-01/D-03）/ 2026-12-05。**层级 / 阶段**：L0 / M0.5。

**背景与约束**：章程 3.3 将"生产级高可用集群与多活"列为范围外；总裁裁决将 PVE + 3 节点 k3s 提前为 M0.5 基线，并批准 `27` §7 D-01（预研阶段文档变更要求放宽、可快速迭代）与 D-03（认可"学习验证环境 ≠ 生产 HA"界线）。本 ADR 固化范围措辞，防止把 3 节点误写成生产 HA。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 明确界线后，M0.5 可放心验证编排/镜像/服务发现/配置/回滚链路，同时不越过章程 3.3；措辞统一可避免阶段门上被质疑"已做高可用"。 |
| 竞品 | ① 把 3 节点写成"生产 HA 集群"：与单物理机事实不符，误导后续承诺；② 完全不碰 k3s：违背总裁提前裁决，部署链路到 M9 才暴露问题；③ 只写模糊的"测试环境"：无法界定 SLA 责任。 |
| 是否开源 | 本 ADR 是范围与口径决策，不涉及软件许可；所依赖的 PVE（AGPL-3.0）、k3s（Apache-2.0）见 ADR-0020/0021。 |
| 是否继续维护 | 界线随章程 3.1/3.2/3.3/6/6.1 变更文案生效；相关章程变更已由总裁 D-01/D-03 批准，**由责任角色另行同步**，本文件只声明"已批准、待同步"，不宣称章程已改。 |
| 社区资源 | k3s 官方 HA 文档（S9）明确 HA 需 ≥2 server + 外部数据存储或 embedded etcd；章程 4.3「部署与测试基础设施前置」为直接依据；纪要 C-05 三方口径一致。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| 学习验证环境（3 节点 + k3s 外中间件，非生产 HA） | 提前暴露链路问题、可演练调度与回滚 | 单物理机故障域未隔离，不能承诺 SLA | **采用（总裁门禁）** |
| 宣称 3 节点为生产 HA / 多活 | 表面能力更强 | 与单电源/单网卡/单存储事实冲突，越过章程 3.3 | 否 |
| 维持纯 Docker 单机到二期 | 风险最低 | 违背总裁提前裁决 | 否 |

**结论**：M0.5 目标环境定义为**学习验证环境**：单物理机、单电源、单网卡、单存储；3 台 k3s VM 属同一故障域，**不构成生产 HA、多活或灾备**，不承诺 SLA，不做异地多活与故障域隔离。3 节点是**调度演练与验收条件**（总裁裁决），不是 HA 证明；验收内容为「提交 → GitHub Actions → `ghcr.io` 镜像 → 3 节点 k3s 部署 → 冒烟 → 回滚」链路通。所有文档统一使用"M0.5 基线 / 学习验证 / 非生产"口径，不得把"k3s""虚拟多节点"写成"高可用集群"。PVE 集群 HA、etcd 多副本、监控告警闭环、容量压测与灰度发布仍属范围外。章程变更文案已获总裁 D-01/D-03 批准，由项目经理/运维在各自文档同步；预研阶段文档可快速迭代但仍遵循"先写 ADR 再实施"。

**资源实测口径（v1.3 新增，2026-12-05）**：原按 32GB 标称折算的"28G 分配 + 宿主余 4G"已被总裁裁决作废；现场实测为 **PVE 9.3.1 / Debian 13 / 内核 7.0.14-30-pve，Ryzen 7 4800H 8C16T，SVM 已开启，total 30Gi / available 28Gi / swap 8G，当前 used 约 2.3G**；512G 系统盘为 pve-root 96G + local-lvm thin 348.8G，2T 盘由运维初始化为 `/mnt/guoba-data` 并纳入 PVE 存储 `guoba-data`。统一配额如下（运维按同一基准写入 `08`/`26`，不得另算一套）：

| 组件 | 承载 | 内存 |
| :--- | :--- | :--- |
| PVE 宿主保留 | 宿主 | 4G |
| k3s 控制面 VM | VM | 4G |
| k3s worker-1 VM | VM | 4G |
| k3s worker-2 VM | VM | 4G |
| Elasticsearch | VM | 3G（heap 1.5G） |
| MySQL | LXC | 2G |
| Redis | LXC | 1G |
| RabbitMQ | LXC | 1G |
| Nacos | LXC | 1.5G（heap 768m） |
| Nginx | LXC | 1G |

客机合计约 **21.5G** + 宿主 **4G** ≈ **25.5G**，在 available 28Gi 内留约 **2.5G** 缓冲。**3 台 k3s VM（1 server + 2 agent）仍是 M0.5 不变门禁**，`kubectl get nodes` 三节点 Ready 与跨节点调度验证不得因下调配额而取消。**超分控制目标**：不启用内存超分、不把 swap 当常规内存使用；客机分配总额不得突破 21.5G，宿主保留 4G 不得挤占。**vCPU 基准（与 `08`/`26` 同口径）**：客机合计 **12 vCPU**（控制面 2 + worker 各 2 + MySQL/Redis/ES/RabbitMQ/Nacos/Nginx 各 1），**宿主保留 1 核不计入超分**，客机 12 / 物理 8 = **1.5×**；该比例仅适用于 CPU，内存不得按 1.5× 超分；Argo CD 等平台组件占用计入 k3s worker VM 的 4G 配额，Pod requests/limits 合计逼近单节点配额时先降副本/JVM heap，不得以"先超分后观察"通过门禁。3 节点实际部署与压力验证仍未执行，V-12 仅为部分闭环。

**代价**：与 `27` 原建议（节点数不作门禁）口径不同，需要同步 `08`/`14`/`10`/`17` 的验收描述；按实测 available 28Gi 执行，客机约 21.5G + 宿主 4G ≈ 25.5G，仅余约 2.5G 缓冲，任何规格上调都需实测并经总裁助理裁决统一；低耦合的"非 HA"表述限制了对生产能力的宣传口径。

**回退方案**：若实测资源无法支撑或总裁撤回 3 节点裁决，按 ADR-0021 回退方案新增 ADR 并重跑门禁；任何时候不得在未获总裁批准的情况下把范围扩到生产 HA / 多活。

**验证方式**：M0.5 门禁按 3 节点 Ready + 冒烟 + 回滚通过；文档中抽查"学习验证/非生产 HA"措辞一致性；章程同步状态由责任角色在阶段门出示（本文件只记录"已批准"）。

**关联文档**：`00`、`08`、`10`、`14`、`17`、`26`、`27`、`28`；ADR-0021、ADR-0024。

---

### ADR-0024 k3s 下镜像、Secrets 与回滚链路（L0）

**状态 / 日期**：已评审（总裁 D-05）；**部署触发机制已由运维 + 架构联合评估定稿（Argo CD 拉取式 GitOps）** / 2026-12-05。**层级 / 阶段**：L0 / M0.5。

**背景与约束**：章程 7.4 的 SHA tag、Secrets 不入仓、保护分支原则继续有效；总裁裁决代码托管 GitHub 单一 monorepo、CI 用 Actions、镜像用 `ghcr.io`；目标机在内网单网卡，GitHub Actions Runner 在公网，无法主动连入服务器，故部署触发链路须由运维/架构按"怎么方便便宜"联合确定（总裁明确不裁决技术细节，`28` M-10）。联合评估结论已落在 `14` §4：采用 Argo CD 拉取式 GitOps，CI 推送式仅备选。本 ADR **取代 ADR-0006 中纯 Compose 部署描述**。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 镜像不可变（commit SHA tag）让部署、审计与回滚指向同一提交；k3s 用 containerd 拉取，`imagePullSecrets` 引用 secret 名即可；平台 Secrets → K8s Secret 保持"仓库零明文"；回滚重新 apply 上一成功 SHA 与冒烟脚本一致，易自动化。 |
| 竞品 | ① Argo CD 拉取式 GitOps：无需公网入站，凭据只读可轮换；代价是集群内多跑 Argo CD（运维估算约 1.5GB 内存，已计入 `26` §2.2 资源账）并需维护 GitOps 清单更新提交（`14` §4.2）；② CI 推送式：沿用现有 Actions 语义，但必须打通 VPN/公网入站端口 + 防火墙 + TLS，云端持有写权限凭据，攻击面与安全评审成本显著上升（`14` §4.3）；③ Helm + 值文件：更强参数化，但学习成本更高；④ 直接 `docker compose` 到目标机：与 k3s 基线冲突，仅本地/回退。 |
| 是否开源 | GitHub Actions / `ghcr.io` 为商业 SaaS；Kubernetes Secret、ServiceAccount、containerd 为开源（Apache-2.0 等，具体许可证未逐一核实）；**Argo CD 为 Apache-2.0（本次采用）**。 |
| 是否继续维护 | GitHub Actions / `ghcr.io` 正常运营（额度以官网实时为准）；k3s 维护状态见 ADR-0021；Argo CD 与只读 Git 凭据方案已由运维/架构联合评估并在 `14` §4 定稿；运行时部署仍须 V-14 验证。 |
| 社区资源 | GitHub Docs / Actions Marketplace / `ghcr.io` 文档；k8s 官方 Secret/imagePullSecrets 与 rollout 文档；Argo CD 官方文档与中文 GitOps 实践资料；内网拉取场景资料较少。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| SHA tag + `imagePullSecrets` + K8s Secret + 回滚演练 | 链路可追溯、密钥不入库、回滚可执行 | 内网拉取连通性待验证 | **采用（本 ADR 固定语义）** |
| Argo CD 拉取式 GitOps | 无需入站、声明式同步、凭据只读可轮换、成本最低 | 集群内多跑 Argo CD、需 GitOps 清单提交 | **采用（运维 + 架构联合结论，`14` §4）** |
| CI 推送式 `kubectl apply` | 与现有 Actions 一致 | 需 VPN/入站通道与安全评审，云端持写凭据 | 备选，仅在 Argo CD 无法部署或网络策略变化时启用，启用前须安全评审 |
| Helm 值文件 | 参数化强 | 学习成本高 | 否 |

**结论**：镜像统一为 **`ghcr.io/<owner>/<service>:sha-<短SHA>`**，禁止 `latest` 作为部署 tag；k3s 节点用 containerd 经 **`imagePullSecrets`** 拉取，清单只引用 secret 名；运行期 DB 口令、Redis 密码、Nacos Token 等由 GitHub Actions 从平台 Secrets 生成/更新 **K8s Secret**（禁止写进 ConfigMap、镜像 `ENV` 或仓库）；部署清单集中在 `deploy/k3s/`，`IMAGE_TAG` 由短 SHA 注入；Deployment 配 readiness/liveness 指向 `/actuator/health`，部署后自动冒烟。**回滚 = 取上一成功 SHA 重新 apply 清单 + 跑同一套冒烟**（或 `kubectl rollout undo`；GitOps 场景即回写上一成功 SHA 至 `deploy/k3s/` 清单，由 Argo CD 同步），记录 SHA / 时间 / 执行人。**部署触发机制已联合定稿：采用 Argo CD 拉取式 GitOps**——集群内部署 Argo CD，配置只读 Git 凭据定时拉取 `deploy/k3s/` 清单，`image.tag` 变为 `sha-<短SHA>` 即同步；无需公网入站，不开放服务器端口；镜像拉取凭据另用 `imagePullSecrets`（与 ADR-0025 的 Nginx 入口无关）。**CI 推送式仅作备选**，仅在 Argo CD 无法在 k3s 内部署或网络策略变化时启用，启用前须补 VPN/入站通道安全评审（详见 `14` §4）。本 ADR 取代 ADR-0006 中"纯 Compose 部署"的描述；Compose 仅保留本地开发/回退。

**代价**：内网拉取 `ghcr.io` 可能需代理或同步方案（V-13），尚未验证；Secret 与 Argo CD 只读 Git 凭据轮换、`imagePullSecrets` 更新需脚本化；集群内多跑 Argo CD 占用内存（运维估算，已计入资源账）；备选 CI 推送路径的安全评审尚未开展，不应视为可用；回滚依赖"上一成功 SHA"记录可信。

**回退方案**：若 `ghcr.io` 拉取失败，先在运维评估后引入可达的镜像同步方式并新增 ADR，**不得改回已弃用的旧托管口径**；若 Secret 注入异常，立即停止部署并保留上一成功 SHA 的清单与 Secret 版本；回滚失败时用上一成功 SHA 重建 Deployment/ Secret 并重跑冒烟，仍失败则回退本地 Compose 仅作功能验证（不算 M0.5 通过）；Argo CD 自身不可用时按 `14` §4 备选路径评估，启用 CI 推送前必须完成 VPN/入站安全评审并新增 ADR。

**验证方式**：M0.5 一次提交 → Actions 构建 → `ghcr.io` SHA 镜像 → 3 节点 k3s 拉取成功 → 冒烟通过；`kubectl get secret` 只显示引用名、日志与仓库 gitleaks 扫描零明文；完成一次"上一成功 SHA 重新 apply + 冒烟"回滚演练；Argo CD 在 k3s 内成功部署、只读 Git 凭据可轮换、`image.tag` 变更自动同步并触发冒烟；`14` §4 联合结论已落笔（V-14）。

**关联文档**：`08`、`14`、`20`、`26`、`27`、`28`；ADR-0006、ADR-0021、V-13、V-14。

---

### ADR-0025 网关入口：Nginx + Spring Cloud Gateway（L1）

**状态 / 日期**：已评审（纪要 C-09 共识，总裁 M-03/M-04 批准）/ 2026-12-05。**层级 / 阶段**：L1 / M0.5。

**背景与约束**：ADR-0018 已定 Nginx 为静态资源与最外层反代；ADR-0010 已定 Spring Cloud Gateway 承担路由/鉴权；k3s 默认安装 Traefik 与 ServiceLB，会形成双入口。纪要 C-09 记录运维对齐架构师意见形成共识；总裁已批准 M-03/M-04，但需注意该入口共识**本身不是总裁单方裁决**。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 单一最外层入口使 HTTPS 终止、真实 IP / Header 透传与 H5 history fallback 只有一处语义；Nginx 无状态、可放 LXC，资源占用低；Gateway 经 NodePort `30080` 只对内网暴露；禁用内置组件减少攻击面与排障歧义。 |
| 竞品 | ① k3s 内置 Traefik：可替代 Nginx，但需重评 ADR-0018、证书与 Header 语义，且与已形成的 C-09 共识冲突；② Gateway 直出静态资源：浪费 Java 线程且不专业；③ Caddy / 云 CDN：一期不采用；④ 双入口并存：语义分裂，明确禁止。 |
| 是否开源 | Nginx Open Source 为 BSD-2-Clause，NGINX Plus 商业；Spring Cloud Gateway 为 Apache-2.0；k3s 内置 Traefik/ServiceLB 随 k3s Apache-2.0 发行（禁用不影响许可）。 |
| 是否继续维护 | Nginx 1.30 stable 活跃（1.30.8，2026-11-23；每年 4 月切新 stable 分支）；Gateway 5.1.0 随 Cloud 2026.0.0 GA，OSS 支持至 2027-12-31；k3s 维护状态见 ADR-0021。 |
| 社区资源 | nginx.org 中文/英文文档、Spring Cloud Gateway 官方参考文档、k3s 官方文档的 `--disable` 参数说明；中文实战资料充足。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| Nginx LXC 唯一最外层 + Gateway NodePort 30080 | 单入口、语义一致、成本低 | 多一层跳转、需透传 Header | **采用（C-09 共识，M-03/M-04 已批准）** |
| k3s 内置 Traefik 替代 Nginx | 少一个组件 | 需重评 ADR-0018，双入口语义分裂 | 否（如启用须新增 ADR） |
| Gateway 直出静态 | 少一层 | 浪费 Java 资源 | 否 |
| 双入口并存 | "灵活" | 证书/Header/排障语义分裂 | 明确禁止 |

**结论**：以 **Nginx LXC 为唯一最外层入口**（80/443，H5 静态 + `/api/**` 反代到 Gateway NodePort `30080`）；k3s **安装时带 `--disable traefik --disable servicelb`**，禁用内置 Traefik 与 ServiceLB，不设双入口。Gateway 仍按 ADR-0010 承担路由/鉴权/链路 ID 透传且不做业务聚合；BFF 按 ADR-0019 独立部署且不直接暴露公网。**ADR-0018 结论不变，仅补注本条边界**；若日后改用 Traefik，须新增 ADR 并更新 ADR-0018，不得直接改口径。

**代价**：Nginx 配置改动需 reload；需统一转发真实 IP 与 Header 并实测；禁用内置组件后升级 k3s 时需复查参数仍生效；共识口径与总裁裁决的区分需在评审记录中保留。

**回退方案**：若 Nginx LXC 部署失败，可用 Nginx VM 承载同一角色并新增 ADR；若确需 Traefik，按上条新增 ADR 并更新 ADR-0018、重跑静态与代理用例；不得恢复双入口。

**验证方式**：M0.5 验证 H5 产物可访问、子路由刷新不 404、`/api/**` 正确转发到 `30080`、客户端 IP / Header 透传正确；确认 k3s 中无 Traefik / ServiceLB 工作负载（V-16）。

**关联文档**：`08`、`14`、`26`、`27`、`28`；ADR-0010、ADR-0018。

---

### ADR-0026 Maven 聚合工程与依赖版本管理方案（L0）

**状态 / 日期**：草稿（v1.5 新增，待阶段门评审）/ 2026-12-05。**层级 / 阶段**：L0（工程底座，ADR-0004 的落地细化）/ M4 落地，M0.5 已验证现状作为迁移起点。

**背景与约束**：总裁 2026-12-05 指令"项目应该有个父 pom 来管理所有引用的包，要怎么设计"，已批准派单给架构师。约束来源：`docs/00-项目章程.md` v1.1 §7.4（GitHub 单一 monorepo，docs/services/deploy/tests 同仓）、§6 里程碑（M4 = 父工程 + 网关 + 注册配置中心）、§6.1（L0 构建工具先验证）；`docs/04-技术选型与ADR决策记录.md` §3"所有模块版本必须通过 BOM 管理，子模块禁止手写版本号"、ADR-0002/0003/0004（Boot 4.2.x / Cloud 2026.0.x / Maven 3.10.2 + `mvnw`）；`docs/09-阶段开发与自测记录.md` v0.1 §2、§3（`services/gateway-minimal/pom.xml` 当前直接继承 `spring-boot-starter-parent:4.2.0`，Java 25 / Maven 3.10.2 实测构建与健康端点通过）；`docs/03-系统架构设计.md` v0.1 §3（工程结构与根 POM 骨架）。本 ADR 只定工程版本治理，不改任何工程文件、不提前拍板未实测的组件适配。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | Maven `packaging=pom` 的聚合器可在仓库根一次构建全部模块；同一根 POM 兼作父，可用 `dependencyManagement` 建立唯一版本账本（只声明版本不引入依赖），子模块引用依赖不写 `<version>`，升级只改父 POM；继承 Boot 4.2.0 父级即可获得 Spring 生态版本与插件管理，`import` Cloud BOM 获得列车版本，自有属性承接非生态组件，三层来源清晰可追溯；`mvnw` + 根级 wrapper 配置让本机与 CI 同为 Maven 3.10.2（04 v1.4 已实测本机工具链）。 |
| 竞品 | ① 拆 `guoba-parent` + `guoba-aggregator` 双 POM：职责分离但需同步两份文件，monorepo 下收益有限；② 各服务继续直接继承 Boot parent（现状）：M0.5 最小工程可跑，但多模块后版本散落、升级需逐模块改；③ Gradle 多项目：ADR-0004 已因 DSL/升级成本与 wrapper 复杂度否决；④ Maven 4.0.0-rc：04 §3.1 记录仍为 preview，不用于本项目。 |
| 是否开源 | Maven 与 Maven Wrapper 为 **Apache License 2.0**（与 ADR-0004 一致）；Spring Boot / Spring Cloud BOM 为 **Apache 2.0**；本方案不引入新的商业许可组件。 |
| 是否继续维护 | 截至 2026-12，Maven 3.10.2 为官网 current/latest release（04 v1.4 本机已按官方 SHA512 校验安装并实测 `mvn -version`），3.9.x 为上一稳定线，4.0.0-rc 仍为 preview；Boot 4.2.x 与 Cloud 2026.0.x 维护状态见 ADR-0002/0003，均按 04 §3.1 记录执行，不重复推断 EOL。 |
| 社区资源 | 英文：maven.apache.org 官方文档（多模块、`dependencyManagement`、BOM import、pluginManagement）、Spring Initializr 多模块示例；中文：Maven 多模块实战与 Spring Boot 4 迁移资料较多；`docs/09-阶段开发与自测记录.md` 提供本项目自身的 wrapper 3.3.4 / Maven 3.10.2 实测基线。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| A. 根 `pom.xml` 同时作聚合器与父（packaging=pom + modules + dependencyManagement） | 一份真相源、一次构建全仓、版本集中、与 monorepo 裁决一致 | 根 POM 较长，需用规则约束内容 | **采用** |
| B. 拆 `guoba-parent` 与 `guoba-aggregator` 双 POM | 角色名义上更纯 | 两文件同步成本、新增服务要改两处 | 否 |
| C. 各服务直接继承 `spring-boot-starter-parent`（现状延续） | M0.5 已实测可运行，零迁移成本 | 多模块后版本分散、升级漏改、无法统一 wrapper | 仅作 M0.5 现状，M4 迁移后不再新增此类模块 |
| D. Gradle 多项目 / Maven 4 preview | 构建快或新特性 | ADR-0004 已否决 / 04 §3.1 标注 preview | 否 |

**结论**：采用候选 A，具体规则如下（骨架与目录树见 `docs/03-系统架构设计.md` v0.1 §3.6）：

1. **一个根 POM 两个角色**：根 `guoba:guoba-root:0.0.1-SNAPSHOT`（`packaging=pom`）用 `<modules>` 聚合 `guoba-common` 与 `services/gateway-minimal`；`product`/`order` 只在注释中占位；根同时作为所有模块的 `<parent>`，不另拆 `guoba-parent`。
2. **版本来源三层叠加**：① 继承 `spring-boot-starter-parent:4.2.0`（Spring 生态版本 + Java 基线 + 插件父级管理）→ ② `dependencyManagement` 中 `import` `spring-cloud-dependencies`（`type=pom`、`scope=import`，版本属性示例取 04 §3.1 已记录的 2026.0.0 GA）→ ③ 自有 `properties` 与父 `dependencyManagement` 条目承接 MyBatis-Plus / Knife4j / JWT 等。同一坐标以更靠近子模块的声明为准，冲突用 `./mvnw dependency:tree` 排查。
3. **`dependencyManagement` vs `dependencies`**：前者只声明版本、不引入依赖，是版本账本；后者才把依赖加入 classpath。只有全体模块共用的依赖（如 `lombok`，`optional=true`；将来若抽独立 `guoba-test-support` 且全体共用）才放父 `dependencies`；业务专属依赖留在子模块。测试基类当前放 `guoba-common`，避免把 `guoba-common` 放进父 `dependencies` 造成自依赖环。
4. **子模块规则**：只写自身坐标与依赖，不写 `<version>`、不私配插件版本、不复制 BOM import；新增服务只需在根 `<modules>` 增加一行并继承根 POM；版本升级只改父 POM，非兼容升级按 §8 新增 ADR。
5. **`pluginManagement`**：编译、打包（`spring-boot-maven-plugin`）与 wrapper 插件的版本/配置统一在根 `pluginManagement`；Boot 父级已管理的插件不在根重复写 `<version>`，wrapper 用自有属性锁定 `3.3.4` 并统一 `mavenVersion=3.10.2`（`docs/09-阶段开发与自测记录.md` §2/§3 已用版本），仓库只保留一份 `mvnw`/`.mvn/wrapper/`。

**版本清单（占位项，禁止写死）**：

| 条目 | 状态 | 说明 |
| :--- | :--- | :--- |
| V-02：Spring Cloud Alibaba 对 Boot 4.2 + Cloud 2026.0 的适配（影响 Nacos / Sentinel / Seata） | **占位、实测后确定** | 不在父 POM 写 SCA 版本号，也不写"已适配/不适配"结论；按 §6.2 V-02 在 M2 验证，验证结果新增 ADR |
| MyBatis-Plus 对 Java 25 / Boot 4.2 的兼容性 | **占位、实测后确定** | 不写版本号、不写适配结论；与 `docs/29-电商模式与B2C到C2C演进设计.md` §3.3 租户插件方案在 M4 实测后以 L2 ADR 锁定 |
| Knife4j / JWT 等非 Spring 生态组件 | **占位、实测后确定** | 实际引入时才在父 `properties` 登记版本属性并经 `dependencyManagement` 管理 |

**代价**：根 POM 变长，需靠本 ADR 规则防止业务依赖混入；所有模块升级必须走父 POM，单次改动影响面变大，需 `dependency:tree` 与 CI 全量构建兜底；M4 迁移 `services/gateway-minimal/pom.xml` 时需调整 parent、`relativePath`（`../../pom.xml`）、删除重复插件配置并把 wrapper 提升到根，迁移本身有回归成本，故安排在 M4 而非 M0.5；SCA 与 MyBatis-Plus 的占位意味着父 POM 在实测前不能登记这些组件，相关能力上线时间依赖验证结果。

**回退方案**：若多模块构建出现无法在 M4 解决的 Maven/Boot 4.2 兼容性问题，退回候选 C（各服务直接继承 Boot parent）并保留一份"版本对照清单"人工核对，同时新增 ADR 说明取代关系；禁止长期双轨维护父 POM 与逐模块版本。若须切换构建工具，按 ADR-0004 回退方案新增 ADR 并双轨验证一个迭代后再删 POM。任何回退都不得把 V-02 或 MyBatis-Plus 的占位状态写成已验证结论。

**验证方式**：M4 在仓库根执行 `./mvnw -q clean verify` 构建 `guoba-common` 与 `services/gateway-minimal` 成功（迁移前以 `docs/09-阶段开发与自测记录.md` 的既有通过记录为起点，不重复宣称通过）；`./mvnw dependency:tree` 核对各模块 Spring 版本一致且子模块 pom 无业务 `<version>`；新增一个占位服务模块验证"只改 `<modules>` 不改其他模块版本"；迁移后按 `docs/09-阶段开发与自测记录.md` 的健康端点场景追加自测记录（本文档不回写历史数据）；M2 按 V-02 验证 SCA 适配、M4 验证 MyBatis-Plus 与 Java 25 / Boot 4.2 兼容性，未实测前保持占位。

**关联文档**：`docs/00-项目章程.md` §6/§6.1/§7.4；`docs/03-系统架构设计.md` v0.1 §3；`docs/05-数据库设计.md` v0.1 §2.1；`docs/09-阶段开发与自测记录.md` v0.1 §2/§3；`docs/29-电商模式与B2C到C2C演进设计.md` v0.2 §3.3；ADR-0002、ADR-0003、ADR-0004、§6.2 V-02。

---

## 6. 依赖与风险表

| 编号 | 依赖 / 风险 | 影响 | 应对 | 触发 / 验证时点 | 责任角色 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| D-01 | Spring Cloud Alibaba 无确证版本适配 Boot 4.2 + Cloud 2026.0 | Nacos/Sentinel/Seata/RocketMQ starter 可能无法解析或运行 | M2 前做兼容性验证；失败则走 ADR-0003 回退（原生 SDK 或整体降级列车） | M2 架构门 | 架构师 |
| D-02 | Java 25 Oracle JDK 免费更新仅到 2028-09（NFTC） | 长期许可成本 | 用 Eclipse Temurin 25 等自由发行版容器与本机环境 | M0.5 | 架构师 + 运维 |
| D-03 | MySQL 8.0 已于 2026-04 EOL | 旧教程/旧镜像诱导使用 EOL 版本 | 全项目统一 8.4 LTS，`08`/`05` 中写明版本 | M0.5 / M3 | DBA + 运维 |
| D-04 | MinIO 社区版已归档并从 Docker Hub 下架 | 按旧教程部署会直接失败 | 明确禁用；改 SeaweedFS / OSS；检查部署脚本无 MinIO 引用 | M0.5 / M6 | 架构师 + 运维 |
| D-05 | Redis 8 许可证为 AGPLv3/RSALv2/SSPLv1 | 合规风险（尤其对外提供服务时） | 合规台账登记；不依赖专有模块；保留 Valkey 切换路径 | M2 / M6 | 架构师 |
| D-06 | Elasticsearch 默认 ELv2（非 OSI 开源） | 商业化限制 | 台账登记；内部学习用途；保留 OpenSearch 切换路径 | M2 / M6 | 架构师 |
| D-07 | Sentinel 1.8.10 发布节奏慢、Boot 4.2 适配器未验证 | 限流熔断无法落地 | 用 Resilience4j 2.4.0（Cloud 2026.0 官方集成）兜底；抽象限流门面 | M2 / M8 | 架构师 + 后端 |
| D-08 | Seata 仍为 Apache Incubating，2.7.0 发布状态待验证 | 版本组合不确定 | 一期不上 Seata；M8 前以 L2 ADR 锁定 SCA 适配版本 | M8 | 架构师 |
| D-09 | 多个组件（Nacos 3.3、Redis 8、ES 9.5、MySQL 8.4）均为较新版本 | 中文教程滞后、踩坑成本上升 | 以官方文档为主；M0.5/M4 先跑最小闭环；踩坑写入 `09`/`19` | 各阶段 | 全员 |
| D-10 | L0 未在 M0.5 真跑通 | 环境问题拖到 M9 才暴露 | 按 6.2 清单逐项打勾，未完成不进 M1 | M0.5 阶段门 | 架构师 + 运维 |
| D-11 | 先写代码后补 ADR | 阶段门不通过 | 文档先于代码；评审核对元信息与状态 | 各阶段门 | 项目经理 |
| D-12 | GitHub Actions 当前额度与条款未核实（章程 7.4 历史数值仅作参照） | 流水线限流、门禁失效 | 缓存依赖、控制时长；额度以官网实时为准并记入 V-08 | M0.5 起持续 | 运维 |
| D-13 | 内网目标机拉取 `ghcr.io` 镜像的连通性未验证 | 3 节点部署链路失败 | 先按 V-13 实测；失败由运维/架构评估镜像同步方案并新增 ADR，不回退已弃用口径 | M0.5 门禁前 | 运维 + 架构师 |
| D-14 | BFF 边界失控演变为万能聚合层 | 领域逻辑外泄、多端分支污染 | 代码评审检查 BFF 只做适配/编排；阶段门抽查 `clientType` 分支 | M4 起持续 | 架构师 |
| D-15 | 版本矩阵中标注"待验证"的条目（Boot 4.2 OSS EOL、SCA 2026 线、ES IK 兼容、Seata 2.7 GA、Nginx 分支日期等） | 决策依据不完整 | 在对应阶段开工前完成验证并更新本文件变更记录；未验证不得写死进代码 | M2～M8 | 架构师 |
| D-16 | 前端框架路线变化：产品经理反馈 2026-12 公开资料提示传统 uni-app 的 App 端计划 2027 年初停止常规维护（小程序不受影响，Web / uni-app x 路线需复评，**待验证**） | 若一期 Web H5 输出依赖的 uni-app 路线调整，前端构建与 BFF 适配可能返工 | 一期仅用 uni-app H5 输出且不绑定 App 端能力；App/鸿蒙列**一期之后**（细分为二期小程序先行、三期 App/鸿蒙交付，详见 `25` 第 2 节、`02` 第 4 节）；BFF 按 `clientType` 隔离 DTO 与登录/推送/支付回调适配，降低迁移成本；路线确认后更新 `25`/`02` 并回写本 ADR | M2 前复评、一期之后启动前 | 架构师 + 产品经理 |
| D-17 | 3 节点 + 五中间件按 v1.3 统一基准（客机约 21.5G + 宿主 4G、缓冲约 2.5G；客机 vCPU 12 / 物理 8 = 1.5×）执行；硬件层已实测，但 3 节点部署与压力验证仍未执行 | OOM 或性能不足导致 M0.5 门禁失败 | `free -h` / `pvesh` / `kubectl top` 实测复核；超限先降副本/JVM heap 并新增 ADR，**不得擅自取消 3 节点门禁**；V-12 保持部分闭环 | M0.5 门禁前 | 运维 + 架构师 |
| D-18 | `27` §4.1/§6.1 C2 的节点数建议与总裁 3 节点门禁裁决冲突 | 验收口径分裂、阶段门争议 | 一律以总裁裁决为准，本文件已按 3 节点门禁落笔；`08`/`14`/`10`/`17` 由责任角色同步 | M0.5 门禁前 | 架构师 + 项目经理 |
| D-19 | ES 落位口径：`27` 的"先 LXC、受限再 VM"已被总裁直接 VM 裁决取代 | 内核参数耦合宿主、备份方式误用 | 按 ADR-0022 直接 VM；数据保护用 ES Snapshot API 而非整机快照 | M0.5 起持续 | 运维 + 架构师 |
| D-20 | 部署触发机制已联合定稿为 Argo CD 拉取式 GitOps；剩余风险为集群内只读 Git 凭据轮换与 Argo CD 资源占用（`28` P-Q-02 已闭环） | 凭据泄露或 Argo CD 部署失败导致链路不通 | 按 `14` §4 执行；CI 推送式仅备选且启用前须安全评审并新增 ADR；V-14 验证实际同步与回滚 | M0.5 门禁前 | 运维 + 架构师 |
| D-21 | PVE / k3s 按"安装时最新稳定版"安装，精确版本与 EOL 未核实 | 版本漂移、维护状态无法佐证 | 安装后记录 `pveversion -v` / `kubectl version` 与来源；PVE 9 线 EOL `tba`、k3s 固定 EOL 与上游 1.37 窗口均标待核实（V-15） | M0.5 起持续 | 运维 + 架构师 |
| D-22 | 现场实测可用内存 28Gi 小于标称 32GB（total 30Gi），按 v1.3 统一基准（客机约 21.5G + 宿主 4G ≈ 25.5G，缓冲约 2.5G）执行；全服务阶段若服务副本/数据集增长可能超限 | 内存紧张导致 OOM、ES heap 被挤压或 3 节点门禁失败 | 按统一配额执行、不超分、不依赖 swap；若后续全服务阶段超限，**先降副本/JVM heap（含 ES heap 复核）再考虑加物理内存**，任何规格变更须新增 ADR 并由总裁助理裁决统一基准 | M0.5 门禁前及全服务阶段 | 运维 + 架构师 |

### 6.1 M0.5 L0 验证清单（通过标准）

| 检查项 | 通过标准 | 证据文档 |
| :--- | :--- | :--- |
| JDK 基线 | `java -version` 为 25（Temurin 或同级自由发行版）；最小服务本地与容器内启动 | `08` |
| Spring 版本 | `dependency:tree` 显示 Boot 4.2.x / Cloud 2026.0.x / Framework 7.1 / Security 7.2 | `08` |
| 构建 | 干净环境 `./mvnw -q clean verify` 成功，GitHub Actions 同命令复现 | `08`、`14` |
| 容器编排 | PVE 上 3 台 k3s VM（1 server + 2 agent）；`kubectl get nodes` 三节点 Ready；最小服务 2 副本跨节点调度并 Service 可达 | `08`、`27` |
| 本地开发编排 | `docker compose -f deploy/docker-compose.yml up -d` 起最小服务 + MySQL 8.4（本地/回退路径，非 M0.5 目标环境证据） | `08` |
| 中间件落位 | MySQL/Redis/RabbitMQ/Nacos 在 LXC、ES 在 VM、Nginx 在 LXC；无宿主直跑 Docker | `08`、`26` |
| 数据库 | 建库建表脚本可执行，完成一次读写与事务回滚 | `05`、`08` |
| CI 门禁 | 一次提交触发 GitHub Actions 编译 → 单测 → 接口冒烟 → 镜像构建全通过 | `14`、`10` |
| 镜像标签 | 镜像 tag 为 commit SHA（`ghcr.io/<owner>/<service>:sha-<短SHA>`），未只依赖 `latest`，目标机拉取成功 | `14`、`20` |
| 托管与协作 | GitHub 单一 monorepo 一次 PR 走完 review + CI；一次 tag 发布并更新 `CHANGELOG.md` | `20` |
| 密钥 | 口令 / Token 全部走平台 Secrets 并注入 K8s Secret / `imagePullSecrets`，仓库与日志无明文 | `14`、`20` |
| 部署与回滚 | 3 节点部署后冒烟通过；上一成功 SHA 重新 apply + 冒烟回滚演练成功；入口经 Nginx LXC 转发到 Gateway `30080` | `14`、`10`、`17` |
| 触发链路 | 集群内 Argo CD 以只读 Git 凭据拉取 `deploy/k3s/`，`image.tag` 变 SHA 后自动同步并冒烟；无需公网入站 | `14` §4、ADR-0024、V-14 |
| 资源实测 | 硬件层 `free -h` / `pvesh` 已实测 total 30Gi / available 28Gi、SVM 开启；仍须用 `free -h` / `pvesh` / `kubectl top` 复核 v1.3 统一配额（客机约 21.5G + 宿主 4G ≈ 25.5G、缓冲约 2.5G、ES VM 3G/heap 1.5G、Nacos 1.5G/heap 768m、客机 vCPU 12 / 物理 8 = 1.5×）及 3 节点部署与压力验证；未执行不得判通过（V-12 部分闭环） | `08`、`26` |

### 6.2 待验证项清单（务必在对应阶段闭环）

| 编号 | 待验证内容 | 最晚验证时点 |
| :--- | :--- | :--- |
| V-01 | Spring Boot 4.2.x 的 OSS 支持终止日期 | M2 |
| V-02 | Spring Cloud Alibaba 是否有适配 Boot 4.2 / Cloud 2026.0 的 2026.x 版本 | **M2（阻塞 L1 落地）** |
| V-03 | Nacos 3.3 + SCA 在 Boot 4.2 下的注册/配置实测 | M4 |
| V-04 | Sentinel 1.8.10 对 Spring Boot 4.2 / RestClient 的适配器兼容性 | M8 |
| V-05 | Apache Seata 2.7.0 是否已正式 GA 及其 SCA 适配版本 | M8 |
| V-06 | IK 分词器是否有匹配 Elasticsearch 9.5.x 的构建 | M6 |
| V-07 | Gradle 9.x 最新稳定版本号（仅作候选登记表，不影响本决策） | M2 |
| V-08 | GitHub Actions 当前额度与条款（以官网实时为准；旧双平台额度仅作历史参照） | M0.5 起持续 |
| V-09 | Jakarta EE 12 发布状态及其与 Boot 4.2 的关系 | M2 |
| V-10 | MinIO 旧镜像来源是否仍被任何部署脚本引用（应为零） | M0.5 / M6 |
| V-11 | uni-app App 端 2027 年初停止常规维护的公开说法，及 Web H5 / uni-app x 路线对一期前端输出的影响（产品经理在 `25` 中同步） | M2 前复评 |
| V-12 | **部分闭环（2026-12-05）**：硬件层已实测——SVM 已开启、PVE 9.3.1 / Debian 13 / 内核 7.0.14-30-pve、内存 total 30Gi / available 28Gi / swap 8G / used 约 2.3G；原"28G 分配 + 宿主余 4G"口径作废，统一配额改为客机约 21.5G + 宿主 4G ≈ 25.5G、缓冲约 2.5G。**剩余待验证**：3 台 k3s VM（1 server + 2 agent）实际部署、三节点 Ready 与跨节点调度、`free -h` / `pvesh` / `kubectl top` 按统一配额复核、ES VM 3G/heap 1.5G（`-Xms1.5g -Xmx1.5g`）与 MySQL 2G/Nacos 1.5G（heap 768m）实测、客机 vCPU 12 与 1.5× 超分比实测、压力验证及是否需裁剪规格；**3 节点实际部署与压力验证仍未执行，不得写成"已通过"** | M0.5 门禁前 |
| V-13 | 内网目标机能否从 `ghcr.io` 拉取 SHA 镜像；不通时由运维/架构评估镜像同步方案并新增 ADR | M0.5 门禁前 |
| V-14 | **部署触发链路实测**（联合结论已定稿为 Argo CD 拉取式 GitOps，`14` §4）：验证集群内部署 Argo CD、只读 Git 凭据可轮换、`image.tag` 变 SHA 后自动同步并冒烟；CI 推送备选启用前须补 VPN/入站安全评审。未实测不得写"已通过" | M0.5 门禁前 |
| V-15 | k3s 自身固定 EOL 与上游 Kubernetes 1.37 支持窗口（官方来源）；PVE 9 线 EOL 官方写 `tba` 的具体日期；k3s CNCF Sandbox 官方状态 | M0.5 起持续 |
| V-16 | k3s `--disable traefik --disable servicelb` 安装后确无内置入口工作负载；Nginx LXC → Gateway `30080` 的真实 IP / Header 透传实测 | M0.5 |
| V-17 | 目标机 BIOS 中 AMD-V/SVM 是否开启、PVE 安装后 `pveversion -v` 与磁盘健康（2026-12-05 现场已确认 SVM 开启、PVE 9.3.1 / 内核 7.0.14-30-pve；磁盘健康与 2T 盘初始化仍需运维闭环） | PVE 安装时 |
| V-18 | LXC 7.0 在已安装 PVE 中的实际能力、LXC 备份/恢复演练；ES 在 VM 内 `vm.max_map_count` / `memlock` / `ulimit` 生效与 Snapshot API 备份恢复 | M0.5 / M6 |

> **v1.5 占位口径补充（ADR-0026）**：V-02（Spring Cloud Alibaba 对 Boot 4.2 + Cloud 2026.0 的适配，影响 Nacos / Sentinel / Seata）与 MyBatis-Plus 对 Java 25 / Boot 4.2 的兼容性，在 ADR-0026 的版本清单中一律记为"**占位、实测后确定**"，禁止写死版本号或编造适配结论；V-01～V-18 原条目与状态不变，仅作本补充说明。

---

## 7. 调研重要发现（必须让项目组知悉）

| 发现 | 结论影响 |
| :--- | :--- |
| **MinIO 社区版已停止维护**：2025-12 维护模式 → 2026-02 README 标注不再维护 → 2026-04 仓库归档 → 2026-09 从 Docker Hub 下架；官方转向专有的 AIStor | ADR-0017 明确禁用 MinIO，改 SeaweedFS / 阿里云 OSS；旧教程全部作废 |
| **MySQL 8.0 已于 2026-04-30 EOL** | 总裁说的"MySQL 8.x"收敛到 8.4 LTS；新代码禁止 8.0 |
| **Redis 8 许可证变为 AGPLv3 / RSALv2 / SSPLv1**，7.2 是最后 BSD 版本 | 需合规登记；保留 Valkey（BSD）切换路径 |
| **Elasticsearch 默认发行版为 ELv2（非 OSI 开源）**，源码可选 AGPLv3/SSPL | 需合规登记；保留 OpenSearch（Apache 2.0）切换路径 |
| **Spring Cloud Alibaba 当前公开线适配 Boot 4.0.x，无确证的 Boot 4.2 + Cloud 2026.0 适配版本** | 最大技术风险（D-01/V-02），M2 前必须验证，必要时整体降级列车或用原生 SDK |
| **Sentinel 1.8.10 发布节奏偏慢**（1.8.8→1.8.9 间隔一年多） | 准备 Resilience4j 2.4.0 兜底（Cloud 2026.0 已官方集成） |
| **Seata 仍为 Apache Incubating**，2.7.0 于 2026-10～11 多轮投票 | 不在本 ADR 写死版本，M8 前以 L2 ADR 锁定 |
| **Java 25 的 Oracle 免费更新仅到 2028-09** | 采用 Temurin 等自由发行版，避免许可切换 |
| **Docker Desktop 对大企业收费**，Engine/Compose 仍为 Apache 2.0 | 本机个人许可合规；CI 只用 Engine/Compose |
| **总裁最新裁决代码托管改为 GitHub 单一 monorepo，完全弃用 CNB**；CI 用 Actions、镜像用 `ghcr.io` | ADR-0006 整体改写；ADR-0024 固定 SHA tag / `imagePullSecrets` / K8s Secret / 回滚语义；旧双平台口径全文清除；内网拉取列为 V-13 |
| **总裁裁决 M0.5 以 3 台 k3s VM（1 控 2 工）为门禁**，与 `27` §4.1/§6.1 C2 的"先起 1 个 server、多节点仅验证"建议相反 | 以总裁裁决为准：ADR-0021/0023 已按 3 节点门禁落笔；资源按 v1.3 统一基准客机 vCPU 12（12/物理 8 = 1.5×）/ 客机约 21.5G + 宿主 4G（V-12 部分闭环），3 节点部署与压力验证仍未执行 |
| **总裁直接裁决 ES 用 VM**，取代 `27` 的"LXC 优先、VM 兜底" | ADR-0022 按 VM 落笔，内核参数在 VM 内封闭；数据保护用 ES Snapshot API |
| **总裁 D-07：PVE / k3s 按安装时最新稳定版本，不写死 9.3 / v1.37.3** | ADR-0020/0021 只把上述版本列为查询参照；安装后记精确版本与来源；EOL 一律"待核实"（V-15） |
| **PVE 为 AGPL-3.0、k3s 为 Apache-2.0**，均为活跃维护的开源项目 | 可作为 L0 平台级决策；PVE 9 线 EOL `tba`、k3s 固定 EOL 页面 404，不得编造 |
| **部署触发机制已由运维 + 架构联合定稿**：公网 Actions 无法连入内网单网卡服务器，采用 Argo CD 拉取式 GitOps；CI 推送需 VPN/入站与安全评审，仅作备选（`14` §4） | ADR-0024 固化镜像/Secrets/回滚 + Argo CD 触发实现；实测项保留在 V-14，不写成已通过 |
| **现场实测可用内存 28Gi 小于标称 32GB**（total 30Gi、swap 8G、used 约 2.3G），SVM 已开启 | 总裁授权下调内存口径：原 28G 分配 + 宿主余 4G 作废，统一为客机约 21.5G + 宿主 4G ≈ 25.5G、缓冲约 2.5G（ES VM 3G/heap 1.5G）；3 节点门禁与 ES 直接 VM 不变，V-12 部分闭环，超限先降副本/heap 再加物理内存（D-22） |

---

## 8. ADR 编号规范与模板

| 规则 | 内容 |
| :--- | :--- |
| 编号 | `ADR-NNNN`，四位数字，从 ADR-0001 起按创建顺序递增；编号一经分配不复用、不重排 |
| 粒度 | 一项决策一条 ADR；复合决策必须拆分；L2 允许增量追加 |
| 状态 | 草稿 → 评审中 → 已评审 → 被取代；被取代时新 ADR 必须写明"取代 ADR-XXXX" |
| 归属 | L0/L1 由架构师主笔（L0 联合运维）；L2 由架构师 + 后端 |
| 落位 | 统一追加到本文档，不新开文件；阶段门评审时核对状态与元信息 |
| 引用 | 正文引用章程条款须写明节号（如 6.1、7.4），避免"大家都这么用" |
| 待核实字段 | 已评审但依赖外部实测/官方证据的条目（如 PVE 9 线 EOL、k3s 固定 EOL、V-13 内网拉取），状态保持"已评审"并显式标注"待核实/待验证"；候选不得提前写成结论 |

增量 ADR 模板：

| 字段 | 填写要求 |
| :--- | :--- |
| 编号 / 标题 | `ADR-NNNN` + 一句话决策主题 |
| 层级 / 阶段 / 状态 / 日期 | L0/L1/L2 + 里程碑；状态取四态之一；日期 `YYYY-MM-DD` |
| 背景与约束 | 引用章程条款与当期已确认的需求/环境约束 |
| 五维度调研 | 优势 / 竞品 / 是否开源（许可证）/ 是否继续维护（截至当月状态、最新版、节奏、EOL）/ 社区资源 |
| 候选评估表 | 至少 2 个候选，逐项标注结论与放弃理由 |
| 结论 / 代价 / 回退方案 | 唯一选择；写清成本、锁定点与可执行切换步骤 |
| 验证方式 / 关联文档 | 在哪个里程碑用什么命令或场景验证；关联 `03`、`05`、`06`、`08`、`14`、`20` 等 |

---

## 9. 变更记录

| 版本 | 日期 | 变更人（角色） | 变更内容 |
| :--- | :--- | :--- | :--- |
| v0.1 | 2026-12-05 | 架构师 | 初版：按章程 6.1 建立 L0/L1/L2 三层框架，完成 L0 六项 ADR（Java 17 / Maven / Docker / CI / MySQL 8.0 / 代码托管）；L1/L2 仅占位。 |
| v1.0 | 2026-12-05 | 架构师 | **整份重写**：依据总裁裁决把基线升级为 Java 25 LTS + Spring Boot 4.2.x + Spring Cloud 2026.0.x（连带 Framework 7.1 / Security 7.2 / Jakarta EE 11）；L0 扩为 7 条并修改 JDK/框架/数据库/CI 结论；L1 由占位改为 12 条正式 ADR（ADR-0008～0019）；每条补齐五维度调研、候选表、代价、回退；新增版本矩阵、待验证清单与重大发现；明确禁用 MinIO、MySQL 8.0 已 EOL、Redis/ES 许可登记要求。 |
| v1.1 | 2026-12-05 | 架构师 | **在 v1.0 原文上增量修订**（未覆盖原有内容）：依 `27` §5、`28` v0.2 与总裁最新裁决新增 ADR-0020～0025（PVE、k3s 3 节点门禁、LXC/VM 承载含 ES 直接 VM、M0.5 学习验证环境与 HA 界线、ghcr.io/Secrets/回滚链路、Nginx 唯一最外层入口）；更新 ADR-0005（本地 Compose / M0.5 k3s 由 ADR-0021 取代）、ADR-0006（GitHub 单一 monorepo + Actions + `ghcr.io`，完全弃用 CNB，补部署清单与 Secret 注入）、ADR-0018（补注禁用内置 Traefik，结论不变）；元信息升 v1.1、状态改评审中；同步裁决条目 R-05/R-08～R-14、版本矩阵、ADR 汇总表、风险表 D-12/D-13 与 D-17～D-21、M0.5 验证清单；待验证项保留 V-01～V-11 并新增 V-12～V-18（3 节点 28G 实测、ghcr.io 内网拉取、触发链路评估、k3s/PVE EOL 核实等），一律不写成已通过。**一致性核对**：全文清除旧代码托管双平台口径；04 自身无 JDK 17 / MySQL 8.0 / Redis 7.2 / Nacos 2.3.2 / ES 8.13 / RabbitMQ 3.13 表述，保持 Java 25 / MySQL 8.4 / Redis 8.12 / Nacos 3.3 / ES 9.5 / RabbitMQ 4.4 基线；`08`/`14` 的旧版本漂移不在本文件授权范围，列为待同步项由责任角色处理。 |
| v1.2 | 2026-12-05 | 架构师 | 依据运维 + 架构联合评估（`14` v0.2 §4）把 ADR-0024 的部署触发机制定稿为 **Argo CD 拉取式 GitOps**（集群内只读 Git 凭据、无需公网入站；CI 推送式仅备选且启用前须 VPN/入站安全评审并新增 ADR），同步 R-10、ADR 汇总表 ADR-0024、ADR-0006 结论与验证方式、风险表 D-20、V-14、第 6.1 节验证清单、第 7 节重大发现与第 8 节写作规则；元信息升 v1.2。未改变 PVE/k3s 3 节点门禁、ES 直接 VM、GitHub 单一 monorepo 等既有裁决；V-14 仍为实测项，不写成已通过。 |
| v1.3 | 2026-12-05 | 架构师 | 现场实测复核内存口径：32GB 标称实测 available 28Gi，原 28G 分配+4G 余量作废；下调为客机约 21.5G + 宿主 4G，V-12 部分闭环。同步元信息、R-11、版本矩阵、ADR-0020～0023（ADR-0023 新增"资源实测口径"、ADR-0022 对齐 ES 3G/heap 1.5G 与 MySQL 2G/Nacos 1.5G 并保留 ES 为 VM）、风险表 D-17/D-22、第 6.1 节、V-12、第 7 节；3 节点门禁、ES 直接 VM、Argo CD GitOps 裁决不变，3 节点部署与压力验证仍未执行；按运维 `08`/`26` 同步客机 vCPU 12（宿主保留 1 核不计入超分，12/8 = 1.5×）、Nacos heap 768m 与 ES `-Xms1.5g -Xmx1.5g`。 |
| v1.4 | 2026-12-05 | 架构师 | 按总裁最小开发工具链验证指令，本机实装 Temurin JDK 25.0.5.1+2 LTS（winget `EclipseAdoptium.Temurin.25.JDK`）、Maven 3.10.2（官网 zip + 官方 SHA512 校验，winget 无该包）与 Node.js 最新 LTS 26.14.0/npm 11.21.3（winget `OpenJS.NodeJS.LTS`，nodejs.org 交叉确认）；逐项记录 `java -version`/`javac -version`/`mvn -version`/`node -v`/`npm -v` 真实输出，说明 Node 相对 20 LTS 基线的偏差、Agent shell 旧版 Node 路径遮蔽与不安装 Docker Desktop；新增"M0.5 本地最小开发工具链实测结论"一节，明确最小工程构建/健康端点/中间件与 V-01～V-18 均未在本层闭环；元信息升 v1.4、状态按派单记为草稿。 |
| v1.5 | 2026-12-05 | 架构师 | 按总裁批准的父 POM 派单，在 v1.4 原文上**仅增量追加**：新增 ADR-0026（Maven 聚合工程与依赖版本管理：根 pom 同时作聚合器与父、dependencyManagement 只声明版本、继承 Boot → import Cloud BOM → 自有属性三层来源、pluginManagement、子模块禁写 version），同步 ADR 汇总表、§6.2 占位口径补充与变更记录；元信息升 v1.5，状态沿用 v1.4 实际值"草稿"；V-02 与 MyBatis-Plus 兼容性标记为"占位、实测后确定"，未写死版本号或适配结论；v1.4 实测章节及所有原有内容未删除、未覆盖。 |

---

## M0.5 本地最小开发工具链实测结论（2026-12-05）

> **范围声明**：本节仅验证总裁本机"工具链安装 + 命令可用性"，**不是** Spring Boot 最小工程构建通过证明，也不是 MySQL/Redis/Nacos/ES/RabbitMQ 等中间件或 k3s 部署验证。按总裁裁决：`mvnw clean verify`、Boot 4.2.x 依赖可得性、启动后健康端点 UP 由后端工程师在 `09` 实测；本节未执行这些动作，一律不写"已通过"。未安装 Docker Desktop。

### 1. 安装方式与来源（实测）

| 工具 | 安装方式 / 源 ID | 来源实测信息 | 安装结果 |
| :--- | :--- | :--- | :--- |
| JDK 25 LTS | `winget install --id EclipseAdoptium.Temurin.25.JDK --exact --scope machine --silent --accept-package-agreements --accept-source-agreements --disable-interactivity` | `winget show` 为 Temurin 25.0.5.102，安装包 `OpenJDK25U-jdk_x64_windows_hotspot_25.0.5.1_2.msi`（Adoptium，GPL-2.0 with Classpath Exception）；`winget list` 显示 25.0.5.10002 | 成功；winget 输出"已成功验证安装程序哈希 / 已成功安装"；安装目录 `C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot` |
| Maven 3.10.2 | 官方二进制 zip 手工安装（winget 无 Apache Maven 包：`winget search maven` 未返回 Apache.Maven，`winget show --id Apache.Maven` 提示找不到包） | `https://dlcdn.apache.org/maven/maven-3/3.10.2/binaries/apache-maven-3.10.2-bin.zip`；官网 `.sha512` 为 `a24007fbf26eb885de8ba07c54fa05bb12e97082d16bfcd37283708b9db60232768435a0165ef0ed7c1309af843c11bf797f9959b9ca0a7343b055a165d8761c`，本机 `sha512sum` 输出与之一致 | 成功；解压到 `C:\Users\pc\Tools\apache-maven-3.10.2`；已设置用户级 `JAVA_HOME` 与 `Path`，并在 `C:\Users\pc\bin` 建 `mvn`/`java`/`javac` 包装脚本供 Agent shell 调用 |
| Node.js 最新 LTS | `winget install --id OpenJS.NodeJS.LTS --exact --scope machine --silent --accept-package-agreements --accept-source-agreements --disable-interactivity` | `winget show` 为 26.14.0（安装包 `node-v26.14.0-x64.msi`，发布日 2026-11-30）；nodejs.org 下载页同示 `v26.14.0 LTS`（npm 11.21.3），交叉确认 | 成功；winget 输出"已成功验证安装程序哈希 / 已成功安装"；`winget list` 显示 OpenJS.NodeJS.LTS 26.14.0 |

`JAVA_HOME` 与用户级 `Path` 已持久化写入 Windows 用户环境（JDK bin、Maven bin、Node.js 目录）。WorkBuddy 内置 Agent Bash 的 `PATH` 前置了自带的 Node 22.23.4，因此裸 `node -v` 仍显示 `v22.23.4`；这是 **Agent shell 的路径遮蔽**，不是安装失败。验证 Node 26 须用 `/c/Users/pc/bin/node -v`、`/c/Program Files/nodejs/node.exe -v` 或 `PATH="/c/Program Files/nodejs:$PATH" node -v`。普通 Windows 新开终端按用户 `Path` 解析到 26.14.0。后端工程师已收到同一说明。PowerShell 会话另在 `C:\Users\pc\AppData\Local\Programs\Python\Python314\Scripts` 补了 `java.cmd`/`javac.cmd`/`mvn.cmd` 包装脚本；实测 `Get-Command java,javac,mvn` 均解析到该目录，三条 `-version` 命令输出与下文一致，无需后端再改自身配置。

### 2. 工具版本实测表

| 工具 | 04 基线版本 | 本机实测版本 | 验证命令 | 结论 |
| :--- | :--- | :--- | :--- | :--- |
| Java（JDK） | Java 25 LTS（ADR-0001；自由发行版 Temurin 或同级） | `openjdk version "25.0.5.1" ... LTS`；`OpenJDK Runtime Environment Temurin-25.0.5.1+2` | `java -version` | **一致** |
| javac | 随 JDK 25 LTS | `javac 25.0.5.1` | `javac -version` | **一致** |
| Maven | 3.10.2（ADR-0004；官网当前版） | `Apache Maven 3.10.2 (61b8bc355f4c4325463c22aa9afe4e7811a290f8)`，Java 25.0.5.1 / Temurin | `mvn -version` | **一致** |
| Node.js | 派单所述 04 v1.0 基线为 **20 LTS**；当前 04 正文未将 Node 列为采用技术（ADR-0019 已否决 Node BFF） | `v26.14.0`（LTS，Lithium 线最新 LTS） | `PATH="/c/Program Files/nodejs:$PATH" node -v` | **偏差**（见第 4 节） |
| npm | 无独立基线（随 Node 分发） | `11.21.3` | `PATH="/c/Program Files/nodejs:$PATH" npm -v` | **偏差／无独立基线**（随 Node 26 升级） |

### 3. 真实命令输出（逐项原样记录）

```text
$ java -version
openjdk version "25.0.5.1" 2026-11-17 LTS
OpenJDK Runtime Environment Temurin-25.0.5.1+2 (build 25.0.5.1+2-LTS)
OpenJDK 64-Bit Server VM Temurin-25.0.5.1+2 (build 25.0.5.1+2-LTS, mixed mode, sharing)

$ javac -version
javac 25.0.5.1

$ mvn -version
Apache Maven 3.10.2 (61b8bc355f4c4325463c22aa9afe4e7811a290f8)
Maven home: C:\Users\pc\Tools\apache-maven-3.10.2
Java version: 25.0.5.1, vendor: Eclipse Adoptium, runtime: C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot
Default locale: zh_CN, platform encoding: UTF-8, time zone: Asia/Shanghai
OS name: "windows 10", version: "10.0", arch: "amd64", family: "windows"

$ PATH="/c/Program Files/nodejs:$PATH" node -v
v26.14.0

$ PATH="/c/Program Files/nodejs:$PATH" npm -v
11.21.3

$ node -v            # Agent Bash 默认 PATH（被 WorkBuddy 内置 Node 遮蔽）
v22.23.4
```

### 4. 偏差说明

1. **Node.js 最新 LTS 与 04 v1.0 基线（20 LTS）的偏差**：总裁裁决要求安装"最新 LTS"，2026-12-05 经 nodejs.org 下载页与 winget `OpenJS.NodeJS.LTS` 双向确认，最新 LTS 为 **26.14.0**（26.x 于 2026-10-28 进入 LTS，codename Lithium），本机实测 `v26.14.0` / npm `11.21.3`，相对派单所述 20 LTS 基线跨 6 个大版本。该偏差是**本机前端构建工具链版本偏差**，不改变 04 已拍板的技术栈：后端仍是 Boot 4.2.x / Java 25，ADR-0019 仍否决 Node BFF；不为 Node 新增选型 ADR，除非后续决定把 Node 引入运行时。原 20 LTS 表述由本节实测结论覆盖（仅工具链层，不回写各 ADR 正文）。
2. **Maven 3.10.2 是否存在**：存在。maven.apache.org 下载页把 **3.10.2 标为 Current Maven / latest release**，3.9.16 为上一稳定线，4.0.0-rc-7 仍为 preview；故无版本偏差。winget 源中未找到 `Apache.Maven` 包，改用官网 zip + 官方 `.sha512` 校验安装，并非"装不上"或"退而求其次选旧版"。
3. **JDK 版本记法差异**：winget 包版本写作 `25.0.5.102` / `25.0.5.10002`，Java 运行时版本写作 `25.0.5.1+2`，属同一 Temurin 25.0.5.1 LTS 产品的不同编号规则；以 `java -version` 实测输出为准，符合 ADR-0001 与 D-02 的自由发行版要求。
4. **未安装项**：按总裁裁决，本机未安装 Docker Desktop，也未验证 MySQL / Redis / Nacos / ES / RabbitMQ；Docker Engine/Compose 的本地回退路径（ADR-0005）本轮无实测证据。

### 5. 与后端最小工程验证的衔接

- 本层已就绪的是"本地工具链命令可用"：后端可直接调用 `java`、`javac`、`mvn`（`C:\Users\pc\bin` 包装脚本已指向实装版本）；Node 26 需用第 1 节给出的路径或 PATH 覆盖方式调用。
- **以下项本层未执行，以 `09` 实测为准**：最小 Spring Boot 4.2.x 工程的依赖解析／下载（Boot 4.2.x 依赖可得性）、`mvnw clean verify` 成功、工程启动后健康端点 `/actuator/health` 返回 `UP`。本节不得被引用为这些项的通过证据。
- **后端回报（2026-12-05，仅转述、未由本层复跑）**：backend-minapp 用官方 only-script wrapper 下载 Maven 3.10.2 后，`./mvnw clean verify` 与 `java -jar` 健康检查均已通过；其 JDK 实测路径与本节一致。通过证据与详细输出以 `09` 为准，本节不重复计为通过证据，也不据此修改 V 项闭环状态。
- 本层也不替代 `08`/`26` 的 PVE/k3s、中间件落位与资源实测，不替代 `14` 的 CI/GitOps 验证。
- 若后端在 `mvnw clean verify` 中遇到 wrapper 自动下载 Maven 分发版失败，可先用本机 `mvn -version` 证明 3.10.2 可用，并把 wrapper 下载失败作为问题单回流，不静默改成系统 Maven 后宣称 wrapper 已验证。

### 6. V 项闭环状态（禁止写成已通过）

| V 项范围 | 本层状态 | 说明 |
| :--- | :--- | :--- |
| V-01～V-11 | **未闭环** | 本层只装工具链，未查 Boot 4.2 OSS EOL、SCA 适配、Nacos/Sentinel/Seata/ES IK、Gradle、Actions 额度、Jakarta EE 12、MinIO 引用、uni-app 路线等。 |
| V-12 | **保持部分闭环（非本层证据）** | 硬件层 SVM / PVE / 内存实测由他人完成，本层未复核；3 节点部署与压力验证仍未执行。 |
| V-13～V-16 | **未闭环** | 内网 `ghcr.io` 拉取、Argo CD 同步与回滚、PVE/k3s EOL 核实、入口禁用与 Header 透传均未在本层实测。 |
| V-17 | **保持原状态（非本层证据）** | SVM 开启与 PVE 版本已由现场实测确认；磁盘健康与 2T 盘初始化仍未闭环，本层未涉及。 |
| V-18 | **未闭环** | LXC 能力与备份恢复、ES 内核参数与 Snapshot API 未实测。 |

**结论**：本层闭环的只有第 6.1 节"JDK 基线"中的 `java -version` 为 25 这一子项，以及 Maven 3.10.2 / Node 26.14.0 的安装与命令实测（无对应 V 编号）；**V-01～V-18 无任何一项在本层新增闭环**，最小工程构建、健康端点与中间件验证仍按各自归属推进。

