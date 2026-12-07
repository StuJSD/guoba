| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-12 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.3.2

#### 4.3.2 `order_info` 订单主表

```sql
CREATE TABLE IF NOT EXISTS `order_info` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM，创建后不可变',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF，创建后不可变',
  `order_no` VARCHAR(64) NOT NULL COMMENT '订单号，租户内唯一，业务幂等键',
  `parent_order_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父订单ID，C2C子单复用本表；一期恒0不拆单',
  `request_id` VARCHAR(64) DEFAULT NULL COMMENT '提交订单幂等键，NULL表示未使用；重复提交返回原订单',
  `member_id` BIGINT NOT NULL COMMENT '会员ID，全局唯一，不属于任何租户',
  `receiver_name` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '收货人姓名快照',
  `receiver_phone` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '收货人手机号快照',
  `province` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '省快照',
  `city` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '市快照',
  `district` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '区快照',
  `detail_address` VARCHAR(300) NOT NULL DEFAULT '' COMMENT '详细地址快照',
  `item_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '订单小计，Σ行小计',
  `member_discount_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '会员优惠合计',
  `coupon_discount_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '券抵扣金额',
  `freight_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '运费，一期默认0',
  `payable_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '应付=max(0,小计-券抵扣+运费)，服务端定价快照',
  `coupon_id` BIGINT NOT NULL DEFAULT 0 COMMENT '使用的优惠券实例ID，0=未使用',
  `coupon_no` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '券实例编号快照',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '一期订单状态：1待付款PENDING_PAYMENT，2已付款PAID，3待发货WAIT_SHIP，4已发货SHIPPED，5已完成COMPLETED，6已取消CANCELLED，7退款中REFUNDING，8已退款REFUNDED；C2C担保态不混入一期',
  `pay_time` DATETIME DEFAULT NULL COMMENT '支付成功时间',
  `delivery_time` DATETIME DEFAULT NULL COMMENT '发货时间',
  `complete_time` DATETIME DEFAULT NULL COMMENT '完成时间',
  `close_time` DATETIME DEFAULT NULL COMMENT '关闭或取消时间',
  `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建链路追踪ID',
  `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '订单备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号，状态流转必须校验',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_order_no` (`tenant_id`, `order_no`),
  UNIQUE KEY `uk_tenant_request_id` (`tenant_id`, `request_id`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_member_create_time` (`tenant_id`, `member_id`, `create_time`),
  KEY `idx_tenant_seller_status_create_time` (`tenant_id`, `seller_id`, `status`, `create_time`),
  KEY `idx_tenant_parent_order_id` (`tenant_id`, `parent_order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='订单主表，C2C子单复用本表，parent_order_id一期恒0';
```

