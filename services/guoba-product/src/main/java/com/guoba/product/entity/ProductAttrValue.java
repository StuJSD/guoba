package com.guoba.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 商品属性值表（product_attr_value）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("product_attr_value")
public class ProductAttrValue extends SellerScopedEntity {

    /** 所属属性ID */
    @TableField("attr_id")
    private Long attrId;

    /** 属性值编码，销方内唯一 */
    @TableField("attr_value_code")
    private String attrValueCode;

    /** 属性值名称，如原味、150g */
    @TableField("attr_value_name")
    private String attrValueName;

    /** 排序值 */
    @TableField("sort")
    private Integer sort;

    /** 备注 */
    @TableField("remark")
    private String remark;
}
