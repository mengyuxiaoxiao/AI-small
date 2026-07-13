package com.ecommerce.stock.schedule;

import com.ecommerce.common.constant.RedisKey;
import com.ecommerce.stock.entity.Stock;
import com.ecommerce.stock.service.StockService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 定时将DB库存同步到Redis缓存，保证一致性
 */
@Slf4j
@Component
public class StockSyncScheduler {

    @Resource
    private StockService stockService;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 每5分钟同步一次库存到Redis
     */
    @Scheduled(fixedDelay = 300000)
    public void syncStockToRedis() {
        try {
            List<Stock> stockList = stockService.list();
            for (Stock stock : stockList) {
                String key = RedisKey.PRODUCT_STOCK + stock.getProductId();
                stringRedisTemplate.opsForValue().set(key, String.valueOf(stock.getAvailableStock()), 10, TimeUnit.MINUTES);
            }
            log.debug("库存同步完成，共{}条", stockList.size());
        } catch (Exception e) {
            log.error("库存同步异常", e);
        }
    }
}
