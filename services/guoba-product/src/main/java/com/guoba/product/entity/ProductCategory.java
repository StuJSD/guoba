package com.guoba.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 商品分类表，平台公共分类与商户自定义分类共存（product_category）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("product_category")
public class ProductCategory extends SellerScopedEntity {

    /** 分类编码，销方内唯一 */
    @TableField("category_code")
    private String categoryCode;

    /** 分类名称 */
    @TableField("category_name")
    private String categoryName;

    /** 父分类ID，0=一级分类 */
    @TableField("parent_id")
    private Long parentId;

    /** 分类层级：1一级，2二级 */
    @TableField("category_level")
    private Integer categoryLevel;

    /** 同级排序值 */
    @TableField("sort")
    private Integer sort;

    /** 分类图标路径 */
    @TableField("icon_url")
    private String iconUrl;

    /** 是否前台展示：0否，1是 */
    @TableField("is_show")
    private Integer isShow;

    /** 备注 */
    @TableField("remark")
    private String remark;
}
