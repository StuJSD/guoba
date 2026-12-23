package com.guoba.cart.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 购物车过期归档表，承接Redis过期hash内容供恢复（cart_item）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("cart_item")
public class CartItem extends SellerScopedEntity {

    /** 会员ID，全局唯一；游客购物车为0并配合guest_token */
    @TableField("member_id")
    private Long memberId;

    /** 游客购物车令牌，登录后合并并清空 */
    @TableField("guest_token")
    private String guestToken;

    /** SPU ID */
    @TableField("spu_id")
    private Long spuId;

    /** SKU ID */
    @TableField("sku_id")
    private Long skuId;

    /** 数量，不得超过可售库存 */
    @TableField("quantity")
    private Integer quantity;

    /** 是否勾选结算：0否，1是 */
    @TableField("checked")
    private Integer checked;

    /** 加购时价格快照，仅展示，结算必须服务端重算 */
    @TableField("price_snapshot")
    private BigDecimal priceSnapshot;

    /** 过期归档标记：0正常，1已过期归档，恢复后回灌Redis并清除 */
    @TableField("expired")
    private Integer expired;
}
