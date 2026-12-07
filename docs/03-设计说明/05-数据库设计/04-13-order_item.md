| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-13 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.3.3

#### 4.3.3 `order_item` 订单项

```sql
CREATE TABLE IF NOT EXISTS `order_item` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，一期与订单主表一致；C2C拆单依据，每行显式记录',
  `order_id` BIGINT NOT NULL COMMENT '订单ID；C2C子单ID',
  `line_no` INT NOT NULL COMMENT '订单行号，从1开始，幂等键组成部分',
  `spu_id` BIGINT NOT NULL COMMENT 'SPU ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `sku_name` VARCHAR(200) NOT NULL DEFAULT '' COMMENT 'SKU名称快照',
  `sku_attrs` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '规格摘要快照',
  `image_url` VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'SKU图片快照',
  `quantity` INT UNSIGNED NOT NULL COMMENT '购买数量',
  `sale_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '提交时刻销售价快照',
  `member_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '提交时刻会员价快照',
  `price_type` TINYINT NOT NULL DEFAULT 1 COMMENT '价格类型：1销售价，2会员价',
  `member_discount_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '行会员优惠分摊',
  `coupon_discount_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '行券抵扣分摊',
  `freight_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '行运费分摊',
  `pay_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '行应付快照',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_order_line` (`tenant_id`, `order_id`, `line_no`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_order` (`tenant_id`, `order_id`),
  KEY `idx_tenant_seller_sku` (`tenant_id`, `seller_id`, `sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='订单项表，价格快照不随后续改价变化';
```

