package com.guoba.ware.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 库存流水表，只追加，按销方归档（stock_log）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("stock_log")
public class StockLog extends SellerScopedEntity {

    /** 业务单号：订单号、调整单号或退款单号 */
    @TableField("biz_no")
    private String bizNo;

    /** 业务行号，订单锁库幂等键为订单号+SKU号+行号 */
    @TableField("line_no")
    private Integer lineNo;

    /** SKU ID */
    @TableField("sku_id")
    private Long skuId;

    /** 仓库ID */
    @TableField("warehouse_id")
    private Long warehouseId;

    /** 变更类型：1下单锁库，2超时或取消释放，3支付真实扣减，4退款回补，5手工调整 */
    @TableField("change_type")
    private Integer changeType;

    /** 有符号变化量：锁库与扣减为负，释放与回补为正 */
    @TableField("change_quantity")
    private Integer changeQuantity;

    /** 变更前stock_total */
    @TableField("before_total")
    private Integer beforeTotal;

    /** 变更后stock_total */
    @TableField("after_total")
    private Integer afterTotal;

    /** 变更前locked */
    @TableField("before_locked")
    private Integer beforeLocked;

    /** 变更后locked */
    @TableField("after_locked")
    private Integer afterLocked;

    /** 操作人ID，0=系统 */
    @TableField("operator_id")
    private Long operatorId;

    /** 操作角色：MEMBER、SYSTEM、ADMIN、WAREHOUSE */
    @TableField("operator_role")
    private String operatorRole;

    /** 变更原因 */
    @TableField("reason")
    private String reason;

    /** 链路追踪ID */
    @TableField("trace_id")
    private String traceId;
}
