-- guoba-ware 建表脚本
-- 来源：docs/03-设计说明/02-数据库设计.md（按本服务归属域抽取）
-- 由 Spring Boot 的 spring.sql.init 在启动时执行；语句幂等（CREATE TABLE IF NOT EXISTS）。
-- 手动执行示例（在目标库下执行）：mysql -h192.168.1.71 -uroot -p guoba < schema.sql

CREATE TABLE IF NOT EXISTS `wms_stock` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
 `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
 `warehouse_id` BIGINT NOT NULL DEFAULT 1 COMMENT '仓库ID，一期仅平台仓1',
 `stock_total` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '实物可用总量，支付真实扣减减少、退款回补增加',
 `locked` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '被待付款或退款中订单预占数量',
 `available` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '可售库存=stock_total-locked，必须大于等于0；由服务保持一致',
 `warning_stock` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '预警阈值，0=不预警',
 `status` TINYINT NOT NULL DEFAULT 1 COMMENT '库存行状态：1启用，2停用',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号，并发锁库与扣减必须带版本号或行锁',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_sku_warehouse` (`seller_id`, `sku_id`, `warehouse_id`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_status` (`seller_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='库存主表，多店多仓路由依据';

CREATE TABLE IF NOT EXISTS `stock_log` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
 `biz_no` VARCHAR(64) NOT NULL COMMENT '业务单号：订单号、调整单号或退款单号',
 `line_no` INT NOT NULL DEFAULT 1 COMMENT '业务行号，订单锁库幂等键为订单号+SKU号+行号',
 `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
 `warehouse_id` BIGINT NOT NULL DEFAULT 1 COMMENT '仓库ID',
 `change_type` TINYINT NOT NULL COMMENT '变更类型：1下单锁库，2超时或取消释放，3支付真实扣减，4退款回补，5手工调整',
 `change_quantity` INT NOT NULL COMMENT '有符号变化量：锁库与扣减为负，释放与回补为正',
 `before_total` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '变更前stock_total',
 `after_total` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '变更后stock_total',
 `before_locked` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '变更前locked',
 `after_locked` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '变更后locked',
 `operator_id` BIGINT NOT NULL DEFAULT 0 COMMENT '操作人ID，0=系统',
 `operator_role` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '操作角色：MEMBER、SYSTEM、ADMIN、WAREHOUSE',
 `reason` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '变更原因',
 `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链路追踪ID',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_biz_sku_line` (`seller_id`, `biz_no`, `sku_id`, `line_no`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_sku_create_time` (`seller_id`, `sku_id`, `create_time`),
 KEY `idx_seller_biz_no` (`seller_id`, `biz_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='库存流水表，只追加，按销方归档';
