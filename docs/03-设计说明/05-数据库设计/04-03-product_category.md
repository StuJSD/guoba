| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-03 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.1.3

#### 4.1.3 `product_category` 商品分类

```sql
CREATE TABLE IF NOT EXISTS `product_category` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
  `category_code` VARCHAR(64) NOT NULL COMMENT '分类编码，租户+销方内唯一',
  `category_name` VARCHAR(100) NOT NULL COMMENT '分类名称',
  `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父分类ID，0=一级分类',
  `category_level` TINYINT NOT NULL DEFAULT 1 COMMENT '分类层级：1一级，2二级',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '同级排序值',
  `icon_url` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '分类图标路径',
  `is_show` TINYINT NOT NULL DEFAULT 1 COMMENT '是否前台展示：0否，1是',
  `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_seller_category_code` (`tenant_id`, `seller_id`, `category_code`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_parent_sort` (`tenant_id`, `parent_id`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='商品分类表，平台公共分类与商户自定义分类共存';
```

