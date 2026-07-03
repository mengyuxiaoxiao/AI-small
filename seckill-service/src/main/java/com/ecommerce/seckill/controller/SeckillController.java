package com.ecommerce.seckill.controller;

import com.ecommerce.common.annotation.RateLimiter;
import com.ecommerce.common.entity.Result;
import com.ecommerce.seckill.entity.SeckillProduct;
import com.ecommerce.seckill.service.SeckillService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/seckill")
public class SeckillController {

    @Resource
    private SeckillService seckillService;

    /**
     * 查询进行中的秒杀商品列表
     */
    @GetMapping("/products")
    public Result<List<SeckillProduct>> activeProducts() {
        return Result.success(seckillService.getActiveSeckillProducts());
    }

    /**
     * 执行秒杀 - 核心高并发接口
     * 使用Redisson分布式锁 + Redis Lua脚本库存预扣 + Kafka异步下单
     */
    @PostMapping("/execute")
    @RateLimiter(key = "seckill-execute", limit = 5000, timeout = 1)
    public Result<String> executeSeckill(@RequestHeader("X-User-Id") Long userId,
                                          @RequestParam Long seckillProductId) {
        String requestId = UUID.randomUUID().toString();
        log.info("秒杀请求: userId={}, productId={}, requestId={}", userId, seckillProductId, requestId);
        String result = seckillService.doSeckill(userId, seckillProductId, requestId);
        return Result.success(result);
    }

    /**
     * 预加载秒杀库存到Redis（管理接口）
     */
    @PostMapping("/preload-stock")
    public Result<String> preloadStock() {
        seckillService.preloadSeckillStock();
        return Result.success("秒杀库存预加载完成");
    }
}
