| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-15 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.3.5

#### 4.3.5 `payment_flow` 支付流水

```sql
CREATE TABLE IF NOT EXISTS `payment_flow` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '收款销方ID，一期恒1平台合并收款；C2C父单合并收款仍为1',
  `out_trade_no` VARCHAR(64) NOT NULL COMMENT '商户支付单号，租户内唯一，回调幂等键',
  `order_no` VARCHAR(64) NOT NULL COMMENT '关联订单号',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `pay_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '支付金额',
  `pay_channel` VARCHAR(32) NOT NULL DEFAULT 'MOCK' COMMENT '支付渠道，一期仅MOCK模拟，不接真实资金',
  `pay_status` TINYINT NOT NULL DEFAULT 1 COMMENT '支付状态：1待支付，2支付成功，3支付失败，4已关闭',
  `trade_no` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '渠道流水号，一期模拟值',
  `callback_no` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '回调唯一编号，用于重复回调识别',
  `paid_time` DATETIME DEFAULT NULL COMMENT '支付成功时间',
  `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链路追踪ID',
  `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_out_trade_no` (`tenant_id`, `out_trade_no`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_order_no` (`tenant_id`, `order_no`),
  KEY `idx_tenant_seller_create_time` (`tenant_id`, `seller_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='支付流水表，一期全部为MOCK模拟流水';
```

