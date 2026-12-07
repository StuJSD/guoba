| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-24 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.6.2

#### 4.6.2 `review` 评价（预留，一期不建）

```sql
CREATE TABLE IF NOT EXISTS `review` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '被评价销方ID',
  `spu_id` BIGINT NOT NULL COMMENT 'SPU ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `order_id` BIGINT NOT NULL COMMENT '订单ID，用于校验购买行为',
  `member_id` BIGINT NOT NULL COMMENT '评价会员ID',
  `rating` TINYINT NOT NULL DEFAULT 5 COMMENT '评分：1～5分',
  `content` VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '评价内容',
  `images_json` JSON COMMENT '评价图片路径数组，对象存储路径',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '审核状态：1待审核，2已通过，3已隐藏',
  `reply_content` VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '商家回复',
  `review_time` DATETIME DEFAULT NULL COMMENT '评价发布时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_seller_sku_status` (`tenant_id`, `seller_id`, `sku_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='评价表，C2C预留，一期不建或建表不启用';
```

