| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-07 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.1.7

#### 4.1.7 `product_spu_attr_value` SPU 属性值关联

```sql
CREATE TABLE IF NOT EXISTS `product_spu_attr_value` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
  `spu_id` BIGINT NOT NULL COMMENT '所属SPU ID',
  `attr_id` BIGINT NOT NULL COMMENT '属性ID',
  `attr_value_id` BIGINT NOT NULL DEFAULT 0 COMMENT '属性值ID，手工输入属性可为0',
  `attr_value_text` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '手工输入的属性值文本',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '展示排序值',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_spu_attr_value` (`tenant_id`, `spu_id`, `attr_id`, `attr_value_id`, `attr_value_text`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_spu` (`tenant_id`, `spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='SPU属性值关联表，与SPU同租户校验';
```

