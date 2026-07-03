package com.ecommerce.stock.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ecommerce.stock.entity.Stock;
import com.ecommerce.stock.entity.StockLog;

public interface StockService extends IService<Stock> {
    Stock getByProductId(Long productId);
    boolean deductStock(Long productId, int quantity, String type, String orderSn);
    boolean rollbackStock(Long productId, int quantity, String type, String orderSn);
    int getAvailableStock(Long productId);
    void initStock(Long productId, String productName, int totalStock);
}
