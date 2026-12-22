-- guoba-product 商品域建表脚本
-- 来源：docs/03-设计说明/02-数据库设计.md §4.1（商品域 1～8）
-- 由 Spring Boot 的 spring.sql.init 在启动时执行；语句幂等（CREATE TABLE IF NOT EXISTS）。
-- 手动执行示例（在目标库下执行）：mysql -h192.168.1.71 -uroot -p product < schema.sql

CREATE TABLE IF NOT EXISTS `product_spu` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID，不由数据库自增',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF，创建后不可变',
 `spu_code` VARCHAR(64) NOT NULL COMMENT 'SPU编码，销方内唯一',
 `spu_name` VARCHAR(200) NOT NULL COMMENT 'SPU名称',
 `spu_subtitle` VARCHAR(300) NOT NULL DEFAULT '' COMMENT '副标题',
 `category_id` BIGINT NOT NULL COMMENT '所属分类ID',
 `brand_id` BIGINT NOT NULL DEFAULT 0 COMMENT '品牌ID，0=未绑定',
 `main_image` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '主图对象存储路径',
 `description` TEXT COMMENT '商品详情富文本或描述',
 `unit` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '计量单位',
 `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值，越大越靠前',
 `status` TINYINT NOT NULL DEFAULT 2 COMMENT '商品状态：1上架ON_SALE，2下架OFF_SALE；售罄由SKU可售库存派生不落库',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_spu_code` (`seller_id`, `spu_code`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_status` (`seller_id`, `status`),
 KEY `idx_seller_category` (`seller_id`, `category_id`),
 KEY `idx_seller_brand` (`seller_id`, `brand_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='商品SPU表';

CREATE TABLE IF NOT EXISTS `product_sku` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF，创建后不可变',
 `spu_id` BIGINT NOT NULL COMMENT '所属SPU ID',
 `sku_code` VARCHAR(64) NOT NULL COMMENT 'SKU编码，销方内唯一',
 `sku_name` VARCHAR(200) NOT NULL COMMENT 'SKU名称',
 `sku_attrs` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '规格摘要，如原味/150g',
 `spec_json` JSON COMMENT '规格属性JSON，键为attr_id，值为attr_value_id或文本',
 `barcode` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '条码，一期可空串',
 `sale_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '销售价，上架前必须大于0，改价写product_sku_price_log',
 `member_price` DECIMAL(12,2) DEFAULT NULL COMMENT '会员价，NULL表示不设置；优先级高于销售价',
 `market_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '市场参考价，仅展示',
 `image_url` VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'SKU图片对象存储路径',
 `weight_gram` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '重量（克），一期运费不按重量计算',
 `status` TINYINT NOT NULL DEFAULT 2 COMMENT 'SKU状态：1上架ON_SALE，2下架OFF_SALE；新增默认下架',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号，改价需带版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_sku_code` (`seller_id`, `sku_code`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_spu` (`seller_id`, `spu_id`),
 KEY `idx_seller_status` (`seller_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='商品SKU表，价格与库存最小单位';

CREATE TABLE IF NOT EXISTS `product_category` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
 `category_code` VARCHAR(64) NOT NULL COMMENT '分类编码，销方内唯一',
 `category_name` VARCHAR(100) NOT NULL COMMENT '分类名称',
 `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父分类ID，0=一级分类',
 `category_level` TINYINT NOT NULL DEFAULT 1 COMMENT '分类层级：1一级，2二级',
 `sort` INT NOT NULL DEFAULT 0 COMMENT '同级排序值',
 `icon_url` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '分类图标路径',
 `is_show` TINYINT NOT NULL DEFAULT 1 COMMENT '是否前台展示：0否，1是',
 `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_category_code` (`seller_id`, `category_code`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_parent_sort` (`seller_id`, `parent_id`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='商品分类表，平台公共分类与商户自定义分类共存';

CREATE TABLE IF NOT EXISTS `product_brand` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
 `brand_code` VARCHAR(64) NOT NULL COMMENT '品牌编码，销方内唯一',
 `brand_name` VARCHAR(100) NOT NULL COMMENT '品牌名称',
 `logo_url` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '品牌LOGO路径',
 `description` VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '品牌描述',
 `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值',
 `is_show` TINYINT NOT NULL DEFAULT 1 COMMENT '是否前台展示：0否，1是',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_brand_code` (`seller_id`, `brand_code`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_brand_name` (`seller_id`, `brand_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='品牌表';

CREATE TABLE IF NOT EXISTS `product_attr` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
 `attr_code` VARCHAR(64) NOT NULL COMMENT '属性编码，销方内唯一',
 `attr_name` VARCHAR(100) NOT NULL COMMENT '属性名称',
 `attr_group_id` BIGINT NOT NULL DEFAULT 0 COMMENT '属性分组ID，0=未分组',
 `attr_type` TINYINT NOT NULL DEFAULT 1 COMMENT '属性类型：1销售属性，2参数属性；同表区分',
 `input_type` TINYINT NOT NULL DEFAULT 2 COMMENT '录入方式：1手工输入，2列表选择',
 `is_required` TINYINT NOT NULL DEFAULT 0 COMMENT '是否必填：0否，1是',
 `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值',
 `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_attr_code` (`seller_id`, `attr_code`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_attr_group` (`seller_id`, `attr_group_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='商品属性定义表';

CREATE TABLE IF NOT EXISTS `product_attr_value` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
 `attr_id` BIGINT NOT NULL COMMENT '所属属性ID',
 `attr_value_code` VARCHAR(64) NOT NULL COMMENT '属性值编码，销方内唯一',
 `attr_value_name` VARCHAR(100) NOT NULL COMMENT '属性值名称，如原味、150g',
 `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值',
 `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_attr_value_code` (`seller_id`, `attr_value_code`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_attr` (`seller_id`, `attr_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='商品属性值表';

CREATE TABLE IF NOT EXISTS `product_spu_attr_value` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
 `spu_id` BIGINT NOT NULL COMMENT '所属SPU ID',
 `attr_id` BIGINT NOT NULL COMMENT '属性ID',
 `attr_value_id` BIGINT NOT NULL DEFAULT 0 COMMENT '属性值ID，手工输入属性可为0',
 `attr_value_text` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '手工输入的属性值文本',
 `sort` INT NOT NULL DEFAULT 0 COMMENT '展示排序值',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_spu_attr_value` (`seller_id`, `spu_id`, `attr_id`, `attr_value_id`, `attr_value_text`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_spu` (`seller_id`, `spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='SPU属性值关联表，与SPU同销方校验';

CREATE TABLE IF NOT EXISTS `product_sku_price_log` (
 `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
 `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，1=平台自营销方SELLER_SELF',
 `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
 `change_no` VARCHAR(64) NOT NULL COMMENT '改价业务单号，销方内唯一，用于幂等',
 `old_sale_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '变更前销售价',
 `new_sale_price` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '变更后销售价',
 `old_member_price` DECIMAL(12,2) DEFAULT NULL COMMENT '变更前会员价',
 `new_member_price` DECIMAL(12,2) DEFAULT NULL COMMENT '变更后会员价',
 `change_type` TINYINT NOT NULL DEFAULT 1 COMMENT '变更类型：1后台改价，2会员价调整，3系统初始化',
 `operator_id` BIGINT NOT NULL DEFAULT 0 COMMENT '操作人ID，0=系统',
 `reason` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '变更原因',
 `trace_id` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '链路追踪ID',
 `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
 `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
 `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
 PRIMARY KEY (`id`),
 UNIQUE KEY `uk_seller_change_no` (`seller_id`, `change_no`),
 KEY `idx_seller_id` (`seller_id`, `id`),
 KEY `idx_seller_sku_create_time` (`seller_id`, `sku_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='SKU改价审计日志，只追加不修改';
