| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-11 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.3.1

### 4.3 交易域（11～18）

#### 4.3.1 `cart_item` 购物车项

```sql
CREATE TABLE IF NOT EXISTS `cart_item` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF；C2C按销方分组结算',
  `member_id` BIGINT NOT NULL DEFAULT 0 COMMENT '会员ID，全局唯一；游客购物车为0并配合guest_token',
  `guest_token` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '游客购物车令牌，登录后合并并清空',
  `spu_id` BIGINT NOT NULL COMMENT 'SPU ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `quantity` INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '数量，不得超过可售库存',
  `checked` TINYINT NOT NULL DEFAULT 1 COMMENT '是否勾选结算：0否，1是',
  `price_snapshot` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '加购时价格快照，仅展示，结算必须服务端重算',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_cart_item` (`tenant_id`, `member_id`, `guest_token`, `seller_id`, `sku_id`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_member` (`tenant_id`, `member_id`),
  KEY `idx_tenant_seller_member` (`tenant_id`, `seller_id`, `member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='购物车项表';
```

