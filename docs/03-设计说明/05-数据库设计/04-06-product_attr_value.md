| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-06 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.1.6

#### 4.1.6 `product_attr_value` 属性值

```sql
CREATE TABLE IF NOT EXISTS `product_attr_value` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
  `attr_id` BIGINT NOT NULL COMMENT '所属属性ID',
  `attr_value_code` VARCHAR(64) NOT NULL COMMENT '属性值编码，租户+销方内唯一',
  `attr_value_name` VARCHAR(100) NOT NULL COMMENT '属性值名称，如原味、150g',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值',
  `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_seller_attr_value_code` (`tenant_id`, `seller_id`, `attr_value_code`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_attr` (`tenant_id`, `attr_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='商品属性值表';
```

