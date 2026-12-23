package com.guoba.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * SKU改价审计日志，只追加不修改（product_sku_price_log）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("product_sku_price_log")
public class ProductSkuPriceLog extends SellerScopedEntity {

    /** SKU ID */
    @TableField("sku_id")
    private Long skuId;

    /** 改价业务单号，销方内唯一，用于幂等 */
    @TableField("change_no")
    private String changeNo;

    /** 变更前销售价 */
    @TableField("old_sale_price")
    private BigDecimal oldSalePrice;

    /** 变更后销售价 */
    @TableField("new_sale_price")
    private BigDecimal newSalePrice;

    /** 变更前会员价 */
    @TableField("old_member_price")
    private BigDecimal oldMemberPrice;

    /** 变更后会员价 */
    @TableField("new_member_price")
    private BigDecimal newMemberPrice;

    /** 变更类型：1后台改价，2会员价调整，3系统初始化 */
    @TableField("change_type")
    private Integer changeType;

    /** 操作人ID，0=系统 */
    @TableField("operator_id")
    private Long operatorId;

    /** 变更原因 */
    @TableField("reason")
    private String reason;

    /** 链路追踪ID */
    @TableField("trace_id")
    private String traceId;
}
