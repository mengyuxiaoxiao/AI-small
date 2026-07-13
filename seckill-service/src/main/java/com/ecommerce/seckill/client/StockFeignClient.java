package com.ecommerce.seckill.client;

import com.ecommerce.common.entity.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 调用 stock-service 同步扣减库存（在 Seata 全局事务内）
 */
@FeignClient(name = "stock-service", url = "http://localhost:8086")
public interface StockFeignClient {

    @PostMapping("/api/stock/deduct")
    Result<String> deductStock(@RequestParam("productId") Long productId,
                               @RequestParam("quantity") int quantity,
                               @RequestParam("type") String type,
                               @RequestParam("orderSn") String orderSn);
}
