package com.guoba.member.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 会员收货地址表，seller_id一期恒1（member_address）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("member_address")
public class MemberAddress extends SellerScopedEntity {

    /** 会员ID，全局唯一 */
    @TableField("member_id")
    private Long memberId;

    /** 收货人姓名 */
    @TableField("receiver_name")
    private String receiverName;

    /** 收货人手机号 */
    @TableField("receiver_phone")
    private String receiverPhone;

    /** 省 */
    @TableField("province")
    private String province;

    /** 市 */
    @TableField("city")
    private String city;

    /** 区 */
    @TableField("district")
    private String district;

    /** 详细地址 */
    @TableField("detail_address")
    private String detailAddress;

    /** 邮政编码 */
    @TableField("post_code")
    private String postCode;

    /** 地址标签，如家、公司 */
    @TableField("label")
    private String label;

    /** 是否默认地址：0否，1是；同一会员仅一条为1 */
    @TableField("is_default")
    private Integer isDefault;
}
