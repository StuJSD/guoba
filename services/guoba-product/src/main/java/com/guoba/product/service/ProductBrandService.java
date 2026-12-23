package com.guoba.product.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.product.entity.ProductBrand;
import com.guoba.product.mapper.ProductBrandMapper;
import org.springframework.stereotype.Service;

/**
 * product_brand 服务。
 */
@Service
public class ProductBrandService extends ServiceImpl<ProductBrandMapper, ProductBrand> {
}
