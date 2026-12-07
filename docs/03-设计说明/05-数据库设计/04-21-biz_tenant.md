| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-21 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.5.1

### 4.5 元数据表（21～22）

#### 4.5.1 `biz_tenant` 租户元数据（插件豁免）

```sql
CREATE TABLE IF NOT EXISTS `biz_tenant` (
  `id` BIGINT NOT NULL COMMENT '主键，雪花ID；平台自营固定1',
  `tenant_code` VARCHAR(64) NOT NULL COMMENT '租户编码，全局唯一；seed为PLATFORM_SELF',
  `tenant_name` VARCHAR(200) NOT NULL COMMENT '租户名称',
  `tenant_type` TINYINT NOT NULL DEFAULT 1 COMMENT '租户类型：1平台自营，2商户（C2C预留）',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '租户状态：1启用，2停用，3审核中（C2C预留）',
  `contact_name` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '联系人',
  `contact_phone` VARCHAR(32) NOT NULL DEFAULT '' COMMENT '联系电话',
  `license_no` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '资质编号，C2C启用',
  `remark` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_code` (`tenant_code`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='租户元数据表，系统元数据表，MyBatis-Plus租户插件豁免，一期仅1行';
```

> 本表是自身描述租户的元数据表，**不设 `tenant_id` / `seller_id`**（对齐 29 第 3.2.2 节）；其 `uk_tenant_code` 是全局唯一键，属于白名单表例外。新增商户租户 ID 由 ID 服务用雪花 ID 生成，从 100000 起（29 Q-03，C2C 步骤 1 前定 ADR）。

