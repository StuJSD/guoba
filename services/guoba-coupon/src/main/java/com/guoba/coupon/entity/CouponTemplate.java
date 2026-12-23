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
 * 优惠券模板表，一期仅平台固定金额满减券（coupon_template）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("coupon_template")
public class CouponTemplate extends SellerScopedEntity {

    /** 券模板编码，销方内唯一 */
    @TableField("coupon_code")
    private String couponCode;

    /** 券名称 */
    @TableField("coupon_name")
    private String couponName;

    /** 券类型：1固定金额满减券（一期唯一支持），其他类型不实现 */
    @TableField("coupon_type")
    private Integer couponType;

    /** 使用门槛，订单小计达到方可使用 */
    @TableField("threshold_amount")
    private BigDecimal thresholdAmount;

    /** 抵扣金额，必须大于0且小于等于门槛 */
    @TableField("discount_amount")
    private BigDecimal discountAmount;

    /** 发行总量，0表示不限 */
    @TableField("total_count")
    private Integer totalCount;

    /** 已使用数量 */
    @TableField("used_count")
    private Integer usedCount;

    /** 每人限领数量 */
    @TableField("per_member_limit")
    private Integer perMemberLimit;

    /** 有效期开始时间 */
    @TableField("valid_start_time")
    private LocalDateTime validStartTime;

    /** 有效期结束时间 */
    @TableField("valid_end_time")
    private LocalDateTime validEndTime;

    /** 领取后有效天数，0表示使用固定有效期 */
    @TableField("valid_days")
    private Integer validDays;

    /** 模板状态：1启用，2停用 */
    @TableField("status")
    private Integer status;
}
