| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-23 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.6.1

### 4.6 C2C 预留表（23～24，一期不建/可推迟）

> 以下两张表给出完整 DDL 供评审存档，**一期不执行建表**（或建表不启用、无数据写入）。理由：一期没有分账结算与评价功能，建空表会给门禁、备份与数据字典带来噪音；它们属于 C2C 新增模块表，启用时不改任何核心表结构（29 第 4.1 节）。若 M3 评审决定提前建表，必须同步登记变更，且仍然预埋归属字段与索引。

#### 4.6.1 `settle_detail` 分账明细（预留，一期不建）

```sql
CREATE TABLE IF NOT EXISTS `settle_detail` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '分账销方ID，按子单seller_id拆分',
  `settle_no` VARCHAR(64) NOT NULL COMMENT '分账单号，租户+销方内唯一',
  `order_id` BIGINT NOT NULL COMMENT '订单ID；C2C子单ID',
  `parent_order_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父订单ID，与order_info.parent_order_id对应',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `goods_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '商品货款',
  `commission_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '平台佣金，一期恒0',
  `refund_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '冲销退款金额',
  `settle_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '应结金额=货款-佣金-退款',
  `currency` CHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '币种',
  `settle_status` TINYINT NOT NULL DEFAULT 0 COMMENT '结算状态：0待计算，1待结算，2已结算，3挂起人工复核',
  `settle_time` DATETIME DEFAULT NULL COMMENT '结算完成时间',
  `rule_version` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '佣金规则版本，规则外置后记录',
  `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链路追踪ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_settle_no_seller` (`tenant_id`, `settle_no`, `seller_id`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_seller_create_time` (`tenant_id`, `seller_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='分账明细表，C2C预留，一期不建或建表不启用';
```

