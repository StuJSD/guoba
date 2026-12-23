package com.guoba.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * SPU属性值关联表，与SPU同销方校验（product_spu_attr_value）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("product_spu_attr_value")
public class ProductSpuAttrValue extends SellerScopedEntity {

    /** 所属SPU ID */
    @TableField("spu_id")
    private Long spuId;

    /** 属性ID */
    @TableField("attr_id")
    private Long attrId;

    /** 属性值ID，手工输入属性可为0 */
    @TableField("attr_value_id")
    private Long attrValueId;

    /** 手工输入的属性值文本 */
    @TableField("attr_value_text")
    private String attrValueText;

    /** 展示排序值 */
    @TableField("sort")
    private Integer sort;
}
