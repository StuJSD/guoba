package com.guoba.order.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.order.entity.OrderItem;
import com.guoba.order.mapper.OrderItemMapper;
import org.springframework.stereotype.Service;

/**
 * order_item 服务。
 */
@Service
public class OrderItemService extends ServiceImpl<OrderItemMapper, OrderItem> {
}
