package com.guoba.order.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 订单状态日志，只追加不修改，随订单归档（order_status_log）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("order_status_log")
public class OrderStatusLog extends SellerScopedEntity {

    /** 订单ID */
    @TableField("order_id")
    private Long orderId;

    /** 变更前状态：0=订单创建前哨兵，其余同order_info.status枚举 */
    @TableField("from_status")
    private Integer fromStatus;

    /** 变更后状态，枚举同order_info.status */
    @TableField("to_status")
    private Integer toStatus;

    /** 触发动作：SUBMIT、PAY、SHIP、CONFIRM、CANCEL、REFUND等 */
    @TableField("action")
    private String action;

    /** 操作人ID，0=系统 */
    @TableField("operator_id")
    private Long operatorId;

    /** 操作角色：MEMBER、SYSTEM、ADMIN、WAREHOUSE */
    @TableField("operator_role")
    private String operatorRole;

    /** 状态变更原因 */
    @TableField("reason")
    private String reason;

    /** 链路追踪ID */
    @TableField("trace_id")
    private String traceId;
}
