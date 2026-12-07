| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04-05-08 |
| 文档类型 | 技术选型与 ADR 决策记录（章节） |
| 负责角色 | 架构师 |
| 版本 | v1.5 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：04-技术选型与ADR决策记录；章节序号：5.8（第 5 节 · ADR-0008）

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

