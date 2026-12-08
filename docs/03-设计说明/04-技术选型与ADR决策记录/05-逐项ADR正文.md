| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04-05-逐项ADR正文 |
| 文档类型 | 技术选型与 ADR 决策记录（章节） |
| 负责角色 | 架构师 |
| 版本 | v1.6 |
| 日期 | 2026-12-07 |
| 状态 | 草稿 |

> 所属文档：04-技术选型与ADR决策记录；章节序号：5

## 5. 逐项 ADR 正文

> 每条 ADR 统一结构：背景与约束 → 五维度调研 → 候选评估表 → 结论 → 代价 → 回退方案 → 验证方式。"维护状态"一律以 2026-12 事实描述。
> **2026-12-07 增量**：ADR-0027～0029 的正文放在本文档章节子目录的第 12～14 章（不在 05-xx 子文件序列中），见下方导航末尾三行；ADR-0002/0003 在 M4 基线中已被 ADR-0029 取代，原文保留。


### 第 5 节子文件导航

| 序号 | 子文件名 | ADR 标题 | 一句话摘要 |
| :--- | :--- | :--- | :--- |
| 01 | [05-01-ADR-0001Java版本（L0）.md](./05-01-ADR-0001Java版本（L0）.md) | ADR-0001 Java 版本（L0） | Java 25 LTS，统一基线。 |
| 02 | [05-02-ADR-0002应用框架：SpringBoot4.2.x（L0）.md](./05-02-ADR-0002应用框架：SpringBoot4.2.x（L0）.md) | ADR-0002 应用框架：Spring Boot 4.2.x（L0） | Spring Boot 4.2.x。 |
| 03 | [05-03-ADR-0003微服务版本列车：SpringCloud2026.0.x（L0）.md](./05-03-ADR-0003微服务版本列车：SpringCloud2026.0.x（L0）.md) | ADR-0003 微服务版本列车：Spring Cloud 2026.0.x（L0） | Spring Cloud 2026.0.x（Paddington）。 |
| 04 | [05-04-ADR-0004构建工具（L0）.md](./05-04-ADR-0004构建工具（L0）.md) | ADR-0004 构建工具（L0） | Maven 3.10.2 + mvnw wrapper。 |
| 05 | [05-05-ADR-0005容器与本地编排（L0）.md](./05-05-ADR-0005容器与本地编排（L0）.md) | ADR-0005 容器与本地编排（L0） | 本地 Docker Engine 29.x + Compose v5.x；M0.5 目标环境用 k3s 3 节点，以 OCI 镜像衔接。 |
| 06 | [05-06-ADR-0006代码托管与CI-CD（L0）.md](./05-06-ADR-0006代码托管与CI-CD（L0）.md) | ADR-0006 代码托管与 CI/CD（L0） | GitHub 单一 monorepo（CNB/Gitee 未采纳）；目标服务器本地编译 → 内网 Registry 2（`192.168.1.61:30500`）→ k3s 拉内网镜像起 Pod；Actions 退为备份/按需触发；SHA tag 与 Secret 注入不变。 |
| 07 | [05-07-ADR-0007关系数据库（L0）.md](./05-07-ADR-0007关系数据库（L0）.md) | ADR-0007 关系数据库（L0） | MySQL 8.4 LTS（非 8.0）。 |
| 08 | [05-08-ADR-0008远程调用：OpenFeign（L1）.md](./05-08-ADR-0008远程调用：OpenFeign（L1）.md) | ADR-0008 远程调用：OpenFeign（L1） | Spring Cloud OpenFeign 5.1.0。 |
| 09 | [05-09-ADR-0009注册中心+配置中心：Nacos（L1）.md](./05-09-ADR-0009注册中心+配置中心：Nacos（L1）.md) | ADR-0009 注册中心 + 配置中心：Nacos（L1） | Nacos 3.3.x（Spring Cloud Alibaba 适配待验证）。 |
| 10 | [05-10-ADR-0010网关：SpringCloudGateway（L1）.md](./05-10-ADR-0010网关：SpringCloudGateway（L1）.md) | ADR-0010 网关：Spring Cloud Gateway（L1） | Spring Cloud Gateway 5.1.0。 |
| 11 | [05-11-ADR-0011缓存：Redis（L1）.md](./05-11-ADR-0011缓存：Redis（L1）.md) | ADR-0011 缓存：Redis（L1） | Redis 8.x（AGPLv3 许可需登记；备选 Valkey）。 |
| 12 | [05-12-ADR-0012搜索：Elasticsearch（L1）.md](./05-12-ADR-0012搜索：Elasticsearch（L1）.md) | ADR-0012 搜索：Elasticsearch（L1） | Elasticsearch 9.5.x（ELv2 许可需登记）。 |
| 13 | [05-13-ADR-0013消息队列：RabbitMQ（L1）.md](./05-13-ADR-0013消息队列：RabbitMQ（L1）.md) | ADR-0013 消息队列：RabbitMQ（L1） | RabbitMQ 4.4.x。 |
| 14 | [05-14-ADR-0014限流熔断：Sentinel（L1）.md](./05-14-ADR-0014限流熔断：Sentinel（L1）.md) | ADR-0014 限流熔断：Sentinel（L1） | Sentinel 1.8.10（规则持久化二期）。 |
| 15 | [05-15-ADR-0015分布式事务：Seata（L1）.md](./05-15-ADR-0015分布式事务：Seata（L1）.md) | ADR-0015 分布式事务：Seata（L1） | Seata（AT 模式，版本以 SCA 适配矩阵为准）。 |
| 16 | [05-16-ADR-0016分布式锁：Redisson（L1）.md](./05-16-ADR-0016分布式锁：Redisson（L1）.md) | ADR-0016 分布式锁：Redisson（L1） | Redisson 4.8.x（社区版）。 |
| 17 | [05-17-ADR-0017对象存储：SeaweedFS-阿里云OSS（L1）.md](./05-17-ADR-0017对象存储：SeaweedFS-阿里云OSS（L1）.md) | ADR-0017 对象存储：SeaweedFS / 阿里云 OSS（L1） | 本地 SeaweedFS + 可选阿里云 OSS；不选用 MinIO。 |
| 18 | [05-18-ADR-0018反向代理-静态资源：Nginx（L1）.md](./05-18-ADR-0018反向代理-静态资源：Nginx（L1）.md) | ADR-0018 反向代理 / 静态资源：Nginx（L1） | Nginx 1.30 stable；补注 k3s 内置 Traefik 禁用、Nginx 唯一最外层入口（结论不变）。 |
| 19 | [05-19-ADR-0019BFF层方案（L1）.md](./05-19-ADR-0019BFF层方案（L1）.md) | ADR-0019 BFF 层方案（L1） | 独立 BFF 服务（不用网关聚合做主方案）。 |
| 20 | [05-20-ADR-0020虚拟化平台：ProxmoxVE（L0）.md](./05-20-ADR-0020虚拟化平台：ProxmoxVE（L0）.md) | ADR-0020 虚拟化平台：Proxmox VE（L0） | 选 PVE，安装时最新稳定大版本，AGPL-3.0。 |
| 21 | [05-21-ADR-0021容器编排：轻量k3s（L0）.md](./05-21-ADR-0021容器编排：轻量k3s（L0）.md) | ADR-0021 容器编排：轻量 k3s（L0） | k3s，3 节点（1 server + 2 agent）为 M0.5 门禁，Apache-2.0；HA/多活仍范围外。 |
| 22 | [05-22-ADR-0022有状态中间件承载边界（L0）.md](./05-22-ADR-0022有状态中间件承载边界（L0）.md) | ADR-0022 有状态中间件承载边界（L0） | k3s 节点 VM；MySQL/Redis/RabbitMQ/Nacos LXC；ES 直接 VM；Nginx LXC；禁止宿主直跑 Docker。 |
| 23 | [05-23-ADR-0023M0.5部署基线范围与HA界线（L0）.md](./05-23-ADR-0023M0.5部署基线范围与HA界线（L0）.md) | ADR-0023 M0.5 部署基线范围与 HA 界线（L0） | 学习验证环境、非生产 HA；3 节点仅调度演练但为验收条件。 |
| 24 | [05-24-ADR-0024k3s下镜像、Secrets与回滚链路（L0）.md](./05-24-ADR-0024k3s下镜像、Secrets与回滚链路（L0）.md) | ADR-0024 k3s 下镜像、Secrets 与回滚链路（L0） | 内网 Registry 2（`192.168.1.61:30500`）+ SHA tag + imagePullSecrets + K8s Secret；回滚 = 上一成功 SHA 重新 apply + 冒烟；现行触发 = 目标服务器本地编译后自动部署，Argo CD 拉取式 GitOps 仅备选（已被 2026-12-06 裁决取代）。 |
| 25 | [05-25-ADR-0025网关入口：Nginx+SpringCloudGateway（L1）.md](./05-25-ADR-0025网关入口：Nginx+SpringCloudGateway（L1）.md) | ADR-0025 网关入口：Nginx + Spring Cloud Gateway（L1） | Nginx LXC 唯一最外层，k3s 禁用内置 Traefik/ServiceLB；ADR-0018 结论不变。 |
| 26 | [05-26-ADR-0026Maven聚合工程与依赖版本管理方案（L0）.md](./05-26-ADR-0026Maven聚合工程与依赖版本管理方案（L0）.md) | ADR-0026 Maven 聚合工程与依赖版本管理方案（L0） | 根 pom 同时作聚合器与父；dependencyManagement 只声明版本，子模块禁写 version；三层版本叠加。 |
| 27 | [12-ADR-0027M4工程版本矩阵定版（L0-L1）.md](./12-ADR-0027M4工程版本矩阵定版（L0-L1）.md) | ADR-0027 M4 工程版本矩阵定版（L0/L1） | Boot 4.1.3 + Cloud 2025.1.5 + SCA 2025.1.0.0；Java 25 LTS 不变。 |
| 28 | [13-ADR-0028V-02结论SCA适配判定（L1）.md](./13-ADR-0028V-02结论SCA适配判定（L1）.md) | ADR-0028 V-02 结论：SCA 适配判定（L1） | SCA 与 Cloud 2026.0 不适配；V-02 占位解除。 |
| 29 | [14-ADR-0029Boot降级决策（L0-L1）.md](./14-ADR-0029Boot降级决策（L0-L1）.md) | ADR-0029 Boot 降级决策（L0/L1） | 4.2.0→4.1.3；取代 ADR-0002/0003 的 M4 基线。 |
