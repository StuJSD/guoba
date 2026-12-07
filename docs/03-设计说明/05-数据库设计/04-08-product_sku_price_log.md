| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-08 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.1.8

#### 4.1.8 `product_sku_price_log` 改价日志

```sql
CREATE TABLE IF NOT EXISTS `product_sku_price_log` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `change_no` VARCHAR(64) NOT NULL COMMENT '改价业务单号，租户内唯一，用于幂等',
  `old_sale_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '变更前销售价',
  `new_sale_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '变更后销售价',
  `old_member_price` DECIMAL(12,2) DEFAULT NULL COMMENT '变更前会员价',
  `new_member_price` DECIMAL(12,2) DEFAULT NULL COMMENT '变更后会员价',
  `change_type` TINYINT NOT NULL DEFAULT 1 COMMENT '变更类型：1后台改价，2会员价调整，3系统初始化',
  `operator_id` BIGINT NOT NULL DEFAULT 0 COMMENT '操作人ID，0=系统',
  `reason` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '变更原因',
  `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链路追踪ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_change_no` (`tenant_id`, `change_no`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_sku_create_time` (`tenant_id`, `sku_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='SKU改价审计日志，只追加不修改';
```

