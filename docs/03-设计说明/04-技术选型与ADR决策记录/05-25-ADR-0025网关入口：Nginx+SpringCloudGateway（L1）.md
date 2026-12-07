| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04-05-25 |
| 文档类型 | 技术选型与 ADR 决策记录（章节） |
| 负责角色 | 架构师 |
| 版本 | v1.5 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：04-技术选型与ADR决策记录；章节序号：5.25（第 5 节 · ADR-0025）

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

