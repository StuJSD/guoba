package com.guoba.order.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.order.entity.OrderInfo;
import com.guoba.order.mapper.OrderInfoMapper;
import org.springframework.stereotype.Service;

/**
 * order_info 服务。
 */
@Service
public class OrderInfoService extends ServiceImpl<OrderInfoMapper, OrderInfo> {
}
