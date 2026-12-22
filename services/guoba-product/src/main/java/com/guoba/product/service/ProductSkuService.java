package com.guoba.product.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.product.entity.ProductSku;
import com.guoba.product.mapper.ProductSkuMapper;
import org.springframework.stereotype.Service;

/**
 * product_sku 服务。
 */
@Service
public class ProductSkuService extends ServiceImpl<ProductSkuMapper, ProductSku> {
}
