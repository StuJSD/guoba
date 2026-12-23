package com.guoba.product.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.product.entity.ProductCategory;
import com.guoba.product.mapper.ProductCategoryMapper;
import org.springframework.stereotype.Service;

/**
 * product_category 服务。
 */
@Service
public class ProductCategoryService extends ServiceImpl<ProductCategoryMapper, ProductCategory> {
}
