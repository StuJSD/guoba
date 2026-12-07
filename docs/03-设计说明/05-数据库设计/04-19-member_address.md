| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-19 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.4.1

### 4.4 会员与审计域（19～20）

#### 4.4.1 `member_address` 会员收货地址

```sql
CREATE TABLE IF NOT EXISTS `member_address` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID',
  `tenant_id` BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID，1=平台自营TENANT_PLATFORM',
  `seller_id` BIGINT NOT NULL DEFAULT 1 COMMENT '销方ID，一期恒1（SELLER_SELF），地址随会员不随销方',
  `member_id` BIGINT NOT NULL COMMENT '会员ID，全局唯一，不属于任何租户',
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
  KEY `idx_tenant_id_id` (`tenant_id`, `id`),
  KEY `idx_tenant_member_default` (`tenant_id`, `member_id`, `is_default`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='会员收货地址表，seller_id一期恒1';
```

