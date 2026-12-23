package com.guoba.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 商品 SPU 表 product_spu。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("product_spu")
public class ProductSpu extends SellerScopedEntity {

    /** SPU编码，销方内唯一 */
    @TableField("spu_code")
    private String spuCode;

    /** SPU名称 */
    @TableField("spu_name")
    private String spuName;

    /** 副标题 */
    @TableField("spu_subtitle")
    private String spuSubtitle;

    /** 所属分类ID */
    @TableField("category_id")
    private Long categoryId;

    /** 品牌ID，0=未绑定 */
    @TableField("brand_id")
    private Long brandId;

    /** 主图对象存储路径 */
    @TableField("main_image")
    private String mainImage;

    /** 商品详情富文本或描述 */
    @TableField("description")
    private String description;

    /** 计量单位 */
    @TableField("unit")
    private String unit;

    /** 排序值，越大越靠前 */
    @TableField("sort")
    private Integer sort;

    /** 商品状态：1上架ON_SALE，2下架OFF_SALE */
    @TableField("status")
    private Integer status;
}
