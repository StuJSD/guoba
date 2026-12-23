package com.guoba.cart.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.cart.entity.CartItem;
import com.guoba.cart.mapper.CartItemMapper;
import org.springframework.stereotype.Service;

/**
 * cart_item 服务。
 */
@Service
public class CartItemService extends ServiceImpl<CartItemMapper, CartItem> {
}
