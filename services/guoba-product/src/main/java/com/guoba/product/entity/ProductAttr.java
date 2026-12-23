package com.guoba.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 商品属性定义表（product_attr）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("product_attr")
public class ProductAttr extends SellerScopedEntity {

    /** 属性编码，销方内唯一 */
    @TableField("attr_code")
    private String attrCode;

    /** 属性名称 */
    @TableField("attr_name")
    private String attrName;

    /** 属性分组ID，0=未分组 */
    @TableField("attr_group_id")
    private Long attrGroupId;

    /** 属性类型：1销售属性，2参数属性；同表区分 */
    @TableField("attr_type")
    private Integer attrType;

    /** 录入方式：1手工输入，2列表选择 */
    @TableField("input_type")
    private Integer inputType;

    /** 是否必填：0否，1是 */
    @TableField("is_required")
    private Integer isRequired;

    /** 排序值 */
    @TableField("sort")
    private Integer sort;

    /** 备注 */
    @TableField("remark")
    private String remark;
}
