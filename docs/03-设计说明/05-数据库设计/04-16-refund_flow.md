| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-16 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.3.6

#### 4.3.6 `refund_flow` 退款流水

```sql
CREATE TABLE IF NOT EXISTS `refund_flow` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '退款归属销方ID，一期恒1；C2C按子单销方归集',
  `refund_no` VARCHAR(64) NOT NULL COMMENT '退款单号，租户内唯一，回调幂等键',
  `order_no` VARCHAR(64) NOT NULL COMMENT '关联订单号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `refund_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '退款金额',
  `refund_type` TINYINT NOT NULL DEFAULT 1 COMMENT '退款类型：1整单退款（一期唯一支持），2部分退款（C2C预留）',
  `refund_status` TINYINT NOT NULL DEFAULT 1 COMMENT '退款状态：1申请中，2退款中，3退款成功，4退款失败，5已关闭',
  `channel` VARCHAR(32) NOT NULL DEFAULT 'MOCK' COMMENT '退款渠道，一期仅MOCK',
  `callback_no` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '回调唯一编号',
  `refund_time` DATETIME DEFAULT NULL COMMENT '退款成功时间',
  `operator_id` BIGINT NOT NULL DEFAULT 0 COMMENT '发起操作人ID，0=系统',
  `reason` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '退款原因',
  `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链路追踪ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_refund_no` (`tenant_id`, `refund_no`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_seller_order_no` (`tenant_id`, `seller_id`, `order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='退款流水表，一期仅整单退且只模拟资金';
```

