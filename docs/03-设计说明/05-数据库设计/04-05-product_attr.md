| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-05 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.1.5

#### 4.1.5 `product_attr` 属性定义

```sql
CREATE TABLE IF NOT EXISTS `product_attr` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
  `attr_code` VARCHAR(64) NOT NULL COMMENT '属性编码，租户+销方内唯一',
  `attr_name` VARCHAR(100) NOT NULL COMMENT '属性名称',
  `attr_group_id` BIGINT NOT NULL DEFAULT 0 COMMENT '属性分组ID，0=未分组',
  `attr_type` TINYINT NOT NULL DEFAULT 1 COMMENT '属性类型：1销售属性，2参数属性；同表区分',
  `input_type` TINYINT NOT NULL DEFAULT 2 COMMENT '录入方式：1手工输入，2列表选择',
  `is_required` TINYINT NOT NULL DEFAULT 0 COMMENT '是否必填：0否，1是',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值',
  `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_seller_attr_code` (`tenant_id`, `seller_id`, `attr_code`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_attr_group` (`tenant_id`, `attr_group_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='商品属性定义表';
```

