| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-17 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.3.7

#### 4.3.7 `coupon_template` 优惠券模板

```sql
CREATE TABLE IF NOT EXISTS `coupon_template` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '发券销方ID，1=平台券；C2C商户券为商户店铺ID',
  `coupon_code` VARCHAR(64) NOT NULL COMMENT '券模板编码，租户+销方内唯一',
  `coupon_name` VARCHAR(100) NOT NULL COMMENT '券名称',
  `coupon_type` TINYINT NOT NULL DEFAULT 1 COMMENT '券类型：1固定金额满减券（一期唯一支持），其他类型不实现',
  `threshold_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '使用门槛，订单小计达到方可使用',
  `discount_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '抵扣金额，必须大于0且小于等于门槛',
  `total_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '发行总量，0表示不限',
  `used_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '已使用数量',
  `per_member_limit` INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '每人限领数量',
  `valid_start_time` DATETIME DEFAULT NULL COMMENT '有效期开始时间',
  `valid_end_time` DATETIME DEFAULT NULL COMMENT '有效期结束时间',
  `valid_days` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '领取后有效天数，0表示使用固定有效期',
  `status` TINYINT NOT NULL DEFAULT 2 COMMENT '模板状态：1启用，2停用',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_seller_coupon_code` (`tenant_id`, `seller_id`, `coupon_code`),
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_seller_status` (`tenant_id`, `seller_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='优惠券模板表，一期仅平台固定金额满减券';
```

