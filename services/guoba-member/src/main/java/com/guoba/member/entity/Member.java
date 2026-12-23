package com.guoba.member.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * 全局会员主表（member），无 seller_id，处于商户体系之外，
 * 商户隔离插件白名单豁免；会员编号、积分成长值、实名与注销标记由关联表承载。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("member")
public class Member extends BaseEntity {

    /** 登录手机号，全局唯一 */
    @TableField("phone")
    private String phone;

    /** BCrypt 密码密文 */
    @TableField("password_hash")
    private String passwordHash;

    /** 会员昵称 */
    @TableField("nickname")
    private String nickname;

    /** 会员等级编码，一期默认 NORMAL；等级明细由关联表维护 */
    @TableField("level_code")
    private String levelCode;

    /** 账号状态：1正常，2禁用 */
    @TableField("status")
    private Integer status;

    /** 最近登录时间 */
    @TableField("last_login_time")
    private LocalDateTime lastLoginTime;
}
