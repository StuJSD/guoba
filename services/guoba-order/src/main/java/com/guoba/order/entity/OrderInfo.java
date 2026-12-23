package com.guoba.order.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单主表，C2C子单复用本表，parent_order_id一期恒0（order_info）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("order_info")
public class OrderInfo extends SellerScopedEntity {

    /** 订单号，销方内唯一，业务幂等键 */
    @TableField("order_no")
    private String orderNo;

    /** 父订单ID，C2C子单复用本表；一期恒0不拆单 */
    @TableField("parent_order_id")
    private Long parentOrderId;

    /** 提交订单幂等键，NULL表示未使用；重复提交返回原订单 */
    @TableField("request_id")
    private String requestId;

    /** 会员ID，全局唯一 */
    @TableField("member_id")
    private Long memberId;

    /** 收货人姓名快照 */
    @TableField("receiver_name")
    private String receiverName;

    /** 收货人手机号快照 */
    @TableField("receiver_phone")
    private String receiverPhone;

    /** 省快照 */
    @TableField("province")
    private String province;

    /** 市快照 */
    @TableField("city")
    private String city;

    /** 区快照 */
    @TableField("district")
    private String district;

    /** 详细地址快照 */
    @TableField("detail_address")
    private String detailAddress;

    /** 订单小计，Σ行小计 */
    @TableField("item_amount")
    private BigDecimal itemAmount;

    /** 会员优惠合计 */
    @TableField("member_discount_amount")
    private BigDecimal memberDiscountAmount;

    /** 券抵扣金额 */
    @TableField("coupon_discount_amount")
    private BigDecimal couponDiscountAmount;

    /** 运费，一期默认0 */
    @TableField("freight_amount")
    private BigDecimal freightAmount;

    /** 应付=max(0,小计-券抵扣+运费)，服务端定价快照 */
    @TableField("payable_amount")
    private BigDecimal payableAmount;

    /** 使用的优惠券实例ID，0=未使用 */
    @TableField("coupon_id")
    private Long couponId;

    /** 券实例编号快照 */
    @TableField("coupon_no")
    private String couponNo;

    /** 一期订单状态：1待付款PENDING_PAYMENT，2已付款PAID，3待发货WAIT_SHIP，4已发货SHIPPED，5已完成COMPLETED，6已取消CANCELLED，7退款中REFUNDING，8已退款REFUNDED；C2C担保态不混入一期 */
    @TableField("status")
    private Integer status;

    /** 支付成功时间 */
    @TableField("pay_time")
    private LocalDateTime payTime;

    /** 发货时间 */
    @TableField("delivery_time")
    private LocalDateTime deliveryTime;

    /** 完成时间 */
    @TableField("complete_time")
    private LocalDateTime completeTime;

    /** 关闭或取消时间 */
    @TableField("close_time")
    private LocalDateTime closeTime;

    /** 创建链路追踪ID */
    @TableField("trace_id")
    private String traceId;

    /** 订单备注 */
    @TableField("remark")
    private String remark;
}
