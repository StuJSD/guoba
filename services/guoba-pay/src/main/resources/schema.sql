-- guoba-pay 建表脚本
-- 来源：docs/03-设计说明/02-数据库设计.md（按本服务归属域抽取）
-- 由 Spring Boot 的 spring.sql.init 在启动时执行；语句幂等（CREATE TABLE IF NOT EXISTS）。
-- 手动执行示例（在目标库下执行）：mysql -h192.168.1.71 -uroot -p guoba < schema.sql

CREATE TABLE IF NOT EXISTS `payment_flow` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '收款销方ID，一期恒1平台合并收款；C2C父单合并收款仍为1',
 `out_trade_no` VARCHAR(64) NOT NULL COMMENT '商户支付单号，销方内唯一，回调幂等键',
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
 UNIQUE KEY `uk_seller_out_trade_no` (`seller_id`, `out_trade_no`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_order_no` (`seller_id`, `order_no`),
 KEY `idx_seller_create_time` (`seller_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='支付流水表，一期全部为MOCK模拟流水';

CREATE TABLE IF NOT EXISTS `refund_flow` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '退款归属销方ID，一期恒1；C2C按子单销方归集',
 `refund_no` VARCHAR(64) NOT NULL COMMENT '退款单号，销方内唯一，回调幂等键',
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
 UNIQUE KEY `uk_seller_refund_no` (`seller_id`, `refund_no`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_order_no` (`seller_id`, `order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='退款流水表，一期仅整单退且只模拟资金';
