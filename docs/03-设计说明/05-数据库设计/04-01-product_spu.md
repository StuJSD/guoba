| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-01 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.1.1

### 4.1 商品域（1～8）

#### 4.1.1 `product_spu` 商品 SPU

```sql
CREATE TABLE IF NOT EXISTS `product_spu` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID，不由数据库自增',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM，创建后不可变',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF，创建后不可变',
  `spu_code` VARCHAR(64) NOT NULL COMMENT 'SPU编码，租户+销方内唯一',
  `spu_name` VARCHAR(200) NOT NULL COMMENT 'SPU名称',
  `spu_subtitle` VARCHAR(300) NOT NULL DEFAULT '' COMMENT '副标题',
  `category_id` BIGINT NOT NULL COMMENT '所属分类ID',
  `brand_id` BIGINT NOT NULL DEFAULT 0 COMMENT '品牌ID，0=未绑定',
  `main_image` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '主图对象存储路径',
  `description` TEXT COMMENT '商品详情富文本或描述',
  `unit` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '计量单位',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值，越大越靠前',
  `status` TINYINT NOT NULL DEFAULT 2 COMMENT '商品状态：1上架ON_SALE，2下架OFF_SALE；售罄由SKU可售库存派生不落库',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_seller_spu_code` (`tenant_id`, `seller_id`, `spu_code`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_seller_status` (`tenant_id`, `seller_id`, `status`),
  KEY `idx_tenant_category` (`tenant_id`, `category_id`),
  KEY `idx_tenant_brand` (`tenant_id`, `brand_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='商品SPU表';
```

