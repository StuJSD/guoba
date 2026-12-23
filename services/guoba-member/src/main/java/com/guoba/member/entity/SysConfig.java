package com.guoba.member.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统配置表，全局配置，商户隔离插件豁免（sys_config）。
 */
@Data
@TableName("sys_config")
public class SysConfig {

    /** 主键，雪花ID */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 配置键，全局唯一 */
    @TableField("config_key")
    private String configKey;

    /** 配置值，字符串存储，业务侧按类型转换 */
    @TableField("config_value")
    private String configValue;

    /** 配置说明 */
    @TableField("config_desc")
    private String configDesc;

    /** 配置类型：1数值，2字符串，3布尔，4JSON字符串 */
    @TableField("config_type")
    private Integer configType;

    /** 状态：1启用，2停用 */
    @TableField("status")
    private Integer status;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 乐观锁版本号 */
    @Version
    @TableField("version")
    private Integer version;
}
