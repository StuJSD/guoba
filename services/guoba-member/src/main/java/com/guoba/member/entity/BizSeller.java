package com.guoba.member.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 销方与店铺元数据表，一期仅元数据无入驻流程（biz_seller）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("biz_seller")
public class BizSeller extends BaseEntity {

    /** 销方编码，全局唯一；seed为SELF_STORE */
    @TableField("seller_code")
    private String sellerCode;

    /** 销方或店铺名称 */
    @TableField("seller_name")
    private String sellerName;

    /** 店铺类型：1自营店，2第三方店（C2C预留） */
    @TableField("shop_type")
    private Integer shopType;

    /** 店铺状态：1启用，2停用，3审核中（C2C预留） */
    @TableField("status")
    private Integer status;

    /** 联系人 */
    @TableField("contact_name")
    private String contactName;

    /** 联系电话 */
    @TableField("contact_phone")
    private String contactPhone;

    /** 结算周期天数，0=无结算；一期恒0 */
    @TableField("settle_cycle_days")
    private Integer settleCycleDays;

    /** 备注 */
    @TableField("remark")
    private String remark;
}
