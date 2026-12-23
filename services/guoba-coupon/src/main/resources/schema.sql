-- guoba-coupon 建表脚本
-- 来源：docs/03-设计说明/02-数据库设计.md（按本服务归属域抽取）
-- 由 Spring Boot 的 spring.sql.init 在启动时执行；语句幂等（CREATE TABLE IF NOT EXISTS）。
-- 手动执行示例（在目标库下执行）：mysql -h192.168.1.71 -uroot -p guoba < schema.sql

CREATE TABLE IF NOT EXISTS `coupon_template` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '发券销方ID，1=平台券；C2C商户券为商户店铺ID',
 `coupon_code` VARCHAR(64) NOT NULL COMMENT '券模板编码，销方内唯一',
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
 UNIQUE KEY `uk_seller_coupon_code` (`seller_id`, `coupon_code`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_status` (`seller_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='优惠券模板表，一期仅平台固定金额满减券';

CREATE TABLE IF NOT EXISTS `coupon_instance` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '券归属销方ID，一期恒1；核销要求订单seller_id与券一致',
 `coupon_no` VARCHAR(64) NOT NULL COMMENT '券实例编号，销方内唯一',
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
 UNIQUE KEY `uk_seller_coupon_no` (`seller_id`, `coupon_no`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_member_status` (`seller_id`, `member_id`, `status`),
 KEY `idx_seller_order_no` (`seller_id`, `order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='优惠券实例表，一期跨商户核销一律拒绝';
