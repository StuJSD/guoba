-- guoba-cart 建表脚本
-- 来源：docs/03-设计说明/02-数据库设计.md（按本服务归属域抽取）
-- 由 Spring Boot 的 spring.sql.init 在启动时执行；语句幂等（CREATE TABLE IF NOT EXISTS）。
-- 手动执行示例（在目标库下执行）：mysql -h192.168.1.71 -uroot -p guoba < schema.sql

CREATE TABLE IF NOT EXISTS `cart_item` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF；C2C按销方分组结算',
 `member_id` BIGINT NOT NULL DEFAULT 0 COMMENT '会员ID，全局唯一；游客购物车为0并配合guest_token',
 `guest_token` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '游客购物车令牌，登录后合并并清空',
 `spu_id` BIGINT NOT NULL COMMENT 'SPU ID',
 `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
 `quantity` INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '数量，不得超过可售库存',
 `checked` TINYINT NOT NULL DEFAULT 1 COMMENT '是否勾选结算：0否，1是',
 `price_snapshot` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '加购时价格快照，仅展示，结算必须服务端重算',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `expired` TINYINT NOT NULL DEFAULT 0 COMMENT '过期归档标记：0正常，1已过期归档，恢复后回灌Redis并清除',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_cart_item` (`seller_id`, `member_id`, `guest_token`, `sku_id`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_member` (`seller_id`, `member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='购物车过期归档表，承接Redis过期hash内容供恢复';
