package com.guoba.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 品牌表（product_brand）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("product_brand")
public class ProductBrand extends SellerScopedEntity {

    /** 品牌编码，销方内唯一 */
    @TableField("brand_code")
    private String brandCode;

    /** 品牌名称 */
    @TableField("brand_name")
    private String brandName;

    /** 品牌LOGO路径 */
    @TableField("logo_url")
    private String logoUrl;

    /** 品牌描述 */
    @TableField("description")
    private String description;

    /** 排序值 */
    @TableField("sort")
    private Integer sort;

    /** 是否前台展示：0否，1是 */
    @TableField("is_show")
    private Integer isShow;
}
