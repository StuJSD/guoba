# guoba（锅巴）技术选型与 ADR 决策记录

| 文档类型 | 技术选型与 ADR 决策记录 |
| 负责角色 | 架构师 |

> 本章导读
>
> 选型要回答三件事：用什么、为什么用它、放弃别的会付出什么代价。本文给出 guoba 电商系统的技术选型结论及其依据，覆盖业务需求、候选技术、选定方案与约束。全文分四部分：需求、选型方法、逐项技术选型、定版与验证。每项技术结论对应一条 ADR（架构决策记录），编号一经分配保持唯一、顺序固定。
>
> 各项技术选用当时（2026-12）与该技术栈兼容的最新稳定版，具体坐标与兼容约束见第四章。版本与维护状态以 2026-12 公开信息为准，来源可信者标注为定版，其余标注待核实或待验证。

---

## 一、需求

guoba（锅巴）是参照谷粒商城从零搭建的电商系统，目标是一套前台可下单、后台可管理、服务可拆分、能部署到集群的完整商城。系统按真实生产流程推进（立项 → 需求 → 设计 → 开发 → 测试 → 部署），文档覆盖各阶段的选型依据。

### 1.1 前台：用户侧的购物链路

前台购物链路及其对应的技术能力如下：

| 用户动作 | 系统行为 | 对应需求 |
| :--- | :--- | :--- |
| 打开首页、按分类浏览 | 展示分类与推荐商品 | Web 页面、商品服务、分类数据、首页缓存 |
| 搜索商品 | 按关键词全文检索、中文分词、聚合筛选 | 搜索引擎（含中文分词） |
| 看商品详情 | 展示 SPU/SKU、规格参数、价格 | 商品服务、结构化数据模型、详情缓存 |
| 登录注册 | 身份认证、会话保持 | 认证服务、分布式会话 |
| 加购物车、改数量 | 临时存储、并发安全 | 购物车服务、高速读写存储 |
| 提交订单 | 校验价格与库存、生成订单、扣减库存 | 订单服务、库存服务、服务间同步调用、事务一致性 |
| 支付回调、查看订单 | 异步通知、状态流转、幂等 | 消息队列、订单状态机、幂等控制 |
| 多端访问（后续） | 同一套后端适配 Web/App/小程序差异 | BFF 聚合适配层 |

### 1.2 后台：管理侧

管理员要能维护系统、商品、库存、订单与会员：

| 管理域 | 管理内容 |
| :--- | :--- |
| 系统管理 | 用户、角色、权限、菜单 |
| 商品管理 | 分类、品牌、SPU/SKU、规格参数、图片 |
| 库存管理 | 仓库、库存量、库存流水 |
| 订单管理 | 订单查询、状态推进、发货 |
| 会员管理 | 会员信息、收货地址 |

商品域的 SPU/SKU、属性分组、品牌分类关系是整个系统的地基；订单域有明确的状态机；库存域要留流水可追溯。这些领域模型先定义，再谈服务拆分。

### 1.3 从业务链路推导技术需求

前台与后台链路汇总为"业务需要 → 技术能力 → 对应技术"映射表。第三章各项技术选型对应表中的一行或几行：

| 业务需要 | 需要的技术能力 | 对应技术（第三章逐项说明） |
| :--- | :--- | :--- |
| 编写与运行所有服务 | 开发语言、应用框架、微服务基座 | Java、Spring Boot、Spring Cloud |
| 多模块统一管理 | 构建工具、依赖版本治理 | Maven、根 POM + BOM |
| 商品/订单/会员数据持久化 | 关系数据库、分库预留 | MySQL |
| 商品搜索 | 全文检索、中文分词 | Elasticsearch |
| 缓存、会话、验证码 | 高速键值存储 | Redis |
| 图片与文件 | 对象存储 | SeaweedFS / 阿里云 OSS |
| 服务间同步调用 | 声明式远程调用 | Spring Cloud OpenFeign |
| 服务注册与配置 | 注册中心 + 配置中心 | Nacos（经 Spring Cloud Alibaba 接入） |
| 统一入口与路由 | API 网关、鉴权前置 | Spring Cloud Gateway |
| 异步解耦、延迟关单 | 消息队列 | RabbitMQ |
| 限流、熔断、降级 | 韧性治理 | Sentinel |
| 下单跨服务一致性 | 分布式事务 | Seata（二期） |
| 缓存击穿、库存并发 | 分布式锁 | Redisson（二期） |
| 前端静态托管、HTTPS 终止 | 反向代理、唯一外层入口 | Nginx |
| 多端差异适配 | BFF 聚合层 | 独立 BFF 服务 |
| 本机开发、打包运行 | 容器与本地编排 | Docker Engine + Compose |
| 代码托管、构建、镜像 | monorepo、CI、镜像仓库 | GitHub + 目标服务器本地编译 + 内网 Registry 2 |
| 部署目标环境 | 虚拟化、容器编排 | Proxmox VE + k3s |
| 中间件放哪、资源怎么分 | 承载边界、容量规划 | VM/LXC/k3s Pod 分层落位 |
| 配置怎么写 | 配置格式统一 | YAML（`.yml`） |

### 1.4 一期边界与部署目标

- 一期只做 Web 端；多端（App / 小程序 / 鸿蒙）写入需求文档但分期实现，后端用 BFF 预留适配点。
- 一期按多商户架构设计，只挂一个商户（平台自营）：`seller_id` 预埋，一期固定为 `1`。
- 一期只做模拟账务；真实支付、物流留待后续阶段接入。
- 部署目标是学习验证环境，生产 HA 属范围外：单物理机 + Proxmox VE，3 台 k3s VM（1 控 2 工）为验收门禁，中间件放 k3s 外的 VM/LXC
- 入选技术必须能在目标机上真跑起来、有中文或官方文档支撑、许可证可接受，契合学习目标的组件列为主方案。

---

## 二、选型方法

选型不是凭偏好拍板，得有统一的比较尺度。本章给出调研维度、决策时点和版本口径，后面每一项技术都按这套方法走，结论放在一起就能比较、能追溯。

### 2.1 五维度调研法

各项技术按以下五个维度调研，结论以调研事实为依据：

| 维度 | 调研内容 |
| :--- | :--- |
| 优势 | 技术能力、适用场景与长处 |
| 竞品 | 候选技术及其放弃理由 |
| 是否开源 | 许可证是什么，合规登记与商业许可风险状况 |
| 是否继续维护 | 截至 2026-12 的状态、最新版、发布节奏、EOL |
| 社区资源 | 中英文文档、教程、社区活跃度，支撑学习的能力 |

### 2.2 三层决策时点

选型按"什么时候必须定"分三层推进，收窄过早拍板带来的返工：

| 层级 | 决策内容 | 时点 | 本文状态 |
| :--- | :--- | :--- | :--- |
| L0 平台级 | 语言、框架、版本列车、构建工具、容器、托管/CI、数据库、虚拟化、容器编排、承载边界、部署基线、镜像/回滚 | 定方向时，用最小服务真跑验证 | 已定（第三章 3.1、3.2、3.5） |
| L1 架构级 | 远程调用、注册/配置、网关、缓存、搜索、消息、限流、事务、锁、对象存储、反向代理、BFF、入口边界 | 需求确认后、架构设计前 | 已定（第三章 3.3、3.4） |
| L2 组件级 | 具体客户端库、锁与幂等实现、序列化、配置格式、接口文档与测试工具 | 对应业务阶段开工前增量追加 | 已定配置格式，其余后续 |

原则：先定约束再定选型、每个结论都写明代价与回退、能验证的先验证、允许推迟，决策落地时同步补齐文档。

### 2.3 版本口径

每一项的版本结论统一表述为"选用当时（2026-12）与该技术栈兼容的最新稳定版"。这里的"兼容"是硬约束：例如 Spring Cloud Alibaba 官方只声明支持到 Cloud 2025.1.x，因此整个 Spring 基座选用与之兼容的最新稳定组合，以兼容性为首要约束。具体的定版坐标、兼容证据与回退候选见 3.6 与第四章。

---

## 三、逐项技术选型

以下按业务链路分组。每项技术依次给出需求、候选方案、五维度调研、结论、代价与回退方案，各项写成一条独立的 ADR。版本号统一取当时兼容的最新稳定版。

### 3.1 开发语言与工程基座

#### 3.1.1 开发语言：Java（ADR-0001 · L0）

需求。写整个后端所有服务的语言，全项目统一，锁定单一 JDK 版本。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Java | 生态最全、Spring 全家桶原生、资料最多、长期 LTS | 采用 |
| C / C++ | 性能极高 | Web 生态与成熟框架缺位，学习成本与内存安全风险高，偏离电商业务 |
| Python | 开发快、语法简单 | 高并发服务与 Spring Cloud 微服务体系适配度低，参照项目以 Java 为主 |
| Go | 并发模型轻、部署简单 | 与 Spring 技术栈异构，偏离学习目标 |
| C# | 生态成熟 | 偏离参照项目和 Spring Cloud 路线 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 选用当时最新 LTS Java 25（2025-09-16 GA），支持到 2030-09（Premier）/2033-09（Extended）；虚拟线程正式化、结构化并发演进、紧凑对象头、Scoped Values 等现代特性；Spring Boot 支持区间覆盖 Java 25，位于区间中部，起步阶段升级压力低。 |
| 竞品 | Java 21 LTS 寿命短于 25；Java 17 的 Premier 支持已结束；Java 27 属短期版本，基线仅取 LTS；单一语言使构建与排障成本可控。C/C++/Python/Go 的放弃理由见上表。 |
| 是否开源 | OpenJDK 源码为 GPLv2 + Classpath Exception；Eclipse Temurin 等为自由发行版。选用 Temurin 25 等自由发行版，取得长期免费更新（Oracle JDK 25 的 NFTC 免费更新只到 2028-09，之后转商业许可）。 |
| 是否继续维护 | Java 25 处于 Premier Support（至 2030-09-30），季度 CPU/PSU 更新，最新补丁 25.0.5；LTS 每两年一版，节奏稳定。 |
| 社区资源 | OpenJDK 官网、Oracle JDK 文档、Inside Java 博客；中文有 OpenJDK 中文社区与大量 Java 25 新特性解读；主流 IDE 与 CI 镜像均支持。 |

结论。全项目统一 Java 25 LTS，CI/容器基础镜像锁定 Temurin 25 或同等级自由发行版。

代价。需安装 JDK 25；部分旧教程的 JVM 参数与强封装行为存在差异；旧代码生成器可能出现 `InaccessibleObjectException`，需升级依赖或 `--add-opens`。

回退方案。若关键依赖在 Java 25 运行异常，改用兼容依赖或进行相应改写。

#### 3.1.2 应用框架：Spring Boot（ADR-0002 + ADR-0029 · L0）

需求。选一个应用框架承载 monorepo 多模块、容器化、BOM 统一版本与自动配置。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Spring Boot | Starter + 自动配置省样板代码，生态与资料最全，与 Spring Cloud 原生配合 | 采用（版本见下） |
| Quarkus / Micronaut | 启动快、原生镜像友好 | 与 Spring Cloud 生态异构，偏离学习目标 |
| 纯 Spring Framework | 完全可控 | 自动配置收益缺位，成本高 |
| Boot 3.5.x | 资料最多 | OSS 已于 2026-06 EOL，代际落后 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 自动配置 + Starter 大幅降低样权代码；由 BOM 统一管理全部 Spring 依赖版本；Jakarta EE 命名空间与 web 容器由 BOM 传递管理；与 Spring Cloud、Nacos、网关等无缝配合。 |
| 竞品 | Quarkus/Micronaut 云原生友好，生态与本项目 Spring Cloud 路线异构；纯 Spring 手写配置自动化收益缺位；Boot 3.5.x 已 EOL。 |
| 是否开源 | Apache License 2.0。 |
| 是否继续维护 | 活跃维护；所选 4.1.x 线 OSS 至 2027-07-31，企业支持至 2028-07；4.2.x 线虽更新，但受下条兼容约束限制（见 3.1.3 与 3.6）。 |
| 社区资源 | Spring 官方文档、Spring Blog、GitHub Issues、Stack Overflow；中文有 Spring 中文社区、springside4j 及大量迁移文章。 |

结论。采用 Spring Boot，版本取当时与 Spring Cloud Alibaba 兼容的最新稳定版 4.1.3（取代最初意向的 4.2.0）。最初按 R-02 选定 Boot 4.2.x（ADR-0002 原文保留为历史记录），后续因 SCA 适配约束，由 ADR-0029 将工程基线降级为 4.1.3，这是为了换取 Nacos/SCA 可落地，归于外部适配约束，4.2 自身品质保持完好；完整决策链见 3.6。

代价。需从 `javax.*` 转向 `jakarta.*`；新版本特性与老教程存在差异；从已实测的 4.2.0 降到 4.1.3 后需按新 parent 重跑构建与健康端点。

回退方案。若 4.1.3 出现阻塞，退到同代 4.0.10（须接受其 OSS 即将到期）并新增 ADR；Boot 与 Cloud 版本保持同列车配对。

#### 3.1.3 微服务版本列车：Spring Cloud（ADR-0003 + ADR-0029 · L0）

需求。选一套微服务版本列车，与上面的 Boot 严格配对，提供注册、配置、网关、调用等组件。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Spring Cloud（Oakwood 线） | 与兼容的 Boot 官方配对，组件版本由 BOM 统一管理 | 采用 2025.1.5 |
| Cloud 2026.0.x（Paddington） | 当时最新列车 | 基于 Boot 4.2.0，SCA 在 2026.x 的适配线保持缺位，Nacos/SCA 引入仅依托既有适配线 |
| Cloud 2025.0.x | 稳定 | OSS 已 EOL |
| Dubbo / Istio Service Mesh | 治理能力强 | 引入新协议栈、偏离 Spring Cloud 学习目标 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 官方明确 2025.1.5 兼容 Boot 4.0.x/4.1.x；与 SCA 的 Spring Cloud 基线（2025.1.x）一致；同版修复了 Config/Gateway/Kubernetes/Function/Netflix/Stream 多项 CVE。 |
| 竞品 | Cloud 2026.0.0 基于 Boot 4.2.0，SCA 对应 2026.x 线保持缺位，该线出局；Dubbo/Istio 偏离路线；采用 BOM 统一管理可消除模块版本冲突。 |
| 是否开源 | Apache License 2.0。 |
| 是否继续维护 | 活跃；列车随其支持的最新 Boot 版本受支持（随 Boot 4.1.x 至 2027-07 后约三个月退出）。 |
| 社区资源 | spring.io/cloud 官网、各子项目 GitHub、Spring Blog；中文以翻译文档为主，以官方发布说明为准。 |

结论。采用 Spring Cloud 2025.1.5（Oakwood），取与 SCA 兼容的最新稳定列车（取代最初意向的 2026.0.x，ADR-0003 原文保留为历史记录）。降级决策见 3.6 / ADR-0029。

代价。Cloud 模块版本为 5.0.x（Gateway 5.0.5、OpenFeign 5.0.4），最初 ADR 中的 5.1.0 由现行模块版本取代；列车制要求未来整体升级；Cloud Bus 已并入 Stream，架构组件清单需相应调整。

回退方案。若 SCA 适配受阻，L1 改为"Spring Cloud 原生组件 + Nacos 原生 SDK"组合，或整体升降列车，均需新增 ADR 并重跑验证。

#### 3.1.4 构建工具与依赖治理：Maven（ADR-0004 + ADR-0026 · L0）

需求。统一多模块构建、保证 CI 可复现、建立唯一的依赖版本账本。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Maven + wrapper | 父 POM + dependencyManagement 天然适合多模块与 BOM；wrapper 让本机与 CI 同版本 | 采用 3.10.2 |
| Gradle | 增量构建快、脚本灵活 | DSL 与升级学习成本高、CI wrapper 配置繁琐，偏离现有工程 |
| Maven 4.0.0-rc | 新特性 | 官方标注 preview，生产环境仅取正式版 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | Maven 3.10.2 为当时推荐稳定版；一个根 POM 同时作聚合器与父，`dependencyManagement` 只声明版本、依赖由子模块引入，子模块版本统一继承父 POM，升级只改父 POM；`mvnw` 入仓后 CI 与本地一致。 |
| 竞品 | Gradle 9.x 构建更快但学习/维护成本高；Maven 4.0.0-rc 为 preview；Ant/Ivy 现代依赖管理能力缺位。 |
| 是否开源 | Apache License 2.0。 |
| 是否继续维护 | Maven 3.10.x 与 3.9.x 两条线均受支持，补丁节奏稳定；4.x 转正式版待验证。 |
| 社区资源 | Maven 官方文档、Sonatype 指南、大量多模块实战教程；Spring Initializr 默认生成 Maven 工程。 |

结论。采用 Maven 3.10.2 + wrapper 3.3.4（当时稳定组合，本机已实测）。工程版本治理规则：一个根 POM 两个角色（聚合器 + 父）；版本来源三层叠加（继承 Boot parent → import Cloud BOM → import SCA BOM，SCA 必须最后 → 自有属性）；`dependencyManagement` 只声明版本，业务专属依赖留在子模块；`pluginManagement` 统一插件版本。

代价。XML 冗长、增量构建慢于 Gradle；升级需人工发起 ADR；多模块依赖冲突需用 `dependency:tree` 排查；根 POM 变长需靠规则保持业务依赖仅留在子模块。

回退方案。若多模块构建出现阻塞性兼容问题，退回"各服务直接继承 Boot parent"并保留版本对照清单人工核对，新增 ADR；长期仅维护单一版本线。

#### 3.1.5 配置文件格式：YAML（ADR-0030 · L2）

需求。统一全仓配置文件格式，以保持风格一致、使评审规则可量化。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| YAML（`.yml`） | 缩进表达层级，路由/规则类配置可读性好，与 k3s/Compose 同格式 | 采用 |
| properties | 扁平键值、解析简单、CI 注入方便 | Gateway 路由与 Sentinel 规则呈大量平铺 + 数组下标，且部署生态割裂 |
| TOML / HOCON | 层级清晰 | Spring Boot 原生支持缺位，需自建转换或额外依赖 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 缩进与列表表达层级，Gateway 路由、Sentinel 规则、Nacos 多环境等嵌套配置可读性显著优于平铺；与 `deploy/**`、Compose 同为 YAML，团队只需一套心智。 |
| 竞品 | properties 的适用面限于极简平铺 + 脚本直接改写场景，本项目场景超出该范围；TOML/HOCON 的 Spring 原生支持缺位。 |
| 是否开源 | YAML 为公开规范、许可自由；解析器 SnakeYAML 为 Apache-2.0，Boot 4.1.3 已内置管理其版本，许可登记负担为零。 |
| 是否继续维护 | SnakeYAML 仍在发布，版本由 Boot BOM 传递管理。 |
| 社区资源 | Spring 官方文档与绝大多数示例以 YAML 为主；GitHub Actions/Compose/K8s 生态同格式。 |

结论。应用侧配置统一使用 YAML，后缀 `.yml`（UTF-8、缩进统一用空格）；Nacos Data ID 后缀与本地一致；`deploy/` 清单维持 `.yaml`；同一仓库仅保留一种应用配置格式。工具自有文件（如 `maven-wrapper.properties`）与构建产物按原格式保留。

代价。`gateway-minimal` 需迁移 `.properties` → `.yml`；Nacos 侧需新建同名 `.yml` Data ID；YAML 有 Tab 缩进、重复键静默覆盖、`@` 开头需加引号、YAML 1.1 隐式类型转换等固有风险，靠强制条款与实测抵消。

回退方案。若实测发现后缀处理存在差异，先回退单服务为 properties 并同步改回 Data ID 后缀，保留偏差记录；超过 3 个服务则暂停并新增 ADR。

---

### 3.2 数据存储与检索

#### 3.2.1 关系数据库：MySQL（ADR-0007 · L0）

需求。持久化商品、订单、库存、会员等结构化数据，支持事务与分库预留。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| MySQL 8.4 LTS | 当时 8.x 唯一受支持 LTS，InnoDB/utf8mb4 与参照数据模型契合，资料极多 | 采用 |
| MySQL 8.0 | 教程最多 | 已于 2026-04-30 EOL，新项目仅取受支持版本 |
| MySQL 9.7 LTS | 新一代 LTS | 生态与教程尚少 |
| PostgreSQL / MariaDB | 特性强、社区治理 | 与参照业务模型/分库资料差异大，增加学习成本 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | MySQL 8.4 LTS 是当时 8.x 唯一受支持版本；InnoDB、utf8mb4、事务与参照项目 SPU/SKU 数据模型契合；容器镜像成熟、初始化脚本简单；中文资料极多。 |
| 竞品 | 8.0 已 EOL 是硬约束；9.7 生态处于早期；PostgreSQL/MariaDB 偏离参照模型。 |
| 是否开源 | 社区版 GPLv2，本项目使用社区版；企业版/HeatWave 为商业许可。 |
| 是否继续维护 | 8.4 LTS Premier 至 2029-04-30、Extended 至 2032-04-30，季度补丁；8.0 社区版已 EOL。 |
| 社区资源 | MySQL 官方文档与论坛、中文手册、DBA 社区，以及谷粒商城参照资料中关于 SPU/SKU 与分库的丰富笔记。 |

结论。采用 MySQL 8.4 LTS（当时受支持的最新 LTS）容器化，统一 `utf8mb4` + InnoDB；项目内写"MySQL 8.x"时一律指 8.4 LTS。分库分表归 L1/L2 与数据库设计文档，决策时点为对应业务阶段开工前。

代价。`caching_sha2_password` 要求老客户端按新认证方式适配；8.4 移除/弃用若干旧参数，需按官方升级说明调整初始化脚本；排序规则差异需校验。

回退方案。若某依赖只支持 8.0，短期用 8.0 容器过渡但须标注"临时、已 EOL、限期升级"；换 PostgreSQL 需另开 ADR 评估迁移成本。

#### 3.2.2 缓存与会话：Redis（ADR-0011 · L1）

需求。缓存商品详情与首页分类、存会话与验证码，并为二期分布式锁与限流提供底座。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Redis 8.x | 数据结构丰富、生态最成熟、资料最多 | 采用（登记许可） |
| Valkey | BSD 许可、API 兼容 Redis 7.2 | 中文资料少、生态迁移中，作为备选切换路径 |
| Memcached | 简单快 | 仅 KV，数据结构与持久化能力缺位，能力限于简单键值场景 |
| Caffeine | 本地极低延迟 | 本地缓存，仅作二级缓存 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | String/Hash/List/Set/ZSet/Stream 结构丰富，既能缓存也能做会话、限流、队列；与 Spring Boot 集成成熟；单机 Docker 启动快，制作镜像与迁移方便。 |
| 竞品 | Valkey 许可证更宽松，生态处于迁移期；Memcached 能力限于简单键值场景；Caffeine 共享语义缺位，仅作本地二级缓存。 |
| 是否开源 | 许可证重大变化：7.2 是最后 BSD 版，7.4 起为 RSALv2/SSPLv1，8.0 起增加 AGPLv3；8.x 是"source-available + AGPLv3"，须在合规台账登记。 |
| 是否继续维护 | 活跃；选 8.12（2026-11-22），8.2 安全维护至 2030-09，约每季度一个 minor。 |
| 社区资源 | Redis 中文文档、《Redis 设计与实现》、大量缓存穿透/击穿/雪崩实战文章；英文 redis.io 与 Redis University。 |

结论。采用 Redis 8.12（当时最新稳定版）容器化用于缓存与会话；合规台账登记许可事实；应用侧只用标准 Redis 命令、保持对专有模块的零依赖，以便必要时切 Valkey。

代价。许可证由宽松 BSD 转为 AGPLv3/SSPL，对外提供服务需法务评估；必须锁受支持版本，8.0 线已 EOL；需单独做持久化与容量规划；Redisson 等客户端对 RESP3 的支持需实测。

回退方案。若合规采用宽松许可口径，切 Valkey（BSD、兼容 7.2 API），通过镜像替换 + 客户端配置完成并重跑用例；回退仅取受支持版本，已 EOL 的 6/7.0 保持在范围外。

#### 3.2.3 全文搜索：Elasticsearch（ADR-0012 · L1）

需求。商品搜索要全文检索、中文分词与分析聚合。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Elasticsearch 9.5.x | 能力最强、中文资料最多、IK 分词成熟 | 采用（登记许可） |
| OpenSearch | Apache 2.0、copyleft 约束豁免 | 与 ES 9 API 已分叉多年，迁移需测试，作为备选 |
| Solr | 成熟 | 生态热度下降 |
| Meilisearch / Typesense | 轻量易用 | 复杂聚合与分析能力弱 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 基于 Lucene，倒排索引 + 分析器 + 聚合成熟；与 Spring Data Elasticsearch 集成；中文可装 IK 分词；含谷粒商城在内的学习资料极其丰富。 |
| 竞品 | OpenSearch 许可友好但 API 分叉；Solr 热度下降；轻量引擎能力限于简单检索；数据库 LIKE + 全文索引在学习与分析需求上仅提供基础能力。 |
| 是否开源 | 需注意：默认发行版为 Elastic License 2.0（ELv2，source-available 许可），源码另有 AGPLv3/SSPL 选项；客户端库为 Apache 2.0。本项目为内部学习用途、搜索托管服务仅限内部使用，须登记合规台账。 |
| 是否继续维护 | 活跃；选 9.5.7（2026-11-23），9.x 维护至约 2027-10-15。 |
| 社区资源 | Elastic 中文文档、IK 分词资料、谷粒商城 ES 专题；英文 elastic.co 文档、Discuss 论坛、GitHub。 |

结论。采用 Elasticsearch 9.5.x（当时最新稳定版）容器化，配合 Kibana 调试索引；登记许可与用途；IK 分词器版本须与 ES 严格匹配（兼容构建状态待验证）。目标环境 ES 直接放在 VM 上（见 3.5.4）。

代价。许可为商业许可（ELv2），商业化需重评；单机内存占用高需限 JVM heap；插件必须与小版本对齐；9.x API 与老教程（7.x/8.x）有差异。

回退方案。若插件仅在部分小版本兼容或许可超出可接受范围，切 OpenSearch（Apache 2.0），用兼容 REST API 的客户端封装层隔离差异并重跑用例。

#### 3.2.4 对象存储：SeaweedFS / 阿里云 OSS（ADR-0017 · L1）

需求。存商品图片与文件，本地开发能跑、云端可选，应用侧只依赖一套 SDK。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| SeaweedFS（本地） | Apache 2.0、活跃、S3 兼容、单机可跑 | 采用（本地） |
| 阿里云 OSS | 免运维、中文文档完善 | 可选（云端），商业按量计费 |
| MinIO 社区版 | 曾经最流行 | 2025-12 进入维护模式 → 2026-04 仓库归档 → 2026-09 从 Docker Hub 下架，官方转向专有 AIStor，故保持在候选范围外 |
| Garage / RustFS / Ceph | 各有特点 | 生态或运维成本偏离项目基线 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | S3 兼容 API 让应用侧只依赖一套 SDK；本地用容器开发、云端可切 OSS；图片可走 Nginx 静态代理或 OSS 域名。 |
| 竞品 | MinIO 社区版已停止维护且镜像下架，按旧教程部署会直接失败；Ceph 运维极重；Garage/RustFS 生态较小。 |
| 是否开源 | SeaweedFS Apache 2.0；阿里云 OSS 为商业按量计费服务；MinIO 社区版虽 AGPLv3 但已停止维护。 |
| 是否继续维护 | SeaweedFS 活跃（选 4.47，2026-09-14）；OSS 持续运营；MinIO 已终止。 |
| 社区资源 | SeaweedFS 中文资料较少（以 GitHub README 与英文文档为主）；阿里云 OSS 中文文档完善；S3 SDK 通用资料丰富。 |

结论。一期本地用 SeaweedFS（S3 兼容模式），预留阿里云 OSS 作为可选云端实现，二者通过统一 `ObjectStorage` 接口 + S3 SDK 切换（endpoint/bucket/凭证走配置与 Secrets）。仅 SeaweedFS / 阿里云 OSS 通过评审，MinIO 保持在候选范围外；"照旧教程装 MinIO"的做法一律驳回。

代价。SeaweedFS 中文资料少需自行验证 S3 API 覆盖；切换 OSS 需处理凭证与网络差异；S3 抽象层需自研少量代码；需过滤 MinIO 旧教程。

回退方案。若 SeaweedFS 出现能力缺口，短期用本地文件系统 + Nginx 静态目录（仅开发）或直接上 OSS；仅改 `ObjectStorage` 实现，业务代码保持原样。回退镜像仅取受支持版本，MinIO 保持在范围外。

#### 3.2.5 购物车主库与过期归档：Redis 主存 + MySQL cart_item 归档（ADR-0031 · L2）

需求。确定购物车的主存介质与生命周期，使加购、改数量、全车查询、结算取价在高频读写下保持性能与一致性，并为过期数据保留可恢复的归档路径。本条归 L2，由架构师 + 后端主笔，覆盖主存与持久化、key 结构、统一视图、查询流程、TTL 续期、过期归档、数量约束、归档表定位、价格快照、请求幂等与校验分组。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Redis Hash（主存） | Hash 字段天然映射一车多行，`HGETALL` 一次取全车，TTL + 访问续期覆盖活跃购物车 | 采用（主存） |
| MySQL `cart_item` 表（原主存） | 事务与 SQL 能力成熟、持久化可靠 | 全量高频读写压力集中，收敛为过期归档与恢复源 |
| 浏览器本地存储 / Cookie | 零服务端存储、实现简单 | 服务端结算重算与跨端合并能力缺位，仅作展示辅助 |
| 纯缓存无归档 | 架构最简 | 长 TTL 到期后用户资产缺少恢复路径 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | Redis Hash 结构直接映射「一车多行」，`HGETALL` 一次取全车；TTL 与读/写续期覆盖活跃购物车；与 ADR-0011 共用同一 Redis 实例与合规登记；归档表承接过期数据，用户资产可恢复。 |
| 竞品 | MySQL 承担全量高频读写时压力集中，收敛到归档与恢复职责；浏览器存储在服务端结算重算链路上能力缺位；纯缓存方案缺少恢复路径。 |
| 是否开源 | Redis 8.12 许可为 AGPLv3/RSALv2/SSPLv1，沿用 ADR-0011 合规台账登记；MySQL 8.4 LTS 社区版 GPLv2。 |
| 是否继续维护 | Redis 8.12 与 ADR-0011 定版一致，处于受支持区间；MySQL 沿用 §3.2.1 的 8.4 LTS 定版。 |
| 社区资源 | Redis 购物车与缓存续期实战资料丰富；谷粒商城参照提供购物车与跨店聚合笔记；JSR303 分组校验有 Spring 官方文档支撑。 |

结论。购物车以 Redis Hash 为主存、MySQL `cart_item` 表为过期归档与恢复源；一个会员一个 key、一次取全车、按销方分组展示。逐项固化如下。

主存与持久化

| 项 | 结论 |
| :--- | :--- |
| 主存 | Redis 8.12，沿用 ADR-0011（缓存 Redis）的实例与合规登记 |
| 持久化 | AOF `appendfsync everysec` + RDB 混合持久化 |
| RPO | ≈ 1 秒；购物车对短暂数据丢失的容忍度高，该窗口落在可接受区间 |

key 结构（已定稿）

| 项 | 取值 |
| :--- | :--- |
| key | `cart:{memberId}` |
| field | `{sellerId}:{skuId}` |
| value | `{quantity, checked, priceSnapshot, addTime}` |

- 一个会员一个 key：购物车是用户资产、按用户管理，key 只以 memberId 定位，全部行落在同一 hash。
- sellerId 作为 field 前缀，是销方分组维度：展示层按 sellerId 分组，商户过滤由框架层按 `02-06` §3.3 SellerLineHandler 统一注入，与本 key 结构各司其职；依据 `02-02` §0.1 一对多关系、`02-06` §3.1.3（跨店购物车仅作行级分组维度）。

统一购物车与查询流程

一个用户只有一个购物车，`HGETALL cart:{memberId}` 一次取全车，按 field 的 sellerId 分组展示：对齐淘宝/京东的统一购物车按店铺分组，以及 `02-06` §2.2（「购物车按销方分组」）。一期 seller 只有 1 个，展示为扁平列表（`03-03` INF-07）；C2C 多销方时展示层按 sellerId 分组。

| 步骤 | 动作 |
| :--- | :--- |
| 一 | 网关注入上下文：memberId 取自 JWT，sellerId 由网关注入并随 Feign / MQ 透传（对齐 `02-06` §3.3） |
| 二 | `HGETALL cart:{memberId}` 一次取全车 |
| 三 | 按 field 的 sellerId 分组；Feign 调 product 取实时价、调 ware 取 `available = stock_total − locked` |
| 四 | BFF 聚合为按店铺分组 DTO |

- `priceSnapshot` 仅为加购时刻快照、只用于展示；结算金额由服务端重算。依据 `02-02` §3.1、`02-00` US-07、`03-02` cart_item 同名字段注释。
- 下架、缺货 SKU 标 `valid=false`，保留展示、置为不可选。依据 `02-00` US-03。

TTL 与续期：购物车 key 设长 TTL，读/写时以 `EXPIRE` 续期，活跃购物车保持常驻；以长 TTL 为基线，短 TTL 保持在范围外。

过期归档

| 项 | 结论 |
| :--- | :--- |
| 触发 | 定时任务扫描 TTL 将尽或已过的 hash |
| 归档 | hash 内容写入 `cart_item` 表并标记 `expired` |
| 恢复 | 用户查询时 Redis 无 key、`cart_item` 存在该会员过期记录 → 提示恢复 → 确认后回灌 Redis → 重走查询流程 |
| 代价 | 极端宕机叠加 AOF 未落盘会丢失最后一段；购物车对该损失容忍度高，落在可接受区间 |

数量限制：单用户购物车上限 200 SKU；单 SKU 数量以可售库存为上限；超限返回业务码。对齐 `02-00` US-05。

cart_item 表定位变更：由购物车主存改为过期归档 + 恢复源；DDL 增加 `expired` 标记字段。本条确定定位意图，具体 DDL 由 `03-02` §4.3.1 落实。

价格快照裁决（Q-06-03）

| 项 | 结论 |
| :--- | :--- |
| `GET /bff/v1/order/confirm` | 只做价格重算，落库动作留在提交阶段 |
| `priceSnapshotId` | 确认令牌，承担一次性确认语义 |
| 落库时点 | 提交订单时写入 `order_item` 快照字段 |
| 价格漂移 | 提示用户刷新确认页，静默改价保持在范围外 |

请求幂等裁决（Q-06-05）

| 层 | 机制 |
| :--- | :--- |
| 请求级幂等 | Redis，value 只存订单号；key = `idem:order:submit:m{memberId}:{key}`；TTL 24h |
| 领域级幂等 | DB 唯一键 `uk_seller_request_id(seller_id, request_id)`（`order_info.request_id`），唯一键以 seller_id 开头 |

- 未命中 Redis 后进入 DB 复核：服务端再查 `order_info.request_id`，命中返回原订单，Redis 与 DB 均无记录时才创建，使 TTL 过期后的同键提交落到同一订单。
- 命中缓存后回源查 DB 取最新状态，对齐实时订单状态。
- 领域幂等键独立：锁库用 `订单号+SKU号+行号`，支付用 `支付流水号`（`02-02` §2.2），与前端请求键各管一层。
- 注册、登录与购物车写维持仅记录请求、以唯一约束兜底、结果交由 DB 裁决的口径。

参数校验分组裁决（Q-06-06）

| 项 | 结论 |
| :--- | :--- |
| 分组标记接口 | Create/Update/Query/Submit 等通用语义放 `guoba-common` |
| 业务注解 | 随 DTO 留在各服务 |
| common 职责 | 只放通用语义分组；服务私有校验用 DTO 注解组合表达，服务专属分组接口保持在范围外 |
| 决定性理由 | 公共 DTO 与业务服务分组保持解耦，对齐 `03-00` §6.2 单向依赖纪律 |

代价。Redis 主存依赖 Redis 可用性，`appendfsync everysec` 留有约 1 秒数据窗口；定时任务扫描带来归档延迟与额外表写入；命中缓存回源查 DB 增加一次读；JSR303 通用分组跨模块需约定语义边界；单用户 200 SKU 上限在超大购物车场景需展示层提示。

回退方案。Redis 主存出现异常时切到 `cart_item` 归档表并启用缓存降级，须新增 ADR 并重跑链路；AOF + RDB 混合持久化出现性能瓶颈时调整 `appendfsync` 策略并记 ADR；幂等缓存异常时以 DB 唯一键为准继续服务。

#### 3.2.6 商户（seller）隔离方案（ADR-0032 · L2）

需求。guoba 是平台型电商、多商户（seller）模型，平台恒为唯一宿主且不进任何字段与缓存 key。以唯一隔离维度 `seller_id` 在框架层强制过滤，使商户角色仅见本店、平台管理员持全量只读视图并留审计。本条为 ADR-0032，归 L2，由架构师 + 后端主笔，依据 `02-06` §3.3、§7；一期只挂平台自营商户 `seller_id=1`，后期新商户即新 `seller_id` 店铺。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| MyBatis-Plus 拦截器 + `SellerLineHandler`（示意） | 框架层统一注入 `seller_id`，业务代码只写业务条件，一处管控全局生效 | 采用 |
| 每个 Mapper 手写 `WHERE seller_id = ?` | 直观、无框架依赖 | 漏写即越权，散落各处无法静态兜底 |
| 数据库行级权限 / 视图 | 约束下沉到 DB | 与多服务、缓存、ES、MQ 上下文割裂，跨链路无法统一 |
| 仅在 BFF / 网关过滤 | 入口集中 | 领域服务直连、异步与定时任务绕过入口即失效 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | `MybatisPlusInterceptor` + 自定义商户过滤 `InnerInterceptor` 自动改写 SELECT/UPDATE/DELETE 并补 INSERT 的 `seller_id`；`SellerLineHandler`（示意）从 `SellerContextHolder` 取值、空值 fail-fast；平台管理员 `skipFilter()` 跳过滤看全量，商户角色强制本店值；一处注入覆盖全链路。 |
| 竞品 | 手写条件漏写即越权；DB 行级权限无法覆盖缓存 / ES / MQ；入口过滤被服务直连与异步绕过。 |
| 是否开源 | MyBatis-Plus 为 Apache 2.0，具体 starter 版本由 L2 ADR 在对应阶段锁定（见 `02-06` §9 Q-01）；自研 `InnerInterceptor` 无额外许可。 |
| 是否继续维护 | MyBatis-Plus 与 MyBatis 生态活跃；适配 Boot 4.1.3 的版本状态待验证并闭环，具体版本由 L2 ADR 在对应阶段锁定。 |
| 社区资源 | MyBatis-Plus 官方拦截器与分页插件文档、中文实战丰富；`02-06` §3.3 给出改写示例与门禁清单。 |

结论。ADR-0032 以 MyBatis-Plus 拦截器 + `SellerLineHandler`（示意）在框架层强制注入 `seller_id` 过滤；商户角色强制本店 `seller_id`，平台管理员角色 `skipFilter()` 跳过过滤看全量并写 `audit_log`。逐项固化如下。

| 覆盖项 | 结论 |
| :--- | :--- |
| 唯一索引 | 业务唯一键一律以 `seller_id` 开头，如 `uk_seller_sku_code(seller_id, sku_code)`；系统白名单表例外，DDL 由 `03-02` 统一维护 |
| Redis / ES / MQ / Feign | Redis key 前缀、ES 查询 term 过滤、MQ Header `sellerId`、Feign `X-Seller-Id` 均由公共组件统一注入 `seller_id`，消费端校验非空；见 `02-06` §3.2、§3.3.4 |
| 上下文透传 | `X-Seller-Id` 经网关注入（覆盖客户端同名 Header，仅采信 JWT 解析值）→ BFF 只读透传 → Feign `RequestInterceptor` → MQ Header → 异步 / 虚拟线程用 `TaskDecorator` 或 ScopedValue 显式快照传递 |
| CI 静态检查 | 扫描 Mapper XML、`@Select` / `@Update` 注解、`QueryWrapper` 中的手写 `seller_id` 字面量，命中即失败（白名单为框架配置类），对齐 `02-06` §3.3.6 |
| 双店隔离用例 | 每个核心 Mapper 至少一组 `seller_id=1` 与 `seller_id=2` 数据；以 `seller_id=1` 上下文查询只返回本店行，平台管理员角色断言可见全量；越权访问返回 403 / 0 行并留痕 |
| 平台管理员全量视图 | 独立 `PlatformQueryService`，只读优先、结果限量、写操作二次审批；每次全量查询写 `audit_log`（操作人、角色、范围、条件、用途、条数、traceId），对齐 `02-06` §3.3.5 |

代价。拦截器对复杂 SQL（子查询、UNION、多表更新）的别名覆盖须逐条用真实 SQL 日志验证，验证不通过须拆成单表查询；上下文在异步与 MQ 链路漏传会 fail-fast 中断请求；平台管理员全量查询增加审计写入与限量成本；MyBatis-Plus starter 适配版本待验证闭环。

回退方案。若 MyBatis-Plus 拦截器与 Boot 4.1.3 适配受阻，采用原生 MyBatis 拦截器 + 自定义注解兜底并新增 ADR；公共组件注入失效时暂停该链路，以 fail-fast 拒绝请求而非放行越权数据，修复后重跑双店隔离用例。

---

### 3.3 微服务治理

#### 3.3.1 远程调用：OpenFeign（ADR-0008 · L1）

需求。商品、库存、订单等服务之间要同步调用（商品↔库存↔订单）。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Spring Cloud OpenFeign | 声明式接口，天然集成注册中心、负载均衡、熔断 | 采用（版本占位，按需引入） |
| RestClient / WebClient + `@LoadBalanced` | 官方新推、更轻量 | 声明式契约缺位，重复代码多，作备选 |
| Dubbo | 性能高、治理强 | 引入新协议栈，偏离 Spring Cloud 路线 |
| Retrofit / OkHttp | 成熟 | 与 Spring Cloud 服务发现集成弱 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 声明式接口 + 注解即可完成服务间 HTTP 调用；与注册中心、负载均衡、熔断原生集成；学习成本远低于手写 RestClient + 服务发现。 |
| 竞品 | RestClient/WebClient 轻量但重复代码多；Dubbo 偏离路线；Retrofit 集成为弱。 |
| 是否开源 | Spring Cloud OpenFeign 与 Feign 均为 Apache 2.0。 |
| 是否继续维护 | 活跃；版本由 Cloud BOM 管理（2025.1.5 对应 5.0.4）。 |
| 社区资源 | 官方参考文档、GitHub Issues；中文 Spring Cloud 教程中 Feign 章节极多。 |

结论。采用 Spring Cloud OpenFeign（由 BOM 管理版本，当前阶段仅版本占位、商品域出现跨服务调用时再引入）；统一超时、重试、日志级别与降级配置；接口定义在调用方，服务端实现同一契约。

代价。接口签名变更需双端同步，强契约校验缺位（可在 L2 引入契约测试）；默认仅透传部分请求头，需显式配置传递 traceId/鉴权信息。

回退方案。若与 Boot 出现阻塞兼容问题，改用 `@LoadBalanced RestClient` + 自建轻量封装，调用点集中在 service 层，迁移成本可控，须新增 ADR。

#### 3.3.2 注册中心 + 配置中心：Nacos（ADR-0009 + ADR-0028 · L1）

需求。微服务要能相互发现、配置要能集中管理与热更新，dev/test/prod 隔离。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Nacos（经 SCA 接入） | 注册+配置一体、热更新、控制台中文友好 | 采用 Server 3.3.1 / Client 3.1.1 |
| Eureka + Spring Cloud Config | Spring 原生 | 两个组件、热更新体验缺位 |
| Consul | 注册+配置+DNS | 中文资料少、本地部署重 |
| K8s Service / ConfigMap | 云原生 | 业务注册/配置中心职责由 Nacos 承担，ConfigMap 仅承载部署配置 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 一个组件同时解决注册、健康检查与动态配置，减少运维组件数；namespace 隔离多环境；配置热更新免重启；中文资料是同类中最丰富的。 |
| 竞品 | Eureka + Config 组件多、体验弱；Consul 中文资料少；K8s 原生能力的业务中心职责由 Nacos 承担。 |
| 是否开源 | Apache License 2.0。 |
| 是否继续维护 | 活跃；Server 3.3.1（2026-11-27）为当时最新稳定补丁；3.3 起客户端鉴权默认开启；EOL 待公布。 |
| 社区资源 | nacos.io 中文文档、《Nacos 架构与原理》、阿里开发者社区实战文章；GitHub Star 3.3 万+。 |

结论。采用 Nacos，版本取当时最新稳定版（Server 3.3.1 / 客户端由 SCA BOM 管 3.1.1）；namespace 按 dev/test/prod 隔离；配置加载统一走 `spring.config.import=nacos:...`（SCA 2025.1.0.0 已移除 bootstrap 支持）。通过 Spring Cloud Alibaba 接入，SCA 兼容判定见 3.6。

代价。需额外部署 Nacos Server；3.x 鉴权与控制台/引擎拆分必须显式配置，以消除暴露风险；走 SCA 有依赖树冲突风险；配置加密需外部 KMS。

回退方案。短期用 Nacos 2.5.x + 原生 SDK；若 SCA 适配受阻，注册发现暂用原生 DiscoveryClient 静态配置、配置用环境变量，待适配成熟再切回；均须新增 ADR。

#### 3.3.3 API 网关：Spring Cloud Gateway（ADR-0010 + ADR-0025 · L1）

需求。统一入口、路由、鉴权前置、链路 ID 透传；同时解决与最外层 Nginx 的入口边界。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Spring Cloud Gateway | 与 Spring Cloud 原生集成、断言/过滤器链完备、双栈可选 | 采用（WebFlux 版，5.0.5） |
| Netflix Zuul | 老资料多 | 已停止维护/生态萎缩 |
| Kong / APISIX | 性能强、插件多 | 引入 Lua/etcd 运维栈，偏离 Java 路线 |
| Nginx 纯路由 | 简单高性能 | 服务发现与 Java 过滤器链缺位 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 与服务发现自动对接；断言/过滤器覆盖路径、Header、限流、鉴权、重写；WebFlux 与 MVC 双版可按调试成本选择。 |
| 竞品 | Zuul 停维；Kong/APISIX 运维栈重；Nginx 纯路由的治理能力缺位。 |
| 是否开源 | Apache License 2.0。 |
| 是否继续维护 | 活跃；版本由 Cloud BOM 管理（2025.1.5 对应 5.0.5）。 |
| 社区资源 | 官方参考文档与 GitHub；中文网关教程极多，5.x 新特性以官方发布说明为准。 |

结论。采用 Spring Cloud Gateway（BOM 管理版本，一期已按 WebFlux 版引入 `spring-cloud-starter-gateway-server-webflux:5.0.5`）；调试成本过高可在 L2 切 MVC 版并记 ADR。网关承载路由/鉴权/链路透传，业务聚合由 BFF 承担（见 BFF 3.4.4）。入口边界：Nginx LXC 为唯一最外层入口，Gateway 经 NodePort `30080` 仅对内网暴露；k3s 安装时 `--disable traefik --disable servicelb` 关闭内置 Traefik 与 ServiceLB，入口保持单一（ADR-0018/0025，结论维持原状，保持单入口）。

代价。WebFlux 响应式调试对学习者学习成本较高；转发头默认仅信任可信代理，需显式配置；网关单实例（学习环境非生产 HA，可接受）；多一层网络跳转需透传真实 IP/Header。

回退方案。响应式模型阻塞开发则切 Gateway MVC 版；极端情况用 Nginx 静态路由 + 服务直连临时绕开，须新增 ADR 并说明鉴权补偿；入口保持单一，双入口方案保持在范围外。

#### 3.3.4 限流熔断：Sentinel（ADR-0014 · L1）

需求。二期对核心接口做限流、熔断降级与系统保护。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Sentinel | 控制台 + 规则热更新、中文资料强 | 采用（规则持久化二期） |
| Resilience4j | 轻量、官方 CircuitBreaker 集成 | 控制台与热更新体验缺位，作兜底 |
| Hystrix | 老资料多 | 已停止维护 |
| Mesh sidecar | 前置防护 | 超出本项目范围 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 以资源为粒度做 QPS/并发/线程限流、熔断降级、系统自适应保护；Dashboard 可视化规则；与 Nacos 结合可热更新。 |
| 竞品 | Resilience4j 轻量，控制台缺位；Hystrix 停维；Mesh sidecar 超范围。 |
| 是否开源 | Apache License 2.0。 |
| 是否继续维护 | 维护中但节奏偏慢（选 1.8.10，2026-05-21）；版本由 SCA BOM 管理（当前 1.8.9）；EOL 待公布。 |
| 社区资源 | Sentinel 中文 Wiki、阿里云社区限流实战文章质量高；英文 GitHub Wiki。 |

结论。采用 Sentinel，一期只在核心接口（下单、搜索）埋点，规则先本地 JSON + Dashboard 管理，二期接 Nacos 数据源做持久化。若 SCA 适配受阻，改用 Resilience4j 承担熔断、Gateway 过滤器限流，并新增 ADR。

代价。版本长期保持在大版本内，Spring MVC/RestClient 适配器需实测；规则默认存内存，重启即丢失，必须持久化；控制台需单独部署；进程内限流仅覆盖已进入应用的流量。

回退方案。切 Resilience4j + Gateway RequestRateLimiter；保留业务侧限流接口抽象，使代码与 Sentinel API 保持解耦。

#### 3.3.5 分布式事务：Seata（ADR-0015 · L1）

需求。二期解决下单跨服务的数据一致性；一期先用本地事务 + 消息补偿保证主链路。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Seata AT | 低侵入、多模式、中文资料多 | 采用（二期落地） |
| 本地事务 + MQ | 简单、额外组件为零 | 一期方案，补偿逻辑自研 |
| TCC 自研 | 一致性可控 | 代码侵入大 |
| JTA XA / Atomikos | 标准 | 性能低、Spring Cloud 场景适配度低 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | AT/TCC/SAGA/XA 多模式，AT 对业务侵入低适合学习；可与 Nacos 集成；中文资料丰富。 |
| 竞品 | 本地事务 + MQ 需自研补偿与幂等；TCC 侵入大；XA 性能低。 |
| 是否开源 | Apache License 2.0；目前为 Apache Seata (Incubating)，尚在孵化器。 |
| 是否继续维护 | 活跃但孵化期发布流程长；具体版本以 SCA 适配矩阵为准（当前对应 2.5.0），待 L2 ADR 锁定。 |
| 社区资源 | seata.apache.org 中文文档、阿里社区 AT 模式实战；Apache 邮件列表与 GitHub Issues。 |

结论。架构上确定 Seata AT 模式为二期分布式事务主方案；一期用本地事务 + RabbitMQ 最终一致性。具体版本由 SCA 适配矩阵确定、在 L2 ADR 锁定，本文仅给架构方案；Seata Server 需 undo_log 表与独立部署。

代价。引入 Server 与 undo_log 表，运维与数据模型复杂度上升；AT 全局锁竞争影响高并发；孵化期版本可能偏离 Boot/Cloud 适配区间；需额外异常与回滚测试。

回退方案。若接入受阻，回退"本地事务 + 可靠消息 + 幂等消费 + 定时对账"的最终一致性方案，须新增 ADR 并由测试验证一致性用例。

#### 3.3.6 分布式锁：Redisson（ADR-0016 · L1）

需求。二期缓存击穿与库存并发控制需要分布式锁；一期秒杀预留路径，功能留待后续阶段。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Redisson 社区版 | Watchdog 自动续期、API 与 Java Lock 类似 | 采用 |
| `SET NX EX` + Lua 自研 | 零依赖 | 续期/误删/可重入易踩坑 |
| ZooKeeper / Curator | CP 语义强 | 需额外组件 |
| 数据库乐观锁 | 简单可靠 | 高并发下 DB 压力大，作最终防线 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 提供 RLock（Watchdog 续期）、读写锁、信号量、限流器等；API 与 Java Lock 类似；支持单机/主从/哨兵/集群；4.7+ 支持虚拟线程与 Redis 8/Valkey。 |
| 竞品 | 自研 SET NX 易踩坑；ZK 需额外组件；DB 乐观锁作补充，与分布式锁协同承担并发。 |
| 是否开源 | 社区版 Apache 2.0；PRO 为商业许可，本项目只用社区版。 |
| 是否继续维护 | 活跃（选 4.8.0，2026-10-02），1~2 个月一个 minor。 |
| 社区资源 | Redisson 中文文档与大量踩坑文章；英文官方文档、GitHub。 |

结论。采用 Redisson 社区版（当时最新稳定版）作为分布式锁实现；只用 `RLock` 与 `tryLock(wait, lease, unit)` 显式租约，Watchdog 仅用于短临界区；库存扣减同时保留数据库乐观锁作最终防线。

代价。依赖 Redis 可用性；Watchdog 在长 GC/网络分区下有风险须设最大持有时间；PRO 提供高级监控；多一个客户端依赖。

回退方案。若与 Redis 8 组合出现兼容问题，退回 `SET NX EX` + Lua（切 Valkey 时同样适用）或数据库乐观锁 + 消息队列串行化，须新增 ADR 并压测。

---

### 3.4 异步解耦与接入层

#### 3.4.1 消息队列：RabbitMQ（ADR-0013 · L1）

需求。订单创建、库存扣减、支付回调要异步解耦，二期用延迟队列关闭超时订单。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| RabbitMQ | 队列语义完整、延迟消息、管理 UI 直观 | 采用 4.4.x |
| Kafka | 高吞吐日志流 | 对学习项目的队列/确认/重试语义过重 |
| RocketMQ | 事务消息强 | 运维组件多、与 SCA 绑定版本 |
| Redis Stream | 轻量 | 成熟管理界面与生态缺位 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | Exchange/Queue/Binding 模型灵活，支持直连/主题/扇出与延迟消息；管理 UI 直观；Spring AMQP 集成成熟；本地 Docker 启动快。 |
| 竞品 | Kafka 语义过重；RocketMQ 组件多；Redis Stream 生态弱。 |
| 是否开源 | MPL 2.0（Server），管理插件与客户端亦开源，商业支持由 Broadcom 提供。 |
| 是否继续维护 | 活跃；选 4.4.1（2026-11-16），4.4 社区支持至 2027-07-31；约半年一个 minor。 |
| 社区资源 | RabbitMQ 中文文档、Spring AMQP 中文教程、延迟/死信队列实战文章极多；英文官方文档与 GitHub。 |

结论。采用 RabbitMQ 4.4.x（当时最新稳定版）容器化含 management 插件；一期用于异步解耦与模拟支付回调，二期用于延迟关单；消息带全局唯一业务 ID 并消费端幂等。4.3 起元数据存储切换为 Khepri（Raft），单机学习保持兼容。

代价。需维护 Exchange/Queue 声明与绑定；可靠投递需生产者确认 + 消费者 ACK + 重试，代码量增加；4.4 支持至 2027-07 需在支持期内升级；Erlang 运行时镜像较大。

回退方案。若 RabbitMQ 受阻，短期用 Redis Stream 承载简单队列（延迟消息与部分确认语义暂缺）或数据库表 + 定时扫描，须新增 ADR 并重跑异步链路测试。

#### 3.4.2 反向代理与静态资源：Nginx（ADR-0018 + ADR-0025 · L1）

需求。托管 uni-app H5 构建产物，承担统一入口与 HTTPS 终止位置。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Nginx 1.30 stable | 静态与反代性能高、配置直观、资料最多 | 采用 |
| Caddy | 自动 HTTPS 配置友好 | 中文资料少、生态小，作备选 |
| Apache HTTP Server | 模块多 | 配置更重 |
| Gateway 直出静态 | 少一个组件 | Java 线程占用高，静态托管交由专用组件承担 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 静态文件与反向代理性能高、内存占用低；可承担 gzip、缓存头、HTTPS 终止与 H5 history 路由 fallback。 |
| 竞品 | Caddy 生态小；Apache 配置重；Gateway 直出占用 Java 资源；云 CDN 留待二期。 |
| 是否开源 | BSD-2-Clause（NGINX Open Source）；NGINX Plus 为商业订阅。 |
| 是否继续维护 | 活跃；选 1.30 stable（当时 1.30.8），每年 4 月切新 stable 分支，旧分支停维。 |
| 社区资源 | nginx.org 中文文档、Nginx 中文指南与大量反代/静态配置示例；社区极大。 |

结论。采用 Nginx 1.30 stable：对外 80/443 入口，静态托管 H5 产物（`try_files` 支持 history 路由），`/api/` 反代到 Gateway NodePort `30080`；HTTPS 证书自动化留待后续阶段。Nginx LXC 是唯一最外层入口，k3s 禁用内置 Traefik/ServiceLB（见 3.3.3）。

代价。多一层网络跳转需统一转发真实 IP 与 Header；配置改动需 reload；stable 分支每年更替需关注安全公告；静态资源发布纳入 CI。

回退方案。开发期资源紧张可让 Gateway 直接托管静态目录（仅 dev）；换 Caddy 需重跑静态与代理用例并新增 ADR；生产语义仍以 Nginx 为准。

#### 3.4.3 BFF 层方案（ADR-0019 · L1）

需求。一期只做 Web 端，但后端要预留 App/小程序/鸿蒙在登录、推送、支付回调上的差异适配。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| 独立 BFF 服务 | 隔离多端差异、可独立演进 | 采用 |
| 网关聚合 | 少一个服务 | 网关混入业务逻辑，难做复杂编排 |
| 前端直调微服务 | 最简单 | 多端差异散落前端，重复且难维护 |
| GraphQL / Node.js BFF | 查询灵活/与前端同语言 | 引入新查询语言或技术栈，超出学习范围 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 把面向 UI 的聚合与适配从领域服务剥离：登录态差异、推送通道差异、支付回调验签差异都收敛到独立层；前端拿到裁剪后的 DTO；独立部署保持领域服务纯粹。 |
| 竞品 | 网关聚合会让路由规则膨胀且混入业务；前端直调差异散落；GraphQL/Node BFF 引入新栈。 |
| 是否开源 | 基于 Spring Boot 自建，额外许可为零（Apache 2.0）。 |
| 是否继续维护 | 本项目自研服务随项目生命周期维护；依赖 Boot 维护状态见 3.1.2。 |
| 社区资源 | Sam Newman 的 BFF 模式论述、Spring Gateway/Cloud 文档；中文 BFF 介绍文章较多。 |

结论。采用独立 BFF 服务（Spring Boot，注册到 Nacos，经 Gateway 路由），一期只实现 Web H5 最小能力：首页/详情聚合、登录态解析、错误码映射；预留 `clientType` 维度与各端 DTO 隔离，App/小程序/鸿蒙具体逻辑留待后续阶段实现。

代价。多一个服务需部署监控联调；BFF 须限定只做 UI 适配与编排，以保持职责边界；一期多端预留代码待对应端启动时启用。

回退方案。一期资源紧张时可把 BFF 能力暂并入 Gateway 简单 Filter（仅首页聚合与登录态透传），但多端启动前须拆出独立服务并新增 ADR；领域服务长期保持对 `clientType` 业务分支的隔离。

---

### 3.5 运行与部署基座

本组覆盖代码的运行、打包与部署。目标环境为单物理机 + Proxmox VE 虚拟化，k3s 3 节点承载无状态微服务，中间件放 k3s 外的 VM/LXC。

#### 3.5.1 容器与本地编排：Docker + Compose（ADR-0005 · L0）

需求。本机开发用容器起全栈，产物 OCI 镜像能无缝迁移到 CI 与 k3s。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Docker Engine + Compose | 事实标准、一条命令拉起全栈、OCI 通用 | 采用（限本地开发与回退） |
| Podman + Compose | 守护进程模型精简、更贴近 K8s | Windows 体验与中文资料弱，作备选 |
| 裸进程 `java -jar` | 最轻 | 环境一致性弱，仅应急回退 |
| minikube | 单节点 K8s | 偏离目标 3 节点拓扑 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 一条 `docker compose up` 拉起全栈；OCI 镜像可无缝迁到 CI、Testcontainers 与 k3s；Compose 文件入仓符合 monorepo 约定。 |
| 竞品 | Podman Windows 体验弱；裸进程环境一致性弱；本地 K8s 方案偏离目标拓扑。 |
| 是否开源 | Engine/CLI/Compose 为 Apache 2.0；Docker Desktop 为商业订阅（个人/小企业免费）。 |
| 是否继续维护 | Engine 29 线活跃（当时 29.x），Compose v5.x 活跃，按版本线维护。 |
| 社区资源 | docs.docker.com、Compose Specification、大量中文部署实战；Stack Overflow 活跃。 |

结论。本地开发用 Docker Engine 29.x + Compose v5.x，目标环境用 k3s 3 节点（见 3.5.3），两者以同一套 OCI 镜像衔接，镜像按 commit SHA 打标签推内网 Registry 2。Compose 仅作本地与应急回退路径，目标环境通过证据以 k3s 为准。

代价。Compose 与 k3s 在网络/存储/健康探针语义上存在差异，需分别维护两套清单但共用镜像；Docker Desktop 占用本机资源；基础镜像按版本+摘要固定防供应链风险。

回退方案。目标环境部署异常时应急用 `java -jar` + 本机进程临时跑通功能，但须记入运维记录，环境一致性门禁以 k3s 结果为准；换 Podman 前须重跑完整验证清单。

#### 3.5.2 代码托管与 CI/CD（ADR-0006 · L0）

需求。一份真相源管文档与代码，构建→单测→冒烟→镜像进流水线，密钥统一由 Secrets 管理。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| GitHub 单一 monorepo + 目标服务器本地编译 + 内网 Registry 2 | 一份真相源、内网拉取快、SHA 可追溯 | 采用 |
| 双平台并存 | 曾兼顾国内访问 | 配置分散，已弃用 |
| CNB / Gitee | 国内快 | 偏离单一平台决策、生态适配度低 |
| GitLab SaaS / 自建 | 各有特点 | 额度/运维偏离项目需求 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | monorepo 一份真相源实现单一来源；镜像 tag 用 commit SHA 可追溯到唯一提交；内网 Registry 2 与 k3s 同网段、拉取快，网络路径保持在内网。 |
| 竞品 | 双平台口径已统一为单一平台；CNB/Gitee 偏离单一平台决策；自建运维成本超学习项目。 |
| 是否开源 | GitHub/Actions 为商业 SaaS；内网 Registry 2、kaniko 为开源组件，镜像数据本项目掌控。 |
| 是否继续维护 | Actions 正常运营（为备份/按需触发）；内网 Registry 2 自建自维护。 |
| 社区资源 | GitHub Docs、Actions Marketplace、Docker Registry 2 文档；中文 Actions 教程丰富。 |

结论。GitHub 单一 monorepo（，`main` 保护分支只接受 PR；编译→单测→接口冒烟→镜像构建由目标服务器本地执行（拉源码 → JDK 25 + Maven 编译 → kaniko 打镜像 → 推内网 Registry 2 `192.168.1.61:30500`）→ k3s 拉内网镜像起 Pod；GitHub Actions 为备份/按需触发，`ghcr.io` 作备份链路。口令/Token 走 Secrets；镜像 tag 用 commit SHA。

代价。国内访问速度可能较低；目标服务器本地编译占用 CPU/内存。

#### 3.5.3 虚拟化平台：Proxmox VE（ADR-0020 · L0）

需求。在单台物理机上切出 k3s 节点 VM 与中间件 VM/LXC。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| Proxmox VE | KVM + LXC 一体、Web UI、备份、AGPL-3.0 | 采用 |
| VMware ESXi / Hyper-V | 成熟企业生态 | 商业授权、偏离开源学习路线 |
| XCP-ng / oVirt / Incus | 开源 | 运维与中文资料成本更高 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 单平台集成 KVM 全虚拟化、LXC 系统容器、软件定义存储/网络、Web UI 与备份；ISO 安装 + APT 升级，便于把一台机器切成"k3s 节点 + 中间件节点"。 |
| 竞品 | ESXi/Hyper-V 商业授权；XCP-ng/oVirt/Incus 核实状态为待核实、运维成本更高。 |
| 是否开源 | AGPL-3.0；企业订阅提供商业支持服务，功能在开源版已完整提供。 |
| 是否继续维护 | 活跃；按"安装时最新稳定大版本"安装，安装后记录 `pveversion -v` 精确版本与来源，目标版本随安装时最新稳定版确定。 |
| 社区资源 | 官方 Wiki/FAQ/论坛、PBS/ Datacenter Manager 生态；中文以官方论坛中文板块与国内博客为主。 |

结论。选 Proxmox VE，安装时以最新稳定大版本为准；Docker 仅在 VM/LXC 内运行。硬件已实测 AMD-V/SVM 开启。

代价。宿主要预留资源；单盘、RAID 留待后续，单网卡，PVE 集群 HA 保持关闭；AGPL-3.0 若二次分发需履行源码义务（本项目内部使用）。

回退方案。若 AMD-V/SVM 缺位或安装失败，回到 Docker/Compose 方案并新增 ADR，环境状态按实测如实记录；大版本安装异常退到同线上一稳定版并记 ADR。

#### 3.5.4 容器编排：k3s（ADR-0021 · L0）

需求。用声明式 API 编排无状态微服务，做 3 节点调度演练作为验收门禁。

候选方案如下。

| 候选 | 优势 | 放弃理由 |
| :--- | :--- | :--- |
| k3s（3 台 VM：1 server + 2 agent） | 单二进制、API 兼容上游、适合 32G 上做 3 节点演练 | 采用 |
| kubeadm / RKE2 / k0s / MicroK8s | 更贴近生产或合规 | 搭建/运维成本高、版本状态待核实 |
| Docker Compose | 最简 | 调度与声明式 API 缺位，仅本地开发/回退 |
| 托管 K8s | 免运维控制面 | 偏离本机部署目标 |

五维度调研如下。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 单二进制 <70MB，内置 containerd/Flannel/CoreDNS 等可 `--disable`；API 与上游 Kubernetes 完全一致，manifest/Helm/kubectl 可复用；最低 Server 2C/2G。 |
| 竞品 | kubeadm 控制面分散；RKE2/k0s/MicroK8s 核实状态为待核实、运维成本更高；Compose 调度能力缺位。 |
| 是否开源 | Apache-2.0；商业支持可选，开源版保持免费。 |
| 是否继续维护 | 活跃；按"安装时最新稳定版"安装并记录 `kubectl version`；升级限定在同一 minor 内；自身 EOL 与上游支持窗口待核实。 |
| 社区资源 | docs.k3s.io 架构/安装/HA/升级文档、GitHub、Rancher 社区；中文有社区站点与博客。 |

结论。采用 k3s，安装时最新稳定版，基线拓扑 3 台 VM（1 server + 2 agent），`kubectl get nodes` 三节点 Ready 为门禁通过条件。server 默认可调度，agent 承载无状态业务 Pod；HA/多活属范围外，单物理机上的多节点按学习验证口径，生产 HA 保持在范围外。取代早期"先起 1 个 server、多节点仅验证"的建议。

代价。3 节点比单节点多占内存/CPU；单 server 的嵌入式 SQLite 控制面 HA 能力缺位；升级限定在同一 minor 内；内置 Traefik/ServiceLB 需显式关闭；Pod 状态通过 `kubectl` 查询（`docker ps` 仅显示容器），排障改用 `kubectl`。

回退方案。若实测内存低于 3 节点基线需求，先裁剪中间件规格/复核内存基准，门禁节点数保持为 3；如另行撤回 3 节点，再按替代拓扑新增 ADR 并重跑验证。

#### 3.5.5 有状态中间件承载边界（ADR-0022 · L0）

需求。决定每类组件放在 VM、LXC 还是 k3s Pod，并分配内存配额。

承载依据：LXC 共享宿主内核、开销低、秒级启动，适合单实例中间件；KVM VM 独立内核与故障隔离，可自主改 `vm.max_map_count`/`memlock`/cgroup，适合 k3s 节点与 ES；业务微服务统一走镜像部署，放 k3s Pod。禁止在 PVE 宿主直接跑 Docker。

| 承载对象 | 结论形态 | 理由 |
| :--- | :--- | :--- |
| k3s server / agent（3 台） | VM（KVM） | 需运行 containerd/cgroup/Flannel；LXC 需 privileged + nesting 风险高 |
| MySQL / Redis / RabbitMQ / Nacos | LXC | 开销低、与 PVE 备份集成好，单实例学习足够 |
| Elasticsearch | VM | 隔离内核参数；配额 VM 3G / JVM heap 1.5G；数据保护用 ES Snapshot API |
| Nginx | LXC（唯一最外层入口） | 无状态、资源占用低 |
| 业务微服务 | k3s Pod | 镜像按 SHA 部署，必须走编排层 |

结论与资源基准：有状态中间件一律留在 k3s 外，以固定 IP / 网络别名 / 无 selector Service / ExternalName 访问。现场实测 available 28Gi（total 30Gi），统一配额为客机约 21.5G + 宿主 4G ≈ 25.5G，留约 2.5G 缓冲；客机 vCPU 12 / 物理 8 = 1.5×（宿主保留 1 核，超分计算仅计入其余核心）。3 节点部署与压力验证门禁前仍须实测复核。

代价。VM 比 LXC 多占内存与 I/O，缓冲有限；LXC 与 VM 两套运维分别备份；ES 数据保护以 Snapshot API 为准。

回退方案。LXC 内中间件遇内核能力限制则单个改 VM 并新增 ADR；内存超限时先降副本/JVM heap 并新增 ADR，再考虑加物理内存，3 节点门禁维持原状。

#### 3.5.6 部署基线范围与 HA 界线（ADR-0023 · L0）

需求。明确目标环境的定义，使 3 节点口径与生产高可用保持区分。

结论。目标环境定义为学习验证环境：单物理机、单电源、单网卡、单存储；3 台 k3s VM 属同一故障域，生产 HA、多活与灾备属范围外，SLA 属范围外。3 节点用于调度演练与验收，HA 证明属范围外。PVE 集群 HA、etcd 多副本、监控告警闭环、容量压测与灰度发布属范围外。所有文档统一用"学习验证/非生产 HA"口径。

> 本条为范围口径决策，仅约束部署组件的措辞与验收标准，与软件选型分离。

#### 3.5.7 镜像、Secrets 与回滚链路（ADR-0024 · L0）

需求。让部署、审计、回滚指向同一提交，密钥统一由 Secrets 管理，回滚可执行。

结论。镜像统一为 `192.168.1.61:30500/<owner>/<service>:sha-<短SHA>`（内网 Registry 2），`latest` 保持在范围外；k3s 用 `imagePullSecrets` 拉取，清单只引用 secret 名；运行期口令/Token 由目标服务器从 Secrets 生成 K8s Secret，ConfigMap/镜像 ENV/仓库保持零明文；部署清单集中在 `deploy/k3s/`，readiness/liveness 指向 `/actuator/health`。回滚 = 取上一成功 SHA 重新 apply 清单 + 跑同一套冒烟，记录 SHA/时间/执行人。现行部署触发为"目标服务器本地编译后自动部署"（见 3.5.2）；Argo CD 拉取式 GitOps 与 CI 推送式均仅作备选，启用前须安全评审。

代价。内网 Registry 2 连通性与 2T 盘挂载状态为待验证；目标机编译占资源；Secret 更新需脚本化；回滚依赖"上一成功 SHA"记录可信。

回退方案。Registry 2 拉取失败先排查 NodePort 与挂载；Secret 注入异常立即停止部署并保留上一成功版本；回滚失败时用上一成功 SHA 重建，仍失败则回本地 Compose 仅作功能验证（通过状态以 k3s 为准）。

---

### 3.6 一个贯穿全局的约束：Spring 基线的兼容定版（ADR-0027 / 0028 / 0029）

Spring 基线的版本选择贯穿多项技术决策。Boot 4.1.3 的定版源于 SCA 适配约束，是"选用当时兼容的最新稳定版"口径的具体体现。

需求。为工程确定一套能真正引入 Nacos/SCA 的 Spring 基线。当时（2026-12）最新的是 Boot 4.2.0 + Cloud 2026.0.0，但项目要求"一并引入 Nacos/SCA 依赖并测试适配"。

有哪些选择（四套组合，附官方适配证据）：

| 候选 | Boot / Cloud / SCA | 适配证据 | 结论 |
| :--- | :--- | :--- | :--- |
| A（最初意向） | 4.2.0 / 2026.0.0 / 缺位 | Cloud 2026.0.0 基于 Boot 4.2.0；SCA 元数据中 2026.x 保持缺位 | 放弃：SCA starter 适配缺位，落在"引入 Nacos/SCA"要求之外 |
| B（严格同代） | 4.0.10 / 2025.1.5 / 2025.1.0.0 | 与 SCA 构建基线（Boot 4.0.0）同代 | 备选回退：但 4.0.x OSS 即将到期，新工程起步即临近 EOL |
| C（采用） | 4.1.3 / 2025.1.5 / 2025.1.0.0 | Cloud 2025.1.5 官方声明兼容 Boot 4.0.x/4.1.x；SCA 声明支持 Boot 4.x / Cloud 2025.1.x；4.1.x OSS 至 2027-07 | 采用：在 SCA 支持边界内取最新的 Boot 补丁，生命周期比 4.0.x 长 7 个月 |
| D（自研适配） | 4.2.0 / 2026.0.0 / 自写 Nacos SDK | 官方 SCA 证据缺位 | 放弃：成本高、偏离 Spring Cloud 抽象 |

关键证据链（2026-12-07 联网查询）：
1. Maven Central 上 SCA 的 latest/release 为 2025.1.0.0，2026.x 处于待发布状态；
2. SCA 官方 Release 2025.1.0.0 明写支持 "Spring Boot 4.x and Spring Cloud 2025.1.x"，其 Dependencies 为 Boot 4.0.0 / Cloud 2025.1.0；
3. Spring 官方：Cloud 2026.0.0 "is based on Spring Boot 4.2.0"，Cloud 2025.1.5 "is compatible with Spring Boot 4.0.x and 4.1.x"；
4. 三条交叉 ⇒ SCA 与最新 Boot 4.2/Cloud 2026.0 的适配保持缺位，与 Boot 4.1.3 + Cloud 2025.1.5 有官方双向声明支撑。

定版依据：最初按当时最新选定 Boot 4.2.x（ADR-0002）、Cloud 2026.0.x（ADR-0003），已实测可构建、健康端点 UP。但为换取 Nacos/SCA 可落地，按"选当时兼容的最新稳定版"整体降到候选 C。降级幅度是 Boot 次版本 4.2→4.1、Cloud 列车 2026.0→2025.1，属同代调整；Java 25 LTS 维持原状（"完全放开"是授权，换 Java 21 收益低且要重做实测）。

结论与定版坐标：

| 项 | 定版值 | 说明 |
| :--- | :--- | :--- |
| Spring Boot parent | `4.1.3` | 取代最初 4.2.0（ADR-0029） |
| java.version | `25` | 沿用 Java 25 LTS |
| Spring Cloud BOM | `2025.1.5` | 取代最初 2026.0.0 |
| Spring Cloud Alibaba BOM | `2025.1.0.0` | V-02 占位解除（ADR-0028） |
| Nacos discovery / config starter | `2025.1.0.0` | 由 SCA BOM 管理 |
| Nacos Server / Client | `3.3.1` / `3.1.1` | 部署 / 传递依赖 |
| Framework / Security / Tomcat | `7.0.11` / `7.1.3` / `11.0.27` | 由 Boot BOM 统一管理，版本保持与 BOM 一致 |
| Maven / wrapper | `3.10.2` / `3.3.4` | 沿用已实测组合 |
| Gateway / OpenFeign / Sentinel / Seata | `5.0.5` / `5.0.4` / `1.8.9` / `2.5.0` | 仅版本占位，引入时点随对应业务阶段 |

> ADR 编号与历史留痕：ADR-0002（Boot 4.2.x）、ADR-0003（Cloud 2026.0.x）是当时的真实决策，本文保留其"最初结论"，并由 ADR-0027（版本矩阵定版）、ADR-0028（SCA 适配判定）、ADR-0029（Boot 降级决策）明确取代其工程基线效力。编号一经分配保持唯一、保持顺序固定。这是正常的技术决策演进，体现文档的自洽性。

代价。已验证的 4.2.0 构建链按新 parent 重跑；`gateway-minimal` 由直接继承 Boot parent 改为继承根 POM；Cloud 模块从 5.1.0 变为 5.0.x；SCA 对 4.1.3 的逐版本认证状态为待核实（证据缺口 ARCH-Q-001，非阻断，由实测闭环，实测前表述为"定版待验证"，认证完成后表述为"已适配"）。

回退方案。若实测阻塞，退候选 B（Boot 4.0.10 + Cloud 2025.1.5 + SCA 2025.1.0.0，接受 OSS 即将到期）；若 SCA starter 适配受阻，暂停引入 SCA 仅用 Nacos 原生 SDK（须重新裁决）。任何回退先跑 `./mvnw -q clean verify`、`dependency:tree` 与 `/actuator/health`，结果追加到自测记录，历史数据保持原样。

---

### 3.7 一期前端框架基座：纯 Vue 3 + Vite（ADR-0033 · L1）

需求。一期只做 Web H5，需确定前端框架与工程基座。现行 `03-04` §2、`03-07` §4.1 选 uni-app（Vue 3 + Vite 模板）；经理裁决舍弃 uni-app，验收口径为 `npm audit` 全量 0（含 devDependencies）。本条为架构师主笔的正式 L1 技术 ADR，取代 `03-07` §3 的产品侧端框架决策记录 ADR-MULTI-0001 在一期 H5 框架选型上的效力。

| 项 | 内容 |
| :--- | :--- |
| 编号 | ADR-0033 |
| 状态 | 已评审（经理于本轮批准 L1 切换；路径：草稿 → 评审中 → 已评审 → 被取代） |
| 层级 | L1（架构级 / 前端框架与工程基座），由架构师主笔、项目经理批准 |
| 决策者 | 架构师（角色职责手册 §3：技术选型 L1 决定权归架构师，项目经理批准） |
| 取代关系 | 取代 ADR-MULTI-0001（`03-07` §3）在一期 H5 框架选型上的效力；ADR-MULTI-0001 保留为产品侧端框架决策记录的历史定位，历史正文不删、不重写 |
| 背景与约束 | `01-00` §2/§3.1：一期只做 Web；`03-04` §2/§4、`03-07` §4 现行选 uni-app；经理裁决舍弃方向与验收口径 `npm audit` 全量 0（含 devDependencies）；Node 26.14.0 LTS 不变（附录 A） |

候选方案如下。

| 候选 | 说明 | 评估结论 |
| :--- | :--- | :--- |
| A 维持 uni-app（Vue 3 + Vite） | 保留 `@dcloudio/*` 编译器链、`pages.json` 路由、`uni.request` | 放弃：锁定依赖 `npm audit` 33 漏洞（21 high），全部来自编译器链及其传递依赖，12 包无锁定版本内修复路径，不满足全量 0 验收口径；`03-07` §3.3 代价 2/4 的"工具链并存 + 锁定风险"兑现 |
| B 纯 Vue 3 + Vite（采用） | Vue 3 + Vite + Vue Router + Pinia + TypeScript + SCSS，静态包 + Nginx | 采用：同版本 Node 探测 `npm audit` 全量 0（含 devDependencies）；`03-07` §3.3 回退方案预设目标；一期只有 Web，无需跨端编译能力 |
| C React / Taro | `03-07` §3.1 已评估 Taro，一期 H5 可用但主战场在 H5 / 小程序 | 放弃（一期）：违背 §3.1.1 单一 Vue 栈与 Vue 学习目标；Taro 留作二期小程序改选路径 |
| D 原生 JS / 无框架 | 最轻 | 放弃：`03-04` §6 五个 store 与组件化依赖 Vue 响应式；偏离 `03-04` §2 既定视图层 |

评估维度（沿用 §2.1 五维度 + 本决策特有维度）：

| 维度 | 候选 A（uni-app） | 候选 B（纯 Vue 3 + Vite） |
| :--- | :--- | :--- |
| 优势 | Vue 栈、一期 H5 与二期小程序零切换（历史优势） | Vue 栈契合、构建链短、依赖面小、H5 交付路径最直接 |
| 竞品 | 多端能力一期用不上 | 多端能力一期不需要；二期 / 三期另行选择 |
| 是否开源 / 许可 | Apache-2.0（框架源码），工具链另计 | Vue / Vite / Pinia / Vue Router / TS / Sass 均为 MIT 等宽松许可，许可负担不高于 A |
| 是否继续维护 | 官方路线调整：`03-07` §3.2 记载传统 uni-app App 平台 2027 初停维、未来 Web 推荐 uni-app x，锁定风险已列为 R-01 | 生态活跃；版本取探测时点兼容最新稳定版并锁定 |
| 社区资源 | 中文插件市场活跃 | Vue 3 / Vite 中文与英文文档极丰富，学习资料获取成本更低 |
| 验收可达性（特有） | `npm audit` 33 漏洞、12 包无锁定版本修复路径 → 不达标 | 探测 `npm audit` 全量 0 → 达标 |
| 学习目标契合（`01-00` §2） | 多端条件编译学习前置到一期 | 分布式后端学习主线不变；前端聚焦工程化本体；多端学习后移到二 / 三期 |

结论。采用候选 B，一期 H5 工程切换为纯 Vue 3 + Vite + Vue Router + Pinia + TypeScript + SCSS；Node 26.14.0 LTS 不变；`X-Client-Type` 固定 `web`；端差异继续由 BFF 承担。本 ADR 取代 ADR-MULTI-0001。

定版技术栈关键版本（引自 ARCH-001 评估草案 §3，以探测基线锁定精确版本）：

| 层 | 包 | 定版版本 | 类型 |
| :--- | :--- | :--- | :--- |
| 视图 | `vue` | `3.5.47` | dependencies |
| 路由 | `vue-router` | `5.7.1` | dependencies |
| 状态 | `pinia` | `4.1.0` | dependencies |
| 构建 | `vite` | `8.4.4` | devDependencies |
| 视图插件 | `@vitejs/plugin-vue` | `6.1.1` | devDependencies |
| 语言 | `typescript` | `6.0.3` | devDependencies |
| 类型检查 | `vue-tsc` | `3.4.1` | devDependencies |
| 样式 | `sass` | `1.109.0` | devDependencies |
| 运行时 | Node.js | `26.14.0 LTS（不变）` | 环境 |

请求层（原生 `fetch` 封装或 `axios`）由前端迁移时定版（L2 占位），若选 axios 须重跑全量 `npm audit`；`package-lock.json` 提交并锁定，`npm ci` 可复现，package.json 不再用 `^` 漂移。

代价

| # | 代价 | 承接方式 |
| :-- | :--- | :--- |
| 1 | `web/` 骨架需重写路由、请求与生命周期适配层（`pages.json` → Vue Router、`uni.request` → fetch/axios、`uni` 存储/导航 → 浏览器 API） | 一次性重写；BFF 契约与 store 职责保持不变，改动收敛在框架适配层 |
| 2 | 舍弃 uni-app 的多端复用红利：二期小程序不再能沿用同一工程 | 二期改选 Taro，三期 App / 鸿蒙路径调整，属经理裁决后接受的分期代价 |
| 3 | 版本较 `web/` 现状前移较大（Vue 3.4→3.5、Vite 5→8、Pinia 2→4、Router 5、TS 5→6），须以锁文件固定并跑通构建 | 上文定版表 + 下方验收项；探测仅证明安装与审计可达，构建兼容性由迁移后 `npm run build` 闭环 |
| 4 | 需同步三份正式文档的现行口径，并推进 ADR-MULTI-0001 状态变更 | 单文档串行、逐份落位，由对应角色主笔，本 ADR 不越界 |

回退方案

| 项 | 内容 |
| :--- | :--- |
| 触发条件 | 纯栈定版在实现阶段出现阻塞：①`npm audit` 全量 0 无法在锁定版本下保持；②`npm run build` / Nginx 静态部署 / BFF 联调任一环节受阻；③与 `03-03` 契约无法对齐且无适配路径 |
| 步骤 | 回到候选 A（uni-app H5）并按新 ADR 记录；或就地降级有问题的具体依赖版本并保留 `npm audit` 全量 0 达标的证据；无论哪种都须新增 ADR 写明取代关系，并同步 `03-01` / `03-04` / `03-07` |
| 边界 | 回退不改变 BFF 契约、五个 store 职责、九页面集合与静态部署形态（`03-07` §4.2～§4.4、`03-04` §5～§8） |

验证方式：以 ARCH-001 评估草案 §7 的 A-1～A-13 验收项为准；每项须留实测输出，未实测只写"待验证"，不得以推断代替输出。硬口径如下。

验收硬口径：零漏洞：

| 检查项 | 通过标准 | 证据 |
| :-- | :--- | :--- |
| A-1 `npm audit` 全量 0 | Node 26.14.0 下 `npm audit --audit-level=info` 输出 `found 0 vulnerabilities`，含 devDependencies | 命令输出留存 |
| 门禁（A-13） | `npm audit --audit-level=info`（全量口径）与 `npm ci && npm run build` 纳入 PR 预检，任一失败不得合并，由测试工程师签署 | 预检与签署记录 |

`npm audit` 全量 0 的保持策略（引自评估草案 §3）：

| 机制 | 做法 |
| :--- | :--- |
| 基线证据 | 纯栈探测同版本 Node 26.14.0 下 `npm audit` → `found 0 vulnerabilities`（含 devDependencies）；架构师只读复核复现该输出 |
| 锁定 | 以 lockfile 固定全部直接/传递依赖精确版本；构建用 `npm ci`，禁止用会改写 lock 的宽松安装 |
| overrides | 仅在某传递依赖出现漏洞且上游修复版本可用时定点提升；禁止大范围覆盖导致兼容性漂移；每次 override 后重跑 `npm audit` 与 `npm run build` |
| 升级触发条件 | ①`npm audit` 出现任一漏洞（含 devDependencies）；②上游发布安全补丁；③兼容性验收失败需调整版本；触发时增量升级并新增 / 更新 ADR，保留升级前后审计输出 |
| 定期门禁 | PR 预检加入 `npm audit --audit-level=info`（全量口径）与 `npm ci && npm run build`，任一失败不得合并 |
| axios 例外 | 若选用 axios 引入新传递依赖，须重新执行全量 `npm audit`；不为 0 则改回原生 `fetch` 封装 |

状态说明（经理裁决与本轮边界）：本轮经理裁决"全按草案建议走"，批准一期前端舍弃 uni-app、切换纯 Vue 3 + Vite 的 L1 切换，ADR-0033 状态直接推进为已评审。`03-07` §3 中 ADR-MULTI-0001 的状态需同步改为"被取代"，其时点为本 ADR 在 `03-01` 落定且状态为"已评审"之时；该状态变更由后续 `03-07` 派单执行，本轮不改 `03-07`，也不改 `03-04` / `web/**`。ADR-MULTI-0001 的历史正文与 `03-07` §3.3 回退方案表述保留。修订留痕走 Git，元信息区不写版本 / 日期 / 状态。

---

第三章由需求推导出 33 项技术决策，每项给出候选方案、五维度依据、结论、代价与回退方案。第四章给出定版版本矩阵、验证清单与调研证据。

---

## 四、定版版本与落地验证

本章是第三章结论的可执行清单：后端建 pom 按此取版本，测试按验证清单执行，闭环进行中的项登记在待验证清单。

### 4.1 定版版本矩阵

核心框架与平台：

| 组件 | 定版版本 | 关键约束 / 状态 |
| :--- | :--- | :--- |
| JDK | Java 25 LTS | Temurin 等自由发行版；Oracle 免费更新只到 2028-09 |
| Spring Boot | 4.1.3 | 取代 4.2.0；4.1.x OSS 至 2027-07-31 |
| Spring Cloud | 2025.1.5（Oakwood） | 取代 2026.0.0；官方兼容 Boot 4.0.x/4.1.x |
| Spring Framework / Security | 7.0.11 / 7.1.3 | 由 Boot BOM 传递管理，版本保持与 BOM 一致 |
| Jakarta EE | 11 | Java SE 17+ 基线 |
| 构建工具 | Maven 3.10.2 + wrapper 3.3.4 | 4.0.0-rc 为 preview，定版仅取正式版 |
| 容器 | Docker Engine 29.x + Compose v5.x | Engine/Compose 为 Apache 2.0 |
| 托管 / CI / 镜像 | GitHub 单一 monorepo + 目标服务器本地编译 + 内网 Registry 2（`192.168.1.61:30500`） | Actions 退为备份/按需触发，`ghcr.io` 备份链路 |
| 数据库 | MySQL 8.4 LTS | 8.0 已 EOL，新项目仅取受支持版本 |
| 虚拟化平台 | Proxmox VE：安装时最新稳定大版本 | AGPL-3.0；EOL `tba` 待核实 |
| 容器编排 | k3s：安装时最新稳定版 | Apache-2.0；3 VM（1 server + 2 agent）为门禁 |
| 中间件承载 | k3s 节点 VM；MySQL/Redis/RabbitMQ/Nacos/Nginx LXC；ES VM | Docker 仅在 VM/LXC 内运行 |

L1 组件版本矩阵（取当时兼容的最新稳定版）：

| 组件 | 定版版本 | 许可证 | 维护状态要点 |
| :--- | :--- | :--- | :--- |
| OpenFeign | 5.0.4（Cloud BOM） | Apache 2.0 | 仅版本占位，按需引入 |
| Nacos | Server 3.3.1 / Client 3.1.1 | Apache 2.0 | 3.3 默认开启客户端鉴权 |
| Spring Cloud Alibaba | 2025.1.0.0 | Apache 2.0 | V-02 已解除，唯一支持 Boot 4.x/Cloud 2025.1.x 稳定线 |
| Spring Cloud Gateway | 5.0.5（Cloud BOM） | Apache 2.0 | 仅版本占位 |
| Redis | 8.12 | AGPLv3/RSALv2/SSPLv1 | 合规登记；备选 Valkey |
| Elasticsearch | 9.5.7 | ELv2 / 源码可选 AGPLv3、SSPL | 合规登记；备选 OpenSearch |
| RabbitMQ | 4.4.1 | MPL 2.0 | 4.4 社区支持至 2027-07-31 |
| Sentinel | 1.8.9（SCA BOM） | Apache 2.0 | 仅版本占位，节奏偏慢 |
| Seata | 2.5.0（SCA BOM） | Apache 2.0（Incubating） | 仅版本占位 |
| Redisson | 4.8.0 | 社区版 Apache 2.0 | 活跃 |
| 对象存储 | SeaweedFS 4.47（本地）/ 阿里云 OSS（可选） | Apache 2.0 / 商业 | MinIO 保持在候选范围外 |
| Nginx | 1.30.8 stable | BSD-2-Clause | 每年 4 月切新 stable 分支 |
| BFF | 独立服务（随 Spring Boot） | Apache 2.0 | 自研服务 |

### 4.2 后端建 pom 的必须引入坐标

> 规则：子模块版本统一继承父 POM；版本仅在根 pom 的 parent / properties / dependencyManagement / pluginManagement 出现一次。BOM 导入顺序固定为 Boot parent（继承）→ Spring Cloud BOM（import）→ SCA BOM（import，必须最后）；以 `./mvnw dependency:tree` 核对。

| # | 用途 | groupId | artifactId | 版本 | 引入位置 |
| :-- | :--- | :--- | :--- | :--- | :--- |
| 1 | 父 POM | `org.springframework.boot` | `spring-boot-starter-parent` | `4.1.3` | 根 `<parent>` |
| 2 | Java 基线 | — | `java.version` | `25` | 根 `<properties>` |
| 3 | Cloud BOM | `org.springframework.cloud` | `spring-cloud-dependencies` | `2025.1.5` | 根 `dependencyManagement`，第 1 个 import |
| 4 | SCA BOM | `com.alibaba.cloud` | `spring-cloud-alibaba-dependencies` | `2025.1.0.0` | 根 `dependencyManagement`，第 2 个 import（最后） |
| 5 | 注册发现 starter | `com.alibaba.cloud` | `spring-cloud-starter-alibaba-nacos-discovery` | `2025.1.0.0`（由 #4 管） | 服务 `<dependencies>`，版本由 #4 管理 |
| 6 | 配置中心 starter | `com.alibaba.cloud` | `spring-cloud-starter-alibaba-nacos-config` | `2025.1.0.0`（由 #4 管） | 同上，用 `spring.config.import` |
| 7 | Web starter | `org.springframework.boot` | `spring-boot-starter-web` | `4.1.3`（由 #1 管） | 服务，保留现有 |
| 8 | 健康端点 | `org.springframework.boot` | `spring-boot-starter-actuator` | `4.1.3`（由 #1 管） | 服务，`/actuator/health` 基线 |
| 9 | 打包插件 | `org.springframework.boot` | `spring-boot-maven-plugin` | `4.1.3`（由 #1 管） | 根 `<pluginManagement>` |
| 10 | 编译插件 | `org.apache.maven.plugins` | `maven-compiler-plugin` | 由 #1 管 | 根 `<pluginManagement>`，`<release>${java.version}</release>` |
| 11 | Wrapper 插件 | `org.apache.maven.plugins` | `maven-wrapper-plugin` | `3.3.4` | 根 `<pluginManagement>` |
| 12 | Maven 发行版 | — | `apache-maven` | `3.10.2` | `.mvn/wrapper/maven-wrapper.properties` |
| 13 | Lombok | `org.projectlombok` | `lombok` | 由 #1 管 | 根 `<dependencies>`，`optional=true` |
| 14 | Nacos 客户端 | `com.alibaba.nacos` | `nacos-client` | `3.1.1` | 传递依赖，由 starter 引入 |

仅版本占位、引入时点随对应业务阶段：Gateway 5.0.5、OpenFeign 5.0.4、Sentinel 1.8.9、Seata 2.5.0；MyBatis-Plus / Knife4j / JWT 为 L2 待定版项，版本在 L2 ADR 确定并引入，实测后另开 ADR。

部署侧（由运维清单管理）：Nacos Server 3.3.1（Java 17+，3.3 默认鉴权）、JDK Temurin 25 LTS（25.0.5.1 已实测）。

### 4.3 验证清单（通过标准）

| 检查项 | 通过标准 |
| :--- | :--- |
| JDK 基线 | `java -version` 为 25（自由发行版）；最小服务本地与容器内启动 |
| Spring 版本 | `dependency:tree` 显示 Boot 4.1.3 / Cloud 2025.1.5（模块 5.0.x）/ Framework 7.0.11 / Security 7.1.3；旧口径 4.2/2026.0/7.1/7.2 已被 ADR-0029 取代 |
| 构建 | 干净环境 `./mvnw -q clean verify` 成功；目标服务器本地编译同命令 |
| 容器编排 | PVE 上 3 台 k3s VM；`kubectl get nodes` 三节点 Ready；最小服务 2 副本跨节点调度并 Service 可达 |
| 本地开发编排 | `docker compose -f deploy/docker-compose.yml up -d` 起最小服务 + MySQL 8.4（本地/回退路径） |
| 中间件落位 | MySQL/Redis/RabbitMQ/Nacos 在 LXC、ES 在 VM、Nginx 在 LXC；Docker 仅在 VM/LXC 内运行 |
| 数据库 | 建库建表脚本可执行，完成一次读写与事务回滚 |
| CI 门禁 | 目标服务器拉源码 → 编译 → 单测 → 接口冒烟 → kaniko 打镜像推内网 Registry 2 全通过 |
| 镜像标签 | tag 固定为 commit SHA，`latest` 保持在范围外，k3s 拉取内网镜像成功 |
| 密钥 | 口令/Token 全部走 Secrets 注入 K8s Secret / `imagePullSecrets`，仓库与日志保持零明文 |
| 部署与回滚 | 3 节点部署后冒烟通过；上一成功 SHA 重新 apply + 冒烟回滚演练成功；入口经 Nginx 转发到 Gateway `30080` |
| 触发链路 | 目标服务器本地编译 → 打镜像 → 推内网 Registry → k3s 起 Pod 并冒烟；Argo CD/CI 推送仅备选 |
| 资源实测 | `free -h` / `pvesh` / `kubectl top` 复核统一配额（客机约 21.5G + 宿主 4G、缓冲约 2.5G、ES 3G/heap 1.5G、客机 vCPU 12/物理 8 = 1.5×）；3 节点部署与压力验证执行完成是判通过的前提 |

### 4.4 待验证项（务必在对应阶段闭环）

| 编号 | 待验证内容 |
| :--- | :--- |
| V-01 | Spring Boot 4.2.x 的 OSS 支持终止日期（定版 4.1.3 后仅作参照） |
| V-02 | 已闭环：SCA 的 2026.x 保持缺位，Cloud 2026.0 在适配范围外；定版 SCA 2025.1.0.0 + Boot 4.1.3 + Cloud 2025.1.5。残留"Boot 4.1.3 逐版本认证待核实"登记为问题单 ARCH-Q-001（非阻断） |
| V-03 | Nacos 3.3.1 + SCA 2025.1.0.0 在 Boot 4.1.3 下的注册/配置实测 |
| V-04 | Sentinel 1.8.10 对 Spring Boot 4.2 / RestClient 的适配器兼容性 |
| V-05 | Apache Seata 2.7.0 的 GA 状态及其 SCA 适配版本 |
| V-06 | IK 分词器匹配 Elasticsearch 9.5.x 的构建状态 |
| V-08 | GitHub Actions 备份链路当前额度与条款（以官网实时为准） |
| V-09 | Jakarta EE 12 发布状态及其与 Boot 4.2 的关系 |
| V-12 | 部分闭环：硬件层已实测（SVM 开启、内存 available 28Gi）；3 节点部署、Ready、跨节点调度、配额复核、压力验证的执行状态为待执行，"已通过"仅在实测完成后写入 |
| V-13 | 内网 Registry 2（`192.168.1.61:30500`）连通性、SHA 镜像拉取与磁盘挂载 |
| V-14 | 部署触发链路实测（目标服务器本地编译 → 打镜像 → 推 Registry → k3s 起 Pod 冒烟/回滚）；Argo CD/CI 推送仅备选，启用前须安全评审 |
| V-15 | k3s 自身 EOL、上游 K8s 1.37 支持窗口、PVE 9 线 EOL `tba` 具体日期 |
| V-16 | k3s `--disable traefik --disable servicelb` 后内置入口工作负载数量为零；Nginx → Gateway Header 透传实测 |
| V-17 | BIOS 中 AMD-V/SVM 开启、PVE 版本与磁盘健康（硬件层已确认 SVM 与版本，2T 盘初始化仍待闭环） |
| V-18 | LXC 实际能力与备份恢复演练；ES 内核参数与 Snapshot API 备份恢复 |

> V-07（Gradle 版本）、V-10（MinIO 旧镜像引用保持为零）、V-11（uni-app 路线）、V-19～V-22 等条目按原登记执行；本文仅列与选型直接相关者，完整台账见质量记录。

### 4.5 调研重要发现（必须让项目组知悉）

| 发现 | 对选型的影响 |
| :--- | :--- |
| MinIO 社区版已停止维护并从 Docker Hub 下架 | MinIO 保持在候选范围外，改 SeaweedFS / 阿里云 OSS，旧教程退出使用 |
| MySQL 8.0 已于 2026-04-30 EOL | "MySQL 8.x"收敛到 8.4 LTS |
| Redis 8 许可证变为 AGPLv3/RSALv2/SSPLv1 | 合规登记，保留 Valkey 切换路径 |
| Elasticsearch 默认发行版为 ELv2（source-available 许可） | 合规登记，保留 OpenSearch 切换路径 |
| SCA 当前公开线适配到 Boot 4.x / Cloud 2025.1.x，2026.x 处于待发布状态 | 最大技术风险，触发整个 Spring 基线降级（3.6） |
| Sentinel 1.8.10 发布节奏偏慢 | 准备 Resilience4j 兜底 |
| Seata 仍为 Apache Incubating | 版本由 L2 ADR 锁定 |
| Java 25 的 Oracle 免费更新仅到 2028-09 | 采用 Temurin 等自由发行版 |
| 部署触发改为目标服务器本地编译 + 内网 Registry 2，Argo CD 降为备选 | ADR-0006/0024 按现行口径，Argo CD/CI 推送启用前须安全评审 |
| 3 台 k3s VM 为门禁、ES 直接 VM、内存按实测 available 28Gi | 取代早期"1 server 多节点仅验证""ES 先 LXC"建议；统一配额，门禁维持原状 |
| PVE / k3s 按"安装时最新稳定版"确定，9.3 / v1.37.3 仅作历史参照 | 安装后记精确版本与来源，EOL 一律待核实 |

### 4.6 ADR 编号规范

| 规则 | 内容 |
| :--- | :--- |
| 编号 | `ADR-NNNN`，四位数字，从 ADR-0001 起按创建顺序递增；一经分配保持唯一、保持顺序固定 |
| 粒度 | 一项决策一条 ADR；复合决策拆分；L2 允许增量追加 |
| 状态 | 草稿 → 评审中 → 已评审 → 被取代；被取代时新 ADR 必须写明"取代 ADR-XXXX" |
| 归属 | L0/L1 由架构师主笔（L0 联合运维）；L2 由架构师 + 后端 |
| 落位 | 统一追加到本文档，评审时核对状态与元信息 |
| 待核实字段 | 依赖外部实测/官方证据的条目，状态保持"已评审"并显式标注"待核实/待验证"，候选在证据闭环后转为结论 |

ADR 索引（本文 33 条决策的编号对照，编号自 ADR-0001 至 ADR-0033）：

| 编号 | 主题 | 对应章节 |
| :--- | :--- | :--- |
| ADR-0001 | Java 版本 | 3.1.1 |
| ADR-0002 / 0029 | 应用框架（最初 4.2.x → 降级 4.1.3） | 3.1.2 / 3.6 |
| ADR-0003 / 0029 | 微服务列车（最初 2026.0.x → 降级 2025.1.5） | 3.1.3 / 3.6 |
| ADR-0004 / 0026 | 构建工具 / Maven 聚合工程 | 3.1.4 |
| ADR-0005 | 容器与本地编排 | 3.5.1 |
| ADR-0006 | 代码托管与 CI/CD | 3.5.2 |
| ADR-0007 | 关系数据库 MySQL | 3.2.1 |
| ADR-0008 | 远程调用 OpenFeign | 3.3.1 |
| ADR-0009 / 0028 | 注册配置中心 Nacos / SCA 适配 | 3.3.2 |
| ADR-0010 / 0025 | 网关 Gateway / 入口边界 | 3.3.3 |
| ADR-0011 | 缓存 Redis | 3.2.2 |
| ADR-0012 | 搜索 Elasticsearch | 3.2.3 |
| ADR-0013 | 消息队列 RabbitMQ | 3.4.1 |
| ADR-0014 | 限流熔断 Sentinel | 3.3.4 |
| ADR-0015 | 分布式事务 Seata | 3.3.5 |
| ADR-0016 | 分布式锁 Redisson | 3.3.6 |
| ADR-0017 | 对象存储 SeaweedFS / OSS | 3.2.4 |
| ADR-0018 / 0025 | 反向代理 Nginx / 唯一入口 | 3.4.2 / 3.3.3 |
| ADR-0019 | BFF 层方案 | 3.4.3 |
| ADR-0020 | 虚拟化平台 Proxmox VE | 3.5.3 |
| ADR-0021 | 容器编排 k3s | 3.5.4 |
| ADR-0022 | 有状态中间件承载边界 | 3.5.5 |
| ADR-0023 | 部署基线范围与 HA 界线 | 3.5.6 |
| ADR-0024 | 镜像、Secrets 与回滚链路 | 3.5.7 |
| ADR-0027 / 0028 / 0029 | Spring 基线兼容定版 | 3.6 |
| ADR-0030 | 配置格式统一 YAML | 3.1.5 |
| ADR-0031 | 购物车主库与过期归档（Redis 主存 + MySQL 归档） | 3.2.5 |
| ADR-0032 | 商户（seller）隔离方案 | 3.2.6 |
| ADR-0033 | 一期前端舍弃 uni-app、切换纯 Vue 3 + Vite | 3.7 |

---

## 附录：实测证据

### A. 本地最小开发工具链实测（2026-12-05）

仅验证本机"工具链安装 + 命令可用性"，；最小 Spring Boot 工程构建、中间件与 k3s 部署的验证状态为待执行。

| 工具 | 安装方式 | 实测版本 | 结论 |
| :--- | :--- | :--- | :--- |
| JDK 25 LTS | winget Temurin 25（官方 SHA 校验） | `openjdk version "25.0.5.1" ... LTS`，Temurin 25.0.5.1+2 | 一致 |
| Maven | 官方 zip + `.sha512` 校验 | `Apache Maven 3.10.2` | 一致 |
| Node.js | winget OpenJS.NodeJS.LTS | `v26.14.0`（LTS） | 本机构建工具链版本；后端运行时仍为 Java，ADR-0019 将 Node BFF 保持在范围外 |

`JAVA_HOME` 与 `Path` 已持久化。Agent Bash 的 PATH 前置了自带 Node 22.23.4，裸 `node -v` 显示 22 源于路径遮蔽，安装保持正常；普通终端按用户 Path 解析到 26.14.0。本层最小工程构建、健康端点与中间件验证的执行状态为待执行，"已通过"仅在实测完成后写入；`mvnw clean verify`、Boot 依赖可得性与健康端点 UP 由后端在自测记录中实测。

### B. 配置格式迁移执行记录（2026-12-08）

| 项 | 结果 |
| :--- | :--- |
| `application.properties` → `application.yml` | 新增 yml、删除 properties 源文件，Data ID 后缀改 `.yml` |
| Nacos 侧 Data ID | 新建 `application.yml`（id=787、yaml）并发布成功；旧 properties Data ID（id=664）已删除，回读 `20004 Config not exist` |
| 迁移后启动实测 | `java -jar`（Java 25 / Boot 4.1.3）日志 `Load config[dataId=application.yml] success`、`Started ... in 2.075 seconds`、Nacos 注册完成；`/actuator/health` 返回 `UP`、HTTP 200；日志中 `application.properties` 出现 0 次 |
| 离线解析校验 | 用 Boot 4.1.3 实际依赖的 snakeyaml 2.6 解析 `PARSE_OK`，各配置项正确 |

> 服务侧与 Nacos 侧迁移、启动实测三项均已完成，该链路已跑通；删除旧 Data ID 后复启仍 health UP 200。当前源码与 Nacos 侧均仅存 `.yml` 单一格式。

### C. 关键证据 URL（2026-12 查询）

- Spring Boot 支持策略与版本：`https://spring.io/projects/spring-boot#support`；`https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/maven-metadata.xml`
- Boot 4.1.3 BOM（Framework 7.0.11 / Security 7.1.3 / Tomcat 11.0.27 / snakeyaml 2.6）：`https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.1.3/spring-boot-dependencies-4.1.3.pom`
- Cloud 2025.1.5 / 2026.0.0 发布公告：`https://spring.io/blog/2026/11/20/spring-cloud-2025-1-5-has-been-released`、`https://spring.io/blog/2026/11/20/spring-cloud-2026-0-0-has-been-released`
- SCA 版本与适配：`https://repo.maven.apache.org/maven2/com/alibaba/cloud/spring-cloud-alibaba-dependencies/maven-metadata.xml`；`https://github.com/alibaba/spring-cloud-alibaba/releases`
- Nacos 3.3.1 与升级手册：`https://github.com/alibaba/nacos/releases/tag/3.3.1`；`https://nacos.io/docs/latest/manual/admin/upgrading/`
- Maven 历史与 wrapper：`https://maven.apache.org/docs/history.html`；`https://repo.maven.apache.org/maven2/org/apache/maven/plugins/maven-wrapper-plugin/maven-metadata.xml`

> 事实口径：凡"待验证/待核实"的条目（如 PVE 9 线 EOL、k3s 固定 EOL、ES IK 兼容、Seata 2.7 GA、Boot 4.1.3 逐版本认证）均以实测结论为准；实测完成后回写本文对应章节，历史记录保持原样。

---

## 本章小结

- 三十三项技术决策按五维度调研、三层决策时点推进，每项写明需求、候选、结论、代价与回退，编号一经分配保持固定。
- 基座统一为 Java 25 LTS + Spring Boot 4.1.3 + Spring Cloud 2025.1.5 + SCA 2025.1.0.0，因 SCA 适配约束由早期 4.2.0 / 2026.0.x 降级，完整决策链见 3.6。
- 数据层选 MySQL 8.4 LTS、Redis 8.12、Elasticsearch 9.5.x、SeaweedFS 本地加阿里云 OSS 可选，购物车以 Redis Hash 主存、MySQL 归档。
- 治理层按 OpenFeign、Nacos、Gateway、Sentinel、RabbitMQ 等组件落地，Seata 与 Redisson 留待二期；部署基座为 Docker、GitHub 单一 monorepo、PVE 加 k3s。
- 定版版本矩阵、建 pom 坐标、验证清单与待验证项集中在第四章，实测证据在附录；待验证项以实测结论为准并回写对应章节。

