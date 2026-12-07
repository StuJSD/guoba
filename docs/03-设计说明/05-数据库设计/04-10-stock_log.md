| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-10 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.2.2

#### 4.2.2 `stock_log` 库存流水

```sql
CREATE TABLE IF NOT EXISTS `stock_log` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
  `biz_no` VARCHAR(64) NOT NULL COMMENT '业务单号：订单号、调整单号或退款单号',
  `line_no` INT NOT NULL DEFAULT 1 COMMENT '业务行号，订单锁库幂等键为订单号+SKU号+行号',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `warehouse_id` BIGINT NOT NULL DEFAULT 1 COMMENT '仓库ID',
  `change_type` TINYINT NOT NULL COMMENT '变更类型：1下单锁库，2超时或取消释放，3支付真实扣减，4退款回补，5手工调整',
  `change_quantity` INT NOT NULL COMMENT '有符号变化量：锁库与扣减为负，释放与回补为正',
  `before_total` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '变更前stock_total',
  `after_total` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '变更后stock_total',
  `before_locked` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '变更前locked',
  `after_locked` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '变更后locked',
  `operator_id` BIGINT NOT NULL DEFAULT 0 COMMENT '操作人ID，0=系统',
  `operator_role` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '操作角色：MEMBER、SYSTEM、ADMIN、WAREHOUSE',
  `reason` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '变更原因',
  `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链路追踪ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_biz_sku_line` (`tenant_id`, `biz_no`, `sku_id`, `line_no`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_seller_sku_create_time` (`tenant_id`, `seller_id`, `sku_id`, `create_time`),
  KEY `idx_tenant_biz_no` (`tenant_id`, `biz_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='库存流水表，只追加，按租户归档';
```

