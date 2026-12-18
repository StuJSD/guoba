# guoba（锅巴）商城

以谷粒商城为学习参照、从零开发的一套电商学习项目。目标是用真实项目的完整流程（立项 → 需求 → 设计 → 开发 → 测试 → 部署）串联学习。

## 目录结构

```
guoba/
├── docs/              # 全部 Markdown 文档，入口见 docs/index.md
├── services/          # 各微服务，一服务一目录
├── deploy/            # 容器编排、流水线、环境配置
├── tests/             # 接口自动化、压测脚本
└── .github/workflows/ # CI 流水线
```

## 文档入口

唯一入口：[docs/index.md](docs/index.md) —— 索引登记全部文档，可进入任一文档及大文档的章节。

常用文档：

- [01-00 项目章程](docs/01-规范章程/00-项目章程.md)：范围、角色、里程碑、文档路线图
- [03-00 系统架构设计](docs/03-设计说明/00-系统架构设计.md)：服务边界、接口契约、横切面设计
- [03-01 技术选型与 ADR 决策记录](docs/03-设计说明/01-技术选型与ADR决策记录.md)：ADR 与技术选型
- [05-00 阶段开发与自测记录](docs/05-质量记录/00-阶段开发与自测记录.md)：最小工程实测记录
- [05-01 测试计划与测试报告](docs/05-质量记录/01-测试计划与测试报告.md)：测试计划与质量门禁
- [05-03 缺陷清单与质量门禁记录](docs/05-质量记录/03-缺陷清单与质量门禁记录.md)：质量门禁执行与签署
- [01-01 代码托管与协作规范](docs/01-规范章程/01-代码托管与协作规范.md)：GitHub 单一 monorepo 协作规范
- [03-09 后台管理接口详细设计](docs/03-设计说明/09-后台管理接口详细设计.md)：后台管理接口契约
- [03-10 服务间Feign接口详细设计](docs/03-设计说明/10-服务间Feign接口详细设计.md)：服务间内部调用契约
- [03-11 支付与退款回调接口详细设计](docs/03-设计说明/11-支付与退款回调接口详细设计.md)：模拟支付与退款回调契约

## 快速开始

```bash
cd services
./mvnw clean verify
# 两个服务均按 dev profile 启动，需要本地可连 Nacos 192.168.1.73:8848
# 并设置 SPRING_CLOUD_NACOS_USERNAME / SPRING_CLOUD_NACOS_PASSWORD
java -jar guoba-product/target/guoba-product-0.0.1-SNAPSHOT.jar
java -jar guoba-gateway/target/guoba-gateway-0.0.1-SNAPSHOT.jar
curl http://localhost:8080/actuator/health
curl http://localhost:8080/api/hello/world
```
