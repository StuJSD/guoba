package com.guoba.coupon.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券实例表，一期跨商户核销一律拒绝（coupon_instance）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("coupon_instance")
public class CouponInstance extends SellerScopedEntity {

    /** 券实例编号，销方内唯一 */
    @TableField("coupon_no")
    private String couponNo;

    /** 券模板ID */
    @TableField("template_id")
    private Long templateId;

    /** 持有会员ID */
    @TableField("member_id")
    private Long memberId;

    /** 门槛快照 */
    @TableField("threshold_amount")
    private BigDecimal thresholdAmount;

    /** 抵扣金额快照 */
    @TableField("discount_amount")
    private BigDecimal discountAmount;

    /** 核销订单号，未使用为空串 */
    @TableField("order_no")
    private String orderNo;

    /** 券状态：1未使用，2已使用，3已过期，4已作废 */
    @TableField("status")
    private Integer status;

    /** 发放操作人ID，0=系统 */
    @TableField("issuer_id")
    private Long issuerId;

    /** 生效时间 */
    @TableField("valid_start_time")
    private LocalDateTime validStartTime;

    /** 失效时间 */
    @TableField("valid_end_time")
    private LocalDateTime validEndTime;

    /** 核销时间 */
    @TableField("use_time")
    private LocalDateTime useTime;
}
