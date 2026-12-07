| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04-14-ADR-0029 |
| 文档类型 | 技术选型与 ADR 决策记录（ADR 正文） |
| 负责角色 | 架构师 |
| 版本 | v1.0 |
| 日期 | 2026-12-07 |
| 状态 | 草稿（总裁 ZL-20261207-01 授权范围内的定版决策） |

> 所属文档：04-技术选型与ADR决策记录；ADR 编号：0029

## ADR-0029 Spring Boot 降级决策：4.2.0 → 4.1.3（L0/L1）

**层级 / 阶段 / 状态 / 日期**：L0+L1 / M4 / 草稿 / 2026-12-07
**取代关系**：本 ADR **取代 ADR-0002（Boot 4.2.x）与 ADR-0003（Cloud 2026.0.x）在 M4 工程中的基线效力**；两项原 ADR 保留原文作为历史记录，章节文件顶部加"已被取代"标记，编号不复用、不重排。与 `29` 文档暂记的 C2C-01～C2C-08 前缀不同，无编号冲突。

**背景与约束**：
- 总裁 ZL-20261207-01 第 1 条放开版本选择、第 4 条要求"一并引入 Nacos/SCA 等注册配置中心依赖，测试适配情况；**可以考虑降低 Boot 版本来适配**"。
- ADR-0028 已确认：SCA 最新 2025.1.0.0 仅声明支持 Boot 4.x / Cloud 2025.1.x；Cloud 2026.0.0 基于 Boot 4.2.0，二者不可配。
- M0.5 已实测 Boot 4.2.0 / Java 25 / Maven 3.10.2 可构建、健康端点 UP（`09` §2～§5、§9）；降级不是因为旧基线有缺陷，而是为换取 Nacos/SCA 适配。

**五维度调研**：见 `./11-2026-12-07联网调研五维度结论.md` Boot/Cloud 两行及 §11.2 证据链。

### 候选组合、适配证据与放弃理由

| 候选 | Boot / Cloud / SCA | 官方适配证据（2026-12-07 查询） | 结论与放弃理由 |
| :--- | :--- | :--- | :--- |
| A（原基线） | 4.2.0 / 2026.0.0 / 无 | Cloud 2026.0.0 基于 Boot 4.2.0（spring.io 2026-11-20 公告）；SCA metadata 无 2026.x | **放弃**：无法引入 SCA starter，违背总裁第 4 条 |
| B（严格同代） | 4.0.10 / 2025.1.5 / 2025.1.0.0 | SCA Release 的 Dependencies 为 Boot 4.0.0 / Cloud 2025.1.0；Cloud 2025.1.5 兼容 Boot 4.0.x/4.1.x | **备选回退**：SCA 构建基线完全同代，但 Boot 4.0.x OSS 2026-12-31 到期（`https://spring.io/projects/spring-boot#support`），新工程起步即临近 EOL |
| C（采用） | **4.1.3 / 2025.1.5 / 2025.1.0.0** | Cloud 2025.1.5 官方 GA 公告："compatible with Spring Boot 4.0.x and 4.1.x"；SCA Release："Support Spring Boot 4.x and Spring Cloud 2025.1.x"；Boot 4.1.3 于 2026-11-20 发布；4.1.x OSS 至 2027-07-31 | **采用**：在 SCA 支持边界内取最新的 Boot 补丁，生命周期比 4.0.x 长 7 个月；Java 25 在 Boot 4.1 支持区间（Java 17 基线、兼容至 Java 26） |
| D（保留最新、自研适配） | 4.2.0 / 2026.0.0 / 自写 Nacos SDK | 无官方 SCA 证据 | **放弃**：自写 SDK 适配层成本高、偏离 Spring Cloud 抽象，且总裁要求引入 SCA 依赖 |

**结论**：按总裁裁决第 4 条，将 M4 工程基线从 Boot 4.2.0 / Cloud 2026.0.0 **降级**为 **Boot 4.1.3 / Cloud 2025.1.5**，并引入 SCA 2025.1.0.0。Java 25 LTS 不变；Maven 3.10.2 + wrapper 3.3.4 不变（组合已在 `09` 实测，无强制变更理由）。降级幅度为 Boot 次版本 4.2→4.1、Cloud 列车 2026.0→2025.1，不是跨大版本回退。

**代价**：
- M0.5 已验证的 Boot 4.2.0 构建链需要按新 parent 重跑，`gateway-minimal` 由"直接继承 Boot parent"改为"继承根 `guoba-root`"，删除子模块重复 wrapper 与内联版本。
- Cloud 模块版本由 5.1.0 变为 5.0.x（Gateway 5.0.5、OpenFeign 5.0.4、Commons 5.0.5），旧 ADR 中相应版本在 M4 不适用。
- 4.1.x OSS 到 2027-07-31，短于 4.2.x 的 2027-12-31；后续需在 SCA 发布支持 Cloud 2026.x 的新线时再评估升级（届时新增 ADR，不自动升级）。
- SCA 未逐版本认证 Boot 4.1.3（证据缺口 ARCH-Q-001），M4 实测前不得声称"已适配"，只声称"定版并待 M4 实测验证"。

**回退方案**：
- 若实测阻塞：按候选 B 回退到 Boot 4.0.10（同时 `java.version` 保持 25，Cloud/SCA 不变），新增 ADR 写明取代关系，接受 4.0.x OSS 即将到期。
- 若 B 仍阻塞：暂停 SCA 引入，仅保留 Nacos 原生 SDK，须请总裁重新裁决第 4 条。
- 任何回退都先执行 `./mvnw -q clean verify`、`./mvnw dependency:tree -pl services/gateway-minimal` 与 `/actuator/health`，并把结果追加到 `09`；不得回写历史实测数据。

**验证方式 / 关联文档**：M4 完成 `./10-M4工程实现版本清单（2026-12-07）.md` §10.5 全部验收项；关联 `./12-ADR-0027M4工程版本矩阵定版（L0-L1）.md`、`./13-ADR-0028V-02结论SCA适配判定（L1）.md`、`03`（根 pom 骨架）、`09`（实测追加）、`11`（调研证据）、ADR-0002、ADR-0003。

**证据 URL（均 2026-12-07 查询）**：
- `https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/maven-metadata.xml`（latest/release=4.2.0）
- `https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.1.3/spring-boot-dependencies-4.1.3.pom`（Framework 7.0.11 / Security 7.1.3 / Tomcat 11.0.27）
- `https://spring.io/projects/spring-boot#support`（4.1.x OSS 至 2027-07、4.0.x OSS 至 2026-12、4.2.x OSS 至 2027-12）
- `https://spring.io/blog/2026/11/20/spring-cloud-2025-1-5-has-been-released`
- `https://spring.io/blog/2026/11/20/spring-cloud-2026-0-0-has-been-released`
- `https://github.com/alibaba/spring-cloud-alibaba/releases`
