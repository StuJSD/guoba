package com.guoba.ware.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import guoba.common.entity.SellerScopedEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 库存主表，多店多仓路由依据（wms_stock）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("wms_stock")
public class WmsStock extends SellerScopedEntity {

    /** SKU ID */
    @TableField("sku_id")
    private Long skuId;

    /** 仓库ID，一期仅平台仓1 */
    @TableField("warehouse_id")
    private Long warehouseId;

    /** 实物可用总量，支付真实扣减减少、退款回补增加 */
    @TableField("stock_total")
    private Integer stockTotal;

    /** 被待付款或退款中订单预占数量 */
    @TableField("locked")
    private Integer locked;

    /** 可售库存=stock_total-locked，必须大于等于0；由服务保持一致 */
    @TableField("available")
    private Integer available;

    /** 预警阈值，0=不预警 */
    @TableField("warning_stock")
    private Integer warningStock;

    /** 库存行状态：1启用，2停用 */
    @TableField("status")
    private Integer status;
}
