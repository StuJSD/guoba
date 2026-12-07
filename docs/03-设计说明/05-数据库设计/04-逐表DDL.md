| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 05-04-逐表DDL |
| 文档类型 | 数据库设计 / DDL / 数据字典（章节） |
| 负责角色 | DBA |
| 版本 | v0.2 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：05-数据库设计；章节序号：4

## 4. 逐表 DDL

> 以下脚本按 MySQL 8.4 LTS 语法编写，可直接在空库执行。为便于 Flyway/手工初始化，统一使用 `CREATE TABLE IF NOT EXISTS`。不建物理外键；索引名在表内唯一。

> 本章按表拆分为 25 个文件（`04-01-*` ～ `04-25-*`），DDL 代码块逐字保留，未截断或改写 SQL。

| 文件 | 原章节 | 表名 | 中文 | 
| :--- | :--- | :--- | :--- | 
| [04-01-product_spu.md](./04-01-product_spu.md) | 4.1.1 | `product_spu` | 商品 SPU |
| [04-02-product_sku.md](./04-02-product_sku.md) | 4.1.2 | `product_sku` | 商品 SKU |
| [04-03-product_category.md](./04-03-product_category.md) | 4.1.3 | `product_category` | 商品分类 |
| [04-04-product_brand.md](./04-04-product_brand.md) | 4.1.4 | `product_brand` | 品牌 |
| [04-05-product_attr.md](./04-05-product_attr.md) | 4.1.5 | `product_attr` | 属性定义 |
| [04-06-product_attr_value.md](./04-06-product_attr_value.md) | 4.1.6 | `product_attr_value` | 属性值 |
| [04-07-product_spu_attr_value.md](./04-07-product_spu_attr_value.md) | 4.1.7 | `product_spu_attr_value` | SPU 属性值关联 |
| [04-08-product_sku_price_log.md](./04-08-product_sku_price_log.md) | 4.1.8 | `product_sku_price_log` | 改价日志 |
| [04-09-wms_stock.md](./04-09-wms_stock.md) | 4.2.1 | `wms_stock` | 库存主表 |
| [04-10-stock_log.md](./04-10-stock_log.md) | 4.2.2 | `stock_log` | 库存流水 |
| [04-11-cart_item.md](./04-11-cart_item.md) | 4.3.1 | `cart_item` | 购物车项 |
| [04-12-order_info.md](./04-12-order_info.md) | 4.3.2 | `order_info` | 订单主表 |
| [04-13-order_item.md](./04-13-order_item.md) | 4.3.3 | `order_item` | 订单项 |
| [04-14-order_status_log.md](./04-14-order_status_log.md) | 4.3.4 | `order_status_log` | 订单状态日志 |
| [04-15-payment_flow.md](./04-15-payment_flow.md) | 4.3.5 | `payment_flow` | 支付流水 |
| [04-16-refund_flow.md](./04-16-refund_flow.md) | 4.3.6 | `refund_flow` | 退款流水 |
| [04-17-coupon_template.md](./04-17-coupon_template.md) | 4.3.7 | `coupon_template` | 优惠券模板 |
| [04-18-coupon_instance.md](./04-18-coupon_instance.md) | 4.3.8 | `coupon_instance` | 优惠券实例 |
| [04-19-member_address.md](./04-19-member_address.md) | 4.4.1 | `member_address` | 会员收货地址 |
| [04-20-audit_log.md](./04-20-audit_log.md) | 4.4.2 | `audit_log` | 审计日志 |
| [04-21-biz_tenant.md](./04-21-biz_tenant.md) | 4.5.1 | `biz_tenant` | 租户元数据（插件豁免） |
| [04-22-biz_seller.md](./04-22-biz_seller.md) | 4.5.2 | `biz_seller` | 销方/店铺元数据 |
| [04-23-settle_detail.md](./04-23-settle_detail.md) | 4.6.1 | `settle_detail` | 分账明细（预留，一期不建） |
| [04-24-review.md](./04-24-review.md) | 4.6.2 | `review` | 评价（预留，一期不建） |
| [04-25-sys_config.md](./04-25-sys_config.md) | 4.7 | `sys_config` | 系统配置（插件豁免） |
---
