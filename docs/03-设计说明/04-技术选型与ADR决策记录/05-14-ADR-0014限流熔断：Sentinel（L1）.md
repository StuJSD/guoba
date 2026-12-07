| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04-05-14 |
| 文档类型 | 技术选型与 ADR 决策记录（章节） |
| 负责角色 | 架构师 |
| 版本 | v1.5 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：04-技术选型与ADR决策记录；章节序号：5.14（第 5 节 · ADR-0014）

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

