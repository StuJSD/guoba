| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-02 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.1.2

#### 4.1.2 `product_sku` 商品 SKU

```sql
CREATE TABLE IF NOT EXISTS `product_sku` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM，创建后不可变',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF，创建后不可变',
  `spu_id` BIGINT NOT NULL COMMENT '所属SPU ID',
  `sku_code` VARCHAR(64) NOT NULL COMMENT 'SKU编码，租户+销方内唯一',
  `sku_name` VARCHAR(200) NOT NULL COMMENT 'SKU名称',
  `sku_attrs` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '规格摘要，如原味/150g',
  `spec_json` JSON COMMENT '规格属性JSON，键为attr_id，值为attr_value_id或文本',
  `barcode` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '条码，一期可空串',
  `sale_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '销售价，上架前必须大于0，改价写product_sku_price_log',
  `member_price` DECIMAL(12,2) DEFAULT NULL COMMENT '会员价，NULL表示不设置；优先级高于销售价',
  `market_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '市场参考价，仅展示',
  `image_url` VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'SKU图片对象存储路径',
  `weight_gram` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '重量（克），一期运费不按重量计算',
  `status` TINYINT NOT NULL DEFAULT 2 COMMENT 'SKU状态：1上架ON_SALE，2下架OFF_SALE；新增默认下架',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号，改价需带版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_seller_sku_code` (`tenant_id`, `seller_id`, `sku_code`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_spu` (`tenant_id`, `spu_id`),
  KEY `idx_tenant_seller_status` (`tenant_id`, `seller_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='商品SKU表，价格与库存最小单位';
```

