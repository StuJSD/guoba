package com.guoba.cart.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.guoba.cart.entity.CartItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * cart_item Mapper。
 */
@Mapper
public interface CartItemMapper extends BaseMapper<CartItem> {
}
