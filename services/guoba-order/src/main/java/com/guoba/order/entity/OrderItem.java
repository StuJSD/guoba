package com.guoba.order.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 订单项表，价格快照不随后续改价变化（order_item）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("order_item")
public class OrderItem extends SellerScopedEntity {

    /** 订单ID；C2C子单ID */
    @TableField("order_id")
    private Long orderId;

    /** 订单行号，从1开始，幂等键组成部分 */
    @TableField("line_no")
    private Integer lineNo;

    /** SPU ID */
    @TableField("spu_id")
    private Long spuId;

    /** SKU ID */
    @TableField("sku_id")
    private Long skuId;

    /** SKU名称快照 */
    @TableField("sku_name")
    private String skuName;

    /** 规格摘要快照 */
    @TableField("sku_attrs")
    private String skuAttrs;

    /** SKU图片快照 */
    @TableField("image_url")
    private String imageUrl;

    /** 购买数量 */
    @TableField("quantity")
    private Integer quantity;

    /** 提交时刻销售价快照 */
    @TableField("sale_price")
    private BigDecimal salePrice;

    /** 提交时刻会员价快照 */
    @TableField("member_price")
    private BigDecimal memberPrice;

    /** 价格类型：1销售价，2会员价 */
    @TableField("price_type")
    private Integer priceType;

    /** 行会员优惠分摊 */
    @TableField("member_discount_amount")
    private BigDecimal memberDiscountAmount;

    /** 行券抵扣分摊 */
    @TableField("coupon_discount_amount")
    private BigDecimal couponDiscountAmount;

    /** 行运费分摊 */
    @TableField("freight_amount")
    private BigDecimal freightAmount;

    /** 行应付快照 */
    @TableField("pay_amount")
    private BigDecimal payAmount;
}
