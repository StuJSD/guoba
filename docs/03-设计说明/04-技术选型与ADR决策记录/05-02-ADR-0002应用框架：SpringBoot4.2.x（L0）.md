| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04-05-02 |
| 文档类型 | 技术选型与 ADR 决策记录（章节） |
| 负责角色 | 架构师 |
| 版本 | v1.5 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：04-技术选型与ADR决策记录；章节序号：5.2（第 5 节 · ADR-0002）

> **已被取代（2026-12-07，ZL-20261207-01）**：本 ADR 的 Boot 4.2.x 在 M4 工程中由 [ADR-0029](./14-ADR-0029Boot降级决策（L0-L1）.md) 取代为 **Boot 4.1.3**（Cloud 同步降为 2025.1.5）。原文保留作为决策轨迹，不得据此建 pom；以第 10 章《M4 工程实现版本清单》为准。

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

