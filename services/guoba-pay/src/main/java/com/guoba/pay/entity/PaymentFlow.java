package com.guoba.pay.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付流水表，一期全部为MOCK模拟流水（payment_flow）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("payment_flow")
public class PaymentFlow extends SellerScopedEntity {

    /** 商户支付单号，销方内唯一，回调幂等键 */
    @TableField("out_trade_no")
    private String outTradeNo;

    /** 关联订单号 */
    @TableField("order_no")
    private String orderNo;

    /** 会员ID */
    @TableField("member_id")
    private Long memberId;

    /** 支付金额 */
    @TableField("pay_amount")
    private BigDecimal payAmount;

    /** 支付渠道，一期仅MOCK模拟，不接真实资金 */
    @TableField("pay_channel")
    private String payChannel;

    /** 支付状态：1待支付，2支付成功，3支付失败，4已关闭 */
    @TableField("pay_status")
    private Integer payStatus;

    /** 渠道流水号，一期模拟值 */
    @TableField("trade_no")
    private String tradeNo;

    /** 回调唯一编号，用于重复回调识别 */
    @TableField("callback_no")
    private String callbackNo;

    /** 支付成功时间 */
    @TableField("paid_time")
    private LocalDateTime paidTime;

    /** 链路追踪ID */
    @TableField("trace_id")
    private String traceId;

    /** 备注 */
    @TableField("remark")
    private String remark;
}
