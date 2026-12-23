package com.guoba.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 商品SKU表，价格与库存最小单位（product_sku）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("product_sku")
public class ProductSku extends SellerScopedEntity {

    /** 所属SPU ID */
    @TableField("spu_id")
    private Long spuId;

    /** SKU编码，销方内唯一 */
    @TableField("sku_code")
    private String skuCode;

    /** SKU名称 */
    @TableField("sku_name")
    private String skuName;

    /** 规格摘要，如原味/150g */
    @TableField("sku_attrs")
    private String skuAttrs;

    /** 规格属性JSON，键为attr_id，值为attr_value_id或文本 */
    @TableField("spec_json")
    private String specJson;

    /** 条码，一期可空串 */
    @TableField("barcode")
    private String barcode;

    /** 销售价，上架前必须大于0，改价写product_sku_price_log */
    @TableField("sale_price")
    private BigDecimal salePrice;

    /** 会员价，NULL表示不设置；优先级高于销售价 */
    @TableField("member_price")
    private BigDecimal memberPrice;

    /** 市场参考价，仅展示 */
    @TableField("market_price")
    private BigDecimal marketPrice;

    /** SKU图片对象存储路径 */
    @TableField("image_url")
    private String imageUrl;

    /** 重量（克），一期运费不按重量计算 */
    @TableField("weight_gram")
    private Integer weightGram;

    /** SKU状态：1上架ON_SALE，2下架OFF_SALE；新增默认下架 */
    @TableField("status")
    private Integer status;
}
