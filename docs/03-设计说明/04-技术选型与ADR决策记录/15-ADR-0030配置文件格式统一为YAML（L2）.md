| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04-15-ADR-0030 |
| 文档类型 | 技术选型与 ADR 决策记录（ADR 正文） |
| 负责角色 | 架构师 + 后端 |
| 版本 | v1.0 |
| 日期 | 2026-12-08 |
| 状态 | 草稿（总裁裁决 ZL-20261208-01 定版） |

> 所属文档：04-技术选型与ADR决策记录；ADR 编号：0030

## ADR-0030 配置文件格式统一为 YAML（L2）

**层级 / 阶段 / 状态 / 日期**：L2 / M4 起长期生效 / 草稿 / 2026-12-08

**取代关系**：不取代任何既有 ADR。本 ADR 与 ADR-0009（Nacos 配置中心）、ADR-0026（根 pom 与依赖管理）配套：ADR-0009 决定"配置放哪"，本 ADR 决定"配置长什么样"。编号按第 8 章规则顺延（此前最大 0029），不复用、不重排。

**背景与约束**：
- 总裁 2026-12-08 裁决（ZL-20261208-01）五项：① 范围含应用配置与 Nacos 内配置；② 迁移现有 `gateway-minimal` 配置；③ 禁止一个项目并存两种格式；④ 应用侧统一 `.yml`、部署清单维持现状 `.yaml`；⑤ 立 ADR。
- 生效前现状：全仓仅一处应用配置 `services/gateway-minimal/src/main/resources/application.properties`（8 行），其中第 6 行为 `spring.config.import=nacos:application.properties?group=DEFAULT_GROUP`，Data ID 后缀已与文件格式耦合。
- 约束：`20` §6 已规定 `dev`/`test`/`prod` 三套配置分离、配置文件只放非敏感默认值与占位符，本 ADR 不改变该条，只补格式口径；`04` §2 三层时点要求 L2 组件级决策在各阶段开工前以 ADR 增量补，禁止倒补文档，故本 ADR 于 M4 开工前定版。
- 后续结构复杂度已可预见：Spring Cloud Gateway 路由（ADR-0010）、Sentinel 规则（ADR-0014）、Nacos 多环境与共享配置（ADR-0009）均为嵌套/列表型配置，格式选择会长期影响可读性。

### 五维度调研

| 维度 | YAML（`.yml`，候选 A） | properties（候选 B） |
| :--- | :--- | :--- |
| 优势 | 缩进表达层级、`-` 表达列表，路由/规则类配置可读性显著优于平铺；一份文件容纳多环境文档（`---` 分隔）；与 k3s 清单、Compose 同格式，团队只需一套心智 | 扁平键值，无缩进歧义；解析路径最短；纯文本行，`grep`/`sed` 直接改写，CI 注入简单 |
| 竞品 | TOML（层级清晰但 Spring 非原生支持）、JSON（无注释、不可维护）、HOCON（Spring 不原生支持）、properties | YAML、TOML、JSON、HOCON |
| 是否开源（许可证） | YAML 为公开规范，无许可约束；解析器 SnakeYAML 为 **Apache-2.0**，无新增许可登记负担 | 格式无许可问题，解析器为 JDK 内置 `java.util.Properties` |
| 是否继续维护（截至 2026-12） | SnakeYAML Maven Central `latest`/`release` = **2.7**，仓库 `lastUpdated` = **2026-08-30**，仍在发布；**Boot 4.1.3 的 `spring-boot-dependencies` 已内置管理 `snakeyaml.version=2.6`**，随 starters 传递引入，无需自行声明版本 | 随 JDK 长期存在，无独立维护风险 |
| 社区资源 | Spring Boot 官方文档与绝大多数示例以 YAML 为主；GitHub 生态（Actions、Compose、K8s）同格式，检索命中率高 | 老项目存量大，但新项目示例占比下降；嵌套场景示例稀少 |
| 本项目适配 | Gateway/Sentinel/Nacos 三处嵌套收益最大；与 `deploy/` 生态一致 | 仅在极简单值 + 脚本代改场景占优，本项目不成立 |

### 候选评估与结论

| 候选 | 说明 | 结论与理由 |
| :--- | :--- | :--- |
| A 统一 YAML（采用） | 应用侧 `.yml`，Nacos Data ID 同后缀；部署清单维持 `.yaml` | **采用**。嵌套可读性、生态一致性、Boot 已内置解析器三项均占优，零额外依赖、零许可增量 |
| B 统一 properties | 全仓 `.properties` | **放弃**。Gateway 路由与 Sentinel 规则将退化为上百行平铺 + 数组下标，长期维护成本高于 A；且与 `deploy/` 的 YAML 生态割裂 |
| C 两种并存（按场景自由选） | 简单用 properties、复杂用 yml | **放弃**。总裁裁决③明确禁止；两套格式并存会导致同一服务内风格漂移、评审规则无法量化 |
| D 引入 TOML/HOCON | 更换格式族 | **放弃**。Spring Boot 无原生支持，需自建转换或额外依赖，收益不抵成本 |

**结论**：自本 ADR 生效起，guoba 应用侧配置文件**统一使用 YAML，后缀 `.yml`**；部署清单（`deploy/**`）维持现状 `.yaml` 不变；**同一仓库内禁止并存两种应用配置格式**。

### 强制执行条款（写入 `20` §6）

| # | 条款 | 检查方式 |
| :--- | :--- | :--- |
| 1 | 应用配置文件名固定 `application.yml` / `application-{profile}.yml`，编码 UTF-8，**禁止 Tab 缩进** | PR review + CI 校验（`grep -P '\t'`） |
| 2 | 新增或修改的服务**不得提交** `application.properties` | PR review 阻断合入 |
| 3 | Nacos Data ID 后缀必须与本地文件一致（`.yml`），`spring.config.import` 指向同一后缀，禁止一侧 `.properties` 一侧 `.yml` | 启动即失败（`fail-fast`），运维巡检 |
| 4 | 部署清单 `deploy/**` 维持 `.yaml`，不改后缀、不并入本 ADR 迁移范围 | 运维 review |
| 5 | 敏感值只写占位符 `${ENV_VAR:默认值}`，明文口令/Token 禁止落盘（沿用 `20` §6 密钥管理条） | 提交前自检 + 审计抽查 |
| 6 | Maven 资源过滤占位符（`@project.version@` 等）与以 `@` 开头的字符串**必须加引号** | PR review |
| 7 | 极简单值场景**同样不得回退** properties（裁决③无例外） | PR review |
| 8 | 适用边界：`.mvn/wrapper/maven-wrapper.properties`、`target/**/maven-archiver/pom.properties` 等**工具自有或构建产物**不属应用配置，不在禁止范围内 | 本条为执行边界说明，不构成对裁决③的放宽 |

### 代价

- `gateway-minimal` 需迁移：`application.properties` → `application.yml`，同时把第 6 行改为 `spring.config.import=nacos:application.yml?group=DEFAULT_GROUP`。
- **Nacos 侧存在连带改动**：服务端原 `application.properties` Data ID 需新建同名 `.yml` Data ID 并迁移内容，否则 `spring.config.import` 解析失败导致启动失败（`fail-fast=true` 下表现为直接起不来，不是静默降级）。
- YAML 固有风险需靠条款 1/6 抵消：Tab 缩进、重复键静默覆盖、`@` 开头不加引号解析失败。
- YAML 1.1 语义（SnakeYAML 2.x）存在隐式类型转换：`on/off/yes/no`、无引号日期、纯数字串可能被转成布尔/日期/数字。涉及此类字面量必须显式加引号；是否在 Boot 4.1.3 下出现需 M4 实测确认，**未实测前不宣称"已规避"**。
- 迁移后 CI 若将来需要 sed 注入，须改用 `yq`，成本略升；当前 `.github/` 与 `deploy/` 无任何脚本依赖 properties，实际无影响（2026-12-08 核查）。

### 回退方案

- 若 M4 实测发现 YAML 解析在 Boot 4.1.3 + SCA 2025.1.0.0 组合下异常（如 Nacos 配置导入对后缀处理不一致）：先回退单服务为 properties 并**同步改回 Data ID 后缀**，保留本 ADR 记录偏差，不得静默放宽条款。
- 若回退范围超过 3 个服务或涉及 Nacos 全量配置：暂停迁移，新增 ADR 取代本条，写明取代关系，报总裁重新裁决。
- 任何回退先执行 `./mvnw -q clean verify -pl <模块>` 与 `/actuator/health` 实测，结果追加到 `09`；**不得回写历史实测数据**。

### 验证方式 / 关联文档

- M4 验收：`gateway-minimal` 以 `.yml` 启动、`/actuator/health` 为 `UP`、Nacos 注册与配置导入均成功；迁移前后各留一次启动日志，追加到 `05-质量记录/09`。
- 关联：`./04-ADR汇总表.md`、`./05-09-ADR-0009注册中心+配置中心：Nacos（L1）.md`、`./05-10-ADR-0010网关：SpringCloudGateway（L1）.md`、`./05-14-ADR-0014限流熔断：Sentinel（L1）.md`、`./05-26-ADR-0026Maven聚合工程与依赖版本管理方案（L0）.md`、`20` §6、`08`（环境搭建手册）、`14`（CI/CD）。

**证据 URL（2026-12-08 查询/取证）**：
- `https://repo.maven.apache.org/maven2/org/yaml/snakeyaml/maven-metadata.xml`（`latest`=2.7、`release`=2.7、`lastUpdated`=20260830172341）
- 本地 `~/.m2/repository/org/springframework/boot/spring-boot-dependencies/4.1.3/spring-boot-dependencies-4.1.3.pom` 第 192 行（`<snakeyaml.version>2.6</snakeyaml.version>`，即 Boot 4.1.3 传递管理 2.6）
- 全仓核查：`deploy/`、`.github/`、`services/*/pom.xml` 无脚本或清单引用 `application.properties`（2026-12-08 `grep` 结果为空）

---

## 执行记录（2026-12-08）

| 项 | 结果 | 状态 |
| :--- | :--- | :--- |
| 新增 `application.yml`（含注释与迁移说明） | 已建 | 已完成 |
| 删除 `application.properties` 源文件 | 已删（仅源文件，`target/classes` 为历史构建产物，`clean` 后不复存在） | 已完成 |
| `spring.config.import` 后缀改 `.yml` | 已改 | 已完成 |
| Nacos 服务端新建 `application.yml` Data ID 并迁移内容 | **已完成**（2026-12-08 08:27，经 PVE 宿主 SSH 用 `nacos.env` 登录后调 v3 admin API）：旧 `application.properties` 原值 `guoba.m4.test=ok`（id=664、type=properties）；新建 `application.yml` 内容 `guoba.m4.test: ok`（id=787、type=yaml），发布返回 `{"code":0,"data":true,"message":"success"}`，回读一致。**08:30 按总裁裁决删除旧 Data ID**：DELETE 返回 `{"code":0,"data":true}`，回读 `20004 Config not exist`，删除后复启仍 `health UP 200` | 已完成 |
| 迁移后启动 + `/actuator/health` 实测 | **已完成**：`java -jar gateway-minimal-0.0.1-SNAPSHOT.jar`（Java 25.0.5.1 / Boot 4.1.3），日志 `[Nacos Config] Load config[dataId=application.yml, group=DEFAULT_GROUP] success`、`Started GatewayMinimalApplication in 2.075 seconds`、`nacos registry ... register finished`；`/actuator/health` → `{"groups":["liveness","readiness"],"status":"UP"}` `HTTP 200`；日志中 `application.properties` 出现 **0 次**；停止后 `HTTP=000` | 已完成 |
| `20` §6 条款回写、`04` 汇总表与索引更新 | 已回写 | 已完成 |
| 离线解析校验（用 Boot 4.1.3 实际依赖的 snakeyaml 2.6 直接 `load`） | `PARSE_OK keys=[server, spring, management]`；`import=nacos:application.yml?group=DEFAULT_GROUP`、`name=guoba-gateway`、`port=8080`、`register-enabled=true`、`fail-fast=true`、`include=health,info` 全部正确 | 已完成 |

> 口径：**服务侧与 Nacos 侧迁移、启动实测三项均已完成，该链路已跑通**（证据为上述启动日志与健康端点响应）。旧 `application.properties` Data ID 已于 2026-12-08 08:30 按总裁裁决删除（回读 `20004 Config not exist`），删除后再次启动复验通过（`Load config[dataId=application.yml] success`、`health UP 200`、日志零 ERROR）。**当前 Nacos 侧与本地源码均仅存 `.yml` 单一格式**，与裁决③"禁止两种格式并存"一致。

### 实测新增发现（2026-12-08，需运维知悉）

| 发现 | 说明 | 处置建议 |
| :--- | :--- | :--- |
| Nacos 客户端日志泄露账号 | `nacos-client 3.1.1` 在 INFO 级别打印 `Nacos client key init properties: serverAddr=... username=nacos password=Na****...cc`——**用户名明文、口令首尾各两位字符可见**（非完整口令） | 生产环境将该 logger 调至 WARN 或集中日志脱敏；本机开发环境可接受，但不得把此类日志外传或贴入工单 |
| Nacos 3.x 已下线 v1/v2 API | `/nacos/v1/cs/configs`、`/nacos/v2/cs/config` 均返回 `404`，仅 `/nacos/v3/admin/cs/config` 可用；登录走 `POST /nacos/v3/auth/user/login`（表单编码，JSON body 返回 403） | 任何按 Nacos 2.x 写的运维脚本在本环境会直接失效；`14` CI/CD 与运维手册若含旧 API 示例需按此校正 |
