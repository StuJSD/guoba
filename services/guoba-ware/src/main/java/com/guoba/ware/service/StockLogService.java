package com.guoba.ware.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.ware.entity.StockLog;
import com.guoba.ware.mapper.StockLogMapper;
import org.springframework.stereotype.Service;

/**
 * stock_log 服务。
 */
@Service
public class StockLogService extends ServiceImpl<StockLogMapper, StockLog> {
}
