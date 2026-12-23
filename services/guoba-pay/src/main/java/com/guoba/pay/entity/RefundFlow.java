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
 * 退款流水表，一期仅整单退且只模拟资金（refund_flow）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("refund_flow")
public class RefundFlow extends SellerScopedEntity {

    /** 退款单号，销方内唯一，回调幂等键 */
    @TableField("refund_no")
    private String refundNo;

    /** 关联订单号 */
    @TableField("order_no")
    private String orderNo;

    /** 订单ID */
    @TableField("order_id")
    private Long orderId;

    /** 会员ID */
    @TableField("member_id")
    private Long memberId;

    /** 退款金额 */
    @TableField("refund_amount")
    private BigDecimal refundAmount;

    /** 退款类型：1整单退款（一期唯一支持），2部分退款（C2C预留） */
    @TableField("refund_type")
    private Integer refundType;

    /** 退款状态：1申请中，2退款中，3退款成功，4退款失败，5已关闭 */
    @TableField("refund_status")
    private Integer refundStatus;

    /** 退款渠道，一期仅MOCK */
    @TableField("channel")
    private String channel;

    /** 回调唯一编号 */
    @TableField("callback_no")
    private String callbackNo;

    /** 退款成功时间 */
    @TableField("refund_time")
    private LocalDateTime refundTime;

    /** 发起操作人ID，0=系统 */
    @TableField("operator_id")
    private Long operatorId;

    /** 退款原因 */
    @TableField("reason")
    private String reason;

    /** 链路追踪ID */
    @TableField("trace_id")
    private String traceId;
}
