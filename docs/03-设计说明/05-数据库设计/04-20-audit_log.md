| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-20 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.4.2

#### 4.4.2 `audit_log` 审计日志

```sql
CREATE TABLE IF NOT EXISTS `audit_log` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '操作发生租户/源租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '操作涉及销方ID，1=平台自营销方SELLER_SELF',
  `operator_id` BIGINT NOT NULL DEFAULT 0 COMMENT '操作人ID；商户操作员与会员分体系',
  `operator_name` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '操作人显示名快照',
  `operator_role` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '操作角色：ADMIN、WAREHOUSE、MEMBER、SYSTEM、PLATFORM_OPERATOR',
  `biz_type` VARCHAR(64) NOT NULL COMMENT '业务类型：PRODUCT_ON_SALE、PRICE_CHANGE、REFUND、STOCK_ADJUST、CROSS_TENANT_QUERY等',
  `biz_no` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '业务单号',
  `action` VARCHAR(64) NOT NULL COMMENT '动作：CREATE、UPDATE、DELETE、QUERY、APPROVE、REJECT',
  `before_value` TEXT COMMENT '变更前摘要，JSON字符串，脱敏后写入',
  `after_value` TEXT COMMENT '变更后摘要，JSON字符串，脱敏后写入',
  `reason` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '操作原因或跨租户用途',
  `source_tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '源租户ID，跨租户通道必填',
  `target_tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '目标租户ID，跨租户通道必填',
  `result_count` INT NOT NULL DEFAULT 0 COMMENT '影响或返回记录条数，跨租户查询默认限量1000',
  `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链路追踪ID，MQ与Feign透传',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_operator_create_time` (`tenant_id`, `operator_id`, `create_time`),
  KEY `idx_tenant_biz_type_no` (`tenant_id`, `biz_type`, `biz_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='审计日志表，跨租户通道操作也必须落此表，只追加不修改';
```

