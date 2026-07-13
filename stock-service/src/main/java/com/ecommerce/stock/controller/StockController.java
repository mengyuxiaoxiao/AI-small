package com.ecommerce.stock.controller;

import com.ecommerce.common.entity.Result;
import com.ecommerce.stock.entity.Stock;
import com.ecommerce.stock.service.StockService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/stock")
public class StockController {

    @Resource
    private StockService stockService;

    /**
     * 查询库存
     */
    @GetMapping("/{productId}")
    public Result<Map<String, Object>> queryStock(@PathVariable Long productId) {
        int available = stockService.getAvailableStock(productId);
        Stock stock = stockService.getByProductId(productId);
        Map<String, Object> result = new HashMap<>();
        result.put("productId", productId);
        result.put("availableStock", available);
        result.put("totalStock", stock != null ? stock.getTotalStock() : 0);
        result.put("lockedStock", stock != null ? stock.getLockedStock() : 0);
        return Result.success(result);
    }

    /**
     * 初始化库存（管理接口）
     */
    @PostMapping("/init")
    public Result<String> initStock(@RequestParam Long productId,
                                     @RequestParam String productName,
                                     @RequestParam int totalStock) {
        stockService.initStock(productId, productName, totalStock);
        return Result.success("库存初始化完成");
    }

    /**
     * 扣减库存 - Feign远程调用接口（参与Seata全局事务）
     */
    @PostMapping("/deduct")
    public Result<String> deductStock(@RequestParam Long productId,
                                      @RequestParam int quantity,
                                      @RequestParam String type,
                                      @RequestParam String orderSn) {
        boolean success = stockService.deductStock(productId, quantity, type, orderSn);
        if (success) {
            return Result.success("库存扣减成功");
        } else {
            return Result.error("库存扣减失败");
        }
    }
}
