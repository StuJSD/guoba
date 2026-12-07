| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04-04-ADR汇总表 |
| 文档类型 | 技术选型与 ADR 决策记录（章节） |
| 负责角色 | 架构师 |
| 版本 | v1.5 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：04-技术选型与ADR决策记录；章节序号：4

## 4. ADR 汇总表

| 编号 | 主题 | 层级 | 结论 | 状态 |
| :--- | :--- | :--- | :--- | :--- |
| ADR-0001 | Java 版本 | L0 | Java 25 LTS，统一基线 | 草稿 |
| ADR-0002 | 应用框架 | L0 | Spring Boot 4.2.x | 草稿 |
| ADR-0003 | 微服务版本列车 | L0 | Spring Cloud 2026.0.x（Paddington） | 草稿 |
| ADR-0004 | 构建工具 | L0 | Maven 3.10.2 + `mvnw` wrapper | 草稿 |
| ADR-0005 | 容器与本地编排 | L0 | 本地 Docker Engine 29.x + Compose v5.x；M0.5 目标环境用 k3s 3 节点（ADR-0021），以 OCI 镜像衔接 | 已评审（更新） |
| ADR-0006 | 代码托管与 CI/CD | L0 | GitHub 单一 monorepo（CNB/Gitee 未采纳）；目标服务器本地编译 → 内网 Registry 2（`192.168.1.61:30500`）→ k3s 拉内网镜像起 Pod；Actions 退为备份/按需触发，SHA tag 与 Secret 注入不变 | 已评审（总裁裁决更新） |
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
| ADR-0018 | 反向代理 / 静态资源 | L1 | Nginx 1.30 stable；补注 k3s 内置 Traefik 禁用、Nginx 唯一最外层入口（结论不变） | 已评审（补注） |
| ADR-0019 | BFF 层方案 | L1 | 独立 BFF 服务（不用网关聚合做主方案） | 草稿 |
| ADR-0020 | 虚拟化平台：Proxmox VE | L0 | 选 PVE，安装时最新稳定大版本，AGPL-3.0 | 已评审（总裁 D-07） |
| ADR-0021 | 容器编排：轻量 k3s | L0 | k3s，3 节点（1 server + 2 agent）为 M0.5 门禁，Apache-2.0；HA/多活仍范围外 | 已评审（总裁 D-05/D-07） |
| ADR-0022 | 有状态中间件承载边界 | L0 | k3s 节点 VM；MySQL/Redis/RabbitMQ/Nacos LXC；ES 直接 VM；Nginx LXC；禁止宿主直跑 Docker | 已评审（总裁裁决取代 `27` 建议） |
| ADR-0023 | M0.5 部署基线范围与 HA 界线 | L0 | 学习验证环境、非生产 HA；3 节点仅调度演练但为验收条件 | 已评审（总裁 D-01/D-03） |
| ADR-0024 | k3s 下镜像、Secrets 与回滚链路 | L0 | 内网 Registry 2（`192.168.1.61:30500`）+ SHA tag + imagePullSecrets + K8s Secret；回滚 = 上一成功 SHA 重新 apply + 冒烟；现行触发 = 目标服务器本地编译后自动部署，Argo CD 拉取式 GitOps 仅备选（已被 2026-12-06 裁决取代） | 已评审（触发机制联合定稿） |
| ADR-0025 | 网关入口：Nginx + Gateway | L1 | Nginx LXC 唯一最外层，k3s 禁用内置 Traefik/ServiceLB；ADR-0018 结论不变 | 已评审（纪要 C-09，总裁 M-03/M-04 批准） |
| ADR-0026 | Maven 聚合工程与依赖版本管理 | L0 | 根 pom 同时作聚合器与父；dependencyManagement 只声明版本，子模块禁写 version；继承 Boot → import Cloud BOM → 自有属性三层叠加 | 草稿（新增，待阶段门评审） |

---

