package com.guoba.order.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.order.entity.OrderStatusLog;
import com.guoba.order.mapper.OrderStatusLogMapper;
import org.springframework.stereotype.Service;

/**
 * order_status_log 服务。
 */
@Service
public class OrderStatusLogService extends ServiceImpl<OrderStatusLogMapper, OrderStatusLog> {
}
