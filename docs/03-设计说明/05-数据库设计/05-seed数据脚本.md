| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-05-seed数据脚本 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：5

## 5. seed 数据脚本

> 仅用于空库初始化；生产/测试环境通过 Flyway 版本化执行，重复执行前需判断或由 Flyway 保证幂等。种子数据全部落在 `tenant_id=1` / `seller_id=1`。

```sql
SET NAMES utf8mb4;

-- 平台租户：id=1，code=PLATFORM_SELF（29 第 3.2.2、3.4 节）
INSERT INTO `biz_tenant`
  (`id`, `tenant_code`, `tenant_name`, `tenant_type`, `status`, `contact_name`, `contact_phone`, `license_no`, `remark`, `create_time`, `update_time`, `version`, `is_deleted`)
VALUES
  (1, 'PLATFORM_SELF', '锅巴平台自营', 1, 1, '平台管理员', '', '', '一期唯一租户，常量TENANT_PLATFORM=1', NOW(), NOW(), 0, 0);

-- 平台自营销方/店铺：id=1，tenant_id=1，code=SELF_STORE（29 第 3.2.2、3.4 节）
INSERT INTO `biz_seller`
  (`id`, `tenant_id`, `seller_code`, `seller_name`, `shop_type`, `status`, `contact_name`, `contact_phone`, `settle_cycle_days`, `remark`, `create_time`, `update_time`, `version`, `is_deleted`)
VALUES
  (1, 1, 'SELF_STORE', '锅巴自营店', 1, 1, '平台管理员', '', 0, '一期唯一销方，常量SELLER_SELF=1', NOW(), NOW(), 0, 0);

-- 系统配置初始值（白名单表，无租户字段）
INSERT INTO `sys_config`
  (`id`, `config_key`, `config_value`, `config_desc`, `config_type`, `status`, `create_time`, `update_time`, `version`)
VALUES
  (1001, 'tenant.platform_id', '1', '平台租户ID，TENANT_PLATFORM', 1, 1, NOW(), NOW(), 0),
  (1002, 'seller.self_id', '1', '平台自营销方ID，SELLER_SELF', 1, 1, NOW(), NOW(), 0),
  (1003, 'order.pending_payment.timeout_minutes', '30', '待付款超时关单分钟数，对齐16 Q1默认值', 1, 1, NOW(), NOW(), 0),
  (1004, 'freight.default_amount', '0.00', '一期固定运费，对齐16 Q3默认值', 1, 1, NOW(), NOW(), 0),
  (1005, 'coupon.max_per_order', '1', '每单最多使用优惠券张数', 1, 1, NOW(), NOW(), 0),
  (1006, 'stock.allow_negative', '0', '是否允许可售库存为负，0禁止超卖', 3, 1, NOW(), NOW(), 0),
  (1007, 'cross_tenant.query_limit', '1000', '跨租户通道单次查询默认限量', 1, 1, NOW(), NOW(), 0),
  (1008, 'trace.header_name', 'X-Trace-Id', '全链路追踪Header名称', 2, 1, NOW(), NOW(), 0);
```

**seed 验收断言**（对齐 29 第 6 节任务 2）：

```sql
SELECT COUNT(*) AS tenant_count FROM `biz_tenant`;
SELECT COUNT(*) AS seller_count FROM `biz_seller`;
SELECT id, tenant_code FROM `biz_tenant` WHERE id = 1;
SELECT id, tenant_id, seller_code FROM `biz_seller` WHERE id = 1;
```

期望：`tenant_count = 1`、`seller_count = 1`；两行分别为 `1 / PLATFORM_SELF`、`1 / 1 / SELF_STORE`。

---

