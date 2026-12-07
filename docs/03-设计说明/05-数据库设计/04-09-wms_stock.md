| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-09 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.2.1

### 4.2 库存域（9～10）

#### 4.2.1 `wms_stock` 库存主表

```sql
CREATE TABLE IF NOT EXISTS `wms_stock` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `warehouse_id` BIGINT NOT NULL DEFAULT 1 COMMENT '仓库ID，一期仅平台仓1',
  `stock_total` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '实物可用总量，支付真实扣减减少、退款回补增加',
  `locked` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '被待付款或退款中订单预占数量',
  `available` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '可售库存=stock_total-locked，必须大于等于0；由服务保持一致',
  `warning_stock` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '预警阈值，0=不预警',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '库存行状态：1启用，2停用',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号，并发锁库与扣减必须带版本号或行锁',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_seller_sku_warehouse` (`tenant_id`, `seller_id`, `sku_id`, `warehouse_id`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_seller_status` (`tenant_id`, `seller_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='库存主表，多店多仓路由依据';
```

