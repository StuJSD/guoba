| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-18 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.3.8

#### 4.3.8 `coupon_instance` 优惠券实例

```sql
CREATE TABLE IF NOT EXISTS `coupon_instance` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '券归属销方ID，一期恒1；核销要求订单seller_id与券一致',
  `coupon_no` VARCHAR(64) NOT NULL COMMENT '券实例编号，租户内唯一',
  `template_id` BIGINT NOT NULL COMMENT '券模板ID',
  `member_id` BIGINT NOT NULL COMMENT '持有会员ID',
  `threshold_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '门槛快照',
  `discount_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '抵扣金额快照',
  `order_no` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '核销订单号，未使用为空串',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '券状态：1未使用，2已使用，3已过期，4已作废',
  `issuer_id` BIGINT NOT NULL DEFAULT 0 COMMENT '发放操作人ID，0=系统',
  `valid_start_time` DATETIME DEFAULT NULL COMMENT '生效时间',
  `valid_end_time` DATETIME DEFAULT NULL COMMENT '失效时间',
  `use_time` DATETIME DEFAULT NULL COMMENT '核销时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发放时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号，核销必须校验',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_coupon_no` (`tenant_id`, `coupon_no`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_member_status` (`tenant_id`, `member_id`, `status`),
  KEY `idx_tenant_order_no` (`tenant_id`, `order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='优惠券实例表，一期跨商户核销一律拒绝';
```

