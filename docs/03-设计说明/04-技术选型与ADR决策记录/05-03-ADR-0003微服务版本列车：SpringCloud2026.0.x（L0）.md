| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04-05-03 |
| 文档类型 | 技术选型与 ADR 决策记录（章节） |
| 负责角色 | 架构师 |
| 版本 | v1.5 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：04-技术选型与ADR决策记录；章节序号：5.3（第 5 节 · ADR-0003）

> **已被取代（2026-12-07，ZL-20261207-01）**：本 ADR 的 Cloud 2026.0.x 在 M4 工程中由 [ADR-0029](./14-ADR-0029Boot降级决策（L0-L1）.md) 取代为 **Cloud 2025.1.5（Oakwood）**，原因是 SCA 无 2026.x 线（[ADR-0028](./13-ADR-0028V-02结论SCA适配判定（L1）.md)）。原文保留作为决策轨迹，不得据此建 pom；以第 10 章《M4 工程实现版本清单》为准。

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

