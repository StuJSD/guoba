| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-22 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.5.2

#### 4.5.2 `biz_seller` 销方 / 店铺元数据

```sql
CREATE TABLE IF NOT EXISTS `biz_seller` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID；平台自营销方固定1',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '所属租户ID，1=平台自营TENANT_PLATFORM，创建后不可变',
  `seller_code` VARCHAR(64) NOT NULL COMMENT '销方编码，租户内唯一；seed为SELF_STORE',
  `seller_name` VARCHAR(200) NOT NULL COMMENT '销方或店铺名称',
  `shop_type` TINYINT NOT NULL DEFAULT 1 COMMENT '店铺类型：1自营店，2第三方店（C2C预留）',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '店铺状态：1启用，2停用，3审核中（C2C预留）',
  `contact_name` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '联系人',
  `contact_phone` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '联系电话',
  `settle_cycle_days` INT NOT NULL DEFAULT 0 COMMENT '结算周期天数，0=无结算；一期恒0',
  `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_seller_code` (`tenant_id`, `seller_code`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_status` (`tenant_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='销方与店铺元数据表，一期仅元数据无入驻流程';
```

> 本表**不进插件白名单**：它有 `tenant_id`，读写按租户过滤；C2C 平台后台查看全量销方走跨租户通道并留痕。

