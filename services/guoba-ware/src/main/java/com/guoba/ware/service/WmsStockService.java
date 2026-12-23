package com.guoba.ware.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.guoba.ware.entity.WmsStock;
import com.guoba.ware.mapper.WmsStockMapper;
import org.springframework.stereotype.Service;

/**
 * wms_stock 服务。
 */
@Service
public class WmsStockService extends ServiceImpl<WmsStockMapper, WmsStock> {
}
