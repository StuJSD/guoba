| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-06-MyBatis |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：6

## 6. MyBatis-Plus 租户插件落地

> 本节落实 29 第 3.3 节与总裁裁决：框架层强制带租户条件，禁止业务代码手工拼 `tenant_id`。ORM 采用 MyBatis-Plus；具体 starter 版本与 Boot 4.2.x 适配由 L2 ADR 在 M3 前锁定（29 Q-01 / 04 ADR 待增补）。

### 6.1 `TenantLineHandler` 实现要点

| 方法 / 点 | 实现要求 |
| :--- | :--- |
| `getTenantId()` | 从 `TenantContextHolder.get()` 取；为空 **fail-fast 抛异常**，不允许默认成 `1`；仅 `CrossTenantChannel` 在持有效 Token 时可显式切换 |
| `getTenantIdColumn()` | 固定返回 `tenant_id`，禁止按表改名 |
| `ignoreTable(String tableName)` | 白名单：`sys_config`、`biz_tenant`、`undo_log`、`flyway_schema_history`、`sys_dict`、`sys_menu`（后两者若后续建表）；白名单必须显式配置并评审留痕 |
| INSERT 改写 | 插件自动补 `tenant_id` 列与值；实体已显式设值时必须验证不会出现重复列（M4 用例） |
| SELECT / UPDATE / DELETE 改写 | 自动追加 `别名.tenant_id = 上下文值`；多表 JOIN 必须逐别名验证 |
| 复杂 SQL | 子查询、UNION、自定义 SQL、多表更新在 M4 用真实 SQL 日志逐条验证；未覆盖则拆成单表查询，禁止裸奔 |
| 注册顺序 | `MybatisPlusInterceptor` 中 `TenantLineInnerInterceptor` 位于 `PaginationInnerInterceptor` 之前 |
| DDL / 迁移 | Flyway 脚本不经过插件，由 DBA 在本文统一维护；脚本中显式写 `tenant_id` 默认值 |
| 上下文传递 | 网关覆盖客户端 Header → BFF 只读透传 → Feign `RequestInterceptor` 注入 `X-Tenant-Id`/`X-Seller-Id`/`X-Trace-Id` → 服务端写 ThreadLocal/ScopedValue → MQ Header → 异步线程快照传递 |
| 定时任务 | 任务定义显式声明目标租户；多租户任务按租户循环，每次循环重置上下文 |

签名示意（以实测依赖版本为准）：

```java
public final class GuobaTenantLineHandler implements TenantLineHandler {
    @Override
    public Expression getTenantId() {
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId == null) {
            throw new IllegalStateException("tenant context missing, fail-fast required");
        }
        return new LongValue(tenantId);
    }

    @Override
    public String getTenantIdColumn() {
        return "tenant_id";
    }

    @Override
    public boolean ignoreTable(String tableName) {
        return TenantWhitelist.contains(tableName);
    }
}
```

### 6.2 白名单表

| 表 | 是否豁免 | 理由 |
| :--- | :---: | :--- |
| `biz_tenant` | 豁免 | 自身描述租户，无 `tenant_id` 字段；若被插件改写会报列不存在 |
| `sys_config` | 豁免 | 全局系统配置，无 `tenant_id` 字段；业务配置优先走 Nacos |
| `undo_log` / `flyway_schema_history` | 豁免 | 框架与迁移元数据表，由 Seata / Flyway 管理 |
| `sys_dict` / `sys_menu` | 豁免（若后续建表） | 系统级字典与菜单，非租户业务数据 |
| `biz_seller` | **不豁免** | 有 `tenant_id`，按租户过滤；平台全量查询走跨租户通道 |
| 其余 22 张业务表 | **不豁免** | 均含 `tenant_id`，必须自动注入过滤条件 |

### 6.3 SQL 自动改写示例

```sql
-- ① SELECT：业务代码只写业务条件
SELECT id, spu_name, seller_id FROM product_spu WHERE status = 1 AND id = 100;
-- 插件改写后（上下文 tenant_id=1）
SELECT id, spu_name, seller_id FROM product_spu
WHERE status = 1 AND id = 100 AND product_spu.tenant_id = 1;
```

```sql
-- ② INSERT：业务代码不写 tenant_id
INSERT INTO order_info
  (id, order_no, member_id, seller_id, item_amount, payable_amount, status)
VALUES
  (5001, 'O20261205001', 10001, 1, 20.00, 20.00, 1);
-- 插件改写后自动补列
INSERT INTO order_info
  (id, tenant_id, order_no, member_id, seller_id, item_amount, payable_amount, status)
VALUES
  (5001, 1, 'O20261205001', 10001, 1, 20.00, 20.00, 1);
```

```sql
-- ③ UPDATE / DELETE
UPDATE order_info SET status = 6 WHERE order_no = 'O20261205001';
-- 改写后追加：AND order_info.tenant_id = 1

DELETE FROM cart_item WHERE member_id = 10001 AND sku_id = 2001;
-- 改写后追加：AND cart_item.tenant_id = 1
```

```sql
-- ④ JOIN：M4 必须实测别名行为
SELECT o.id FROM order_info o JOIN order_item i ON i.order_id = o.id WHERE o.id = 5001;
-- 期望：o.tenant_id = 1 AND i.tenant_id = 1；若插件未覆盖别名，改为单表查询
```

### 6.4 跨租户专用通道

| 项 | 规则（引用 29 第 3.3.5 节、16  第 5.1 节） |
| :--- | :--- |
| 使用场景 | 仅限平台运营后台跨店查询、对账、客诉处理、合规检查、数据修复；会员与商户/卖家角色一律禁止 |
| 准入 | 显式获取 `CrossTenantToken`，由审计/内控角色授权，带有效期、用途与查询范围；业务代码不得自行 `clear()` ThreadLocal；禁止在通用接口带参切换租户 |
| 权限 | 只读优先；写操作需二次审批并限定 SQL 模板；结果集默认限量 1000（`sys_config.cross_tenant.query_limit`） |
| 留痕 | 每次绕过必须写 `audit_log`：操作人、角色、源/目标 `tenant_id`、`seller_id`、查询条件、用途、结果条数、时间、`trace_id`；日志只追加不修改，无留痕视为越权 |
| 实现 | 独立 `CrossTenantQueryService`，与业务 Service 分离；返回对象字段白名单裁剪，禁止直接返回实体 |
| 越权处理 | 未走专用通道的跨租户请求返回 403 并记入可疑访问日志 |
| 测试 | 测试用例：“未持 Token 的跨租户查询返回 403 / 0 行并记入可疑访问日志”；双租户单测：tenant=1 上下文不得读到 tenant=2 数据 |

### 6.5 CI 门禁

1. 扫描 `**/mapper/**/*.xml`、`@Select`/`@Update` 注解、`QueryWrapper` 中的 `tenant_id` 字面量，命中即失败（白名单为框架配置类）。
2. 代码评审清单增加“是否依赖插件自动注入租户条件”。
3. M4 起架构师抽查 SQL 日志确认改写生效；未生效不得进入 M5。
4. 每个核心 Mapper 至少一个双租户用例，测试工程师纳入回归（01 US-17）。

---

