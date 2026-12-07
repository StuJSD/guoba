| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-25 |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4.7

### 4.7 系统表补充：`sys_config`

```sql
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='系统配置表，全局配置，MyBatis-Plus租户插件豁免';
```

> 该表不在 29 的 24 张清单内，是租户插件白名单所需的系统表补充；**无 `tenant_id` / `seller_id`**，其唯一键不带租户属于白名单例外。配置优先走 Nacos，表中只放需要初始化且允许后台维护的业务默认值；两者冲突时以 Nacos 为准并在 `08` 记录。

