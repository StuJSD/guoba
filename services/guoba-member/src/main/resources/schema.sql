-- guoba-member 建表脚本
-- 来源：docs/03-设计说明/02-数据库设计.md（按本服务归属域抽取）
-- 由 Spring Boot 的 spring.sql.init 在启动时执行；语句幂等（CREATE TABLE IF NOT EXISTS）。
-- 手动执行示例（在目标库下执行）：mysql -h192.168.1.71 -uroot -p guoba < schema.sql

CREATE TABLE IF NOT EXISTS `member` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID；即全局member_id',
 `phone` VARCHAR(32) NOT NULL COMMENT '登录手机号，全局唯一',
 `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt密码密文',
 `nickname` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '会员昵称',
 `level_code` VARCHAR(32) NOT NULL DEFAULT 'NORMAL' COMMENT '会员等级编码，一期默认NORMAL；等级明细由关联表维护',
 `status` TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态：1正常，2禁用',
 `last_login_time` DATETIME DEFAULT NULL COMMENT '最近登录时间',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_phone` (`phone`),
 KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='全局会员主表，无seller_id，商户隔离插件白名单豁免；会员编号、积分成长值、实名与注销标记由关联表承载';

CREATE TABLE IF NOT EXISTS `member_address` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，一期恒1（SELLER_SELF），地址随会员不随销方',
 `member_id` BIGINT NOT NULL COMMENT '会员ID，全局唯一',
 `receiver_name` VARCHAR(100) NOT NULL COMMENT '收货人姓名',
 `receiver_phone` VARCHAR(32) NOT NULL COMMENT '收货人手机号',
 `province` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '省',
 `city` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '市',
 `district` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '区',
 `detail_address` VARCHAR(300) NOT NULL COMMENT '详细地址',
 `post_code` VARCHAR(20) NOT NULL DEFAULT '' COMMENT '邮政编码',
 `label` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '地址标签，如家、公司',
 `is_default` TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认地址：0否，1是；同一会员仅一条为1',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_member_default` (`seller_id`, `member_id`, `is_default`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='会员收货地址表，seller_id一期恒1';

CREATE TABLE IF NOT EXISTS `audit_log` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '操作涉及销方ID，1=平台自营销方SELLER_SELF',
 `operator_id` BIGINT NOT NULL DEFAULT 0 COMMENT '操作人ID；商户操作员与会员分体系',
 `operator_name` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '操作人显示名快照',
 `operator_role` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '操作角色：ADMIN、WAREHOUSE、MEMBER、SYSTEM、PLATFORM_OPERATOR',
 `biz_type` VARCHAR(64) NOT NULL COMMENT '业务类型：PRODUCT_ON_SALE、PRICE_CHANGE、REFUND、STOCK_ADJUST、FULL_VIEW_QUERY等',
 `biz_no` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '业务单号',
 `action` VARCHAR(64) NOT NULL COMMENT '动作：CREATE、UPDATE、DELETE、QUERY、APPROVE、REJECT',
 `before_value` TEXT COMMENT '变更前摘要，JSON字符串，脱敏后写入',
 `after_value` TEXT COMMENT '变更后摘要，JSON字符串，脱敏后写入',
 `reason` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '操作原因或全量查询用途',
 `result_count` INT NOT NULL DEFAULT 0 COMMENT '影响或返回记录条数，全量查询默认限量1000',
 `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链路追踪ID，MQ与Feign透传',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_operator_create_time` (`seller_id`, `operator_id`, `create_time`),
 KEY `idx_seller_biz_type_no` (`seller_id`, `biz_type`, `biz_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='审计日志表，平台管理员全量查询操作也必须落此表，只追加不修改';

CREATE TABLE IF NOT EXISTS `biz_seller` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID；平台自营销方固定1',
 `seller_code` VARCHAR(64) NOT NULL COMMENT '销方编码，全局唯一；seed为SELF_STORE',
 `seller_name` VARCHAR(200) NOT NULL COMMENT '销方或店铺名称',
 `shop_type` TINYINT NOT NULL DEFAULT 1 COMMENT '店铺类型：1自营店，2第三方店（C2C预留）',
 `status` TINYINT NOT NULL DEFAULT 1 COMMENT '店铺状态：1启用，2停用，3审核中（C2C预留）',
 `contact_name` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '联系人',
 `contact_phone` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '联系电话',
 `settle_cycle_days` INT NOT NULL DEFAULT 0 COMMENT '结算周期天数，0=无结算；一期恒0',
 `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_code` (`seller_code`),
 KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='销方与店铺元数据表，一期仅元数据无入驻流程';

CREATE TABLE IF NOT EXISTS `sys_config` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `config_key` VARCHAR(128) NOT NULL COMMENT '配置键，全局唯一',
 `config_value` VARCHAR(512) NOT NULL COMMENT '配置值，字符串存储，业务侧按类型转换',
 `config_desc` VARCHAR(300) NOT NULL DEFAULT '' COMMENT '配置说明',
 `config_type` TINYINT NOT NULL DEFAULT 1 COMMENT '配置类型：1数值，2字符串，3布尔，4JSON字符串',
 `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，2停用',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_config_key` (`config_key`),
 KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='系统配置表，全局配置，商户隔离插件豁免';
