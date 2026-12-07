| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-14 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.3.4

#### 4.3.4 `order_status_log` 订单状态日志

```sql
CREATE TABLE IF NOT EXISTS `order_status_log` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `from_status` TINYINT NOT NULL DEFAULT 0 COMMENT '变更前状态：0=订单创建前哨兵，其余同order_info.status枚举',
  `to_status` TINYINT NOT NULL COMMENT '变更后状态，枚举同order_info.status',
  `action` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '触发动作：SUBMIT、PAY、SHIP、CONFIRM、CANCEL、REFUND等',
  `operator_id` BIGINT NOT NULL DEFAULT 0 COMMENT '操作人ID，0=系统',
  `operator_role` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '操作角色：MEMBER、SYSTEM、ADMIN、WAREHOUSE',
  `reason` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '状态变更原因',
  `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链路追踪ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_order_create_time` (`tenant_id`, `order_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='订单状态日志，只追加不修改，随订单归档';
```

