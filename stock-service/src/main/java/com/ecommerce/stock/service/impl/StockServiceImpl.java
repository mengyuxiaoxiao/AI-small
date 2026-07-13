package com.ecommerce.stock.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ecommerce.common.constant.RedisKey;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.stock.entity.Stock;
import com.ecommerce.stock.entity.StockLog;
import com.ecommerce.stock.mapper.StockLogMapper;
import com.ecommerce.stock.mapper.StockMapper;
import com.ecommerce.stock.service.StockService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class StockServiceImpl extends ServiceImpl<StockMapper, Stock> implements StockService {

    @Resource
    private StockMapper stockMapper;

    @Resource
    private StockLogMapper stockLogMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private RedissonClient redissonClient;

    @Override
    public Stock getByProductId(Long productId) {
        return getOne(new LambdaQueryWrapper<Stock>().eq(Stock::getProductId, productId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductStock(Long productId, int quantity, String type, String orderSn) {
        // 分布式锁控制库存扣减并发
        String lockKey = "stock:lock:" + productId;
        RLock lock = redissonClient.getLock(lockKey);
        try {
            if (lock.tryLock(5, 10, TimeUnit.SECONDS)) {
                try {
                    Stock stock = getByProductId(productId);
                    if (stock == null) {
                        throw new BusinessException("商品库存不存在");
                    }
                    if (stock.getAvailableStock() < quantity) {
                        log.warn("库存不足: productId={}, available={}, need={}", productId, stock.getAvailableStock(), quantity);
                        return false;
                    }

                    // 乐观锁扣减
                    int updated = stockMapper.deductStock(productId, -quantity, stock.getVersion());
                    if (updated <= 0) {
                        log.warn("库存扣减失败(乐观锁冲突): productId={}", productId);
                        return false;
                    }

                    // 写入库存变更日志
                    StockLog logEntry = new StockLog();
                    logEntry.setProductId(productId);
                    logEntry.setChangeAmount(-quantity);
                    logEntry.setChangeType(type);
                    logEntry.setRefOrderSn(orderSn);
                    logEntry.setCreateTime(LocalDateTime.now());
                    stockLogMapper.insert(logEntry);

                    // 更新Redis库存缓存
                    String cacheKey = RedisKey.PRODUCT_STOCK + productId;
                    stringRedisTemplate.opsForValue().decrement(cacheKey, quantity);

                    log.info("库存扣减成功: productId={}, quantity={}, remain={}", productId, quantity,
                            stock.getAvailableStock() - quantity);
                    return true;
                } finally {
                    lock.unlock();
                }
            } else {
                log.warn("获取库存锁失败: productId={}", productId);
                return false;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rollbackStock(Long productId, int quantity, String type, String orderSn) {
        Stock stock = getByProductId(productId);
        if (stock == null) {
            return false;
        }
        int updated = stockMapper.deductStock(productId, quantity, stock.getVersion());
        if (updated > 0) {
            StockLog logEntry = new StockLog();
            logEntry.setProductId(productId);
            logEntry.setChangeAmount(quantity);
            logEntry.setChangeType(type);
            logEntry.setRefOrderSn(orderSn);
            logEntry.setCreateTime(LocalDateTime.now());
            stockLogMapper.insert(logEntry);

            String cacheKey = RedisKey.PRODUCT_STOCK + productId;
            stringRedisTemplate.opsForValue().increment(cacheKey, quantity);
            log.info("库存回滚成功: productId={}, quantity={}", productId, quantity);
        }
        return updated > 0;
    }

    @Override
    public int getAvailableStock(Long productId) {
        // 先查Redis缓存
        String cacheKey = RedisKey.PRODUCT_STOCK + productId;
        String cached = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return Integer.parseInt(cached);
        }
        // 查数据库并缓存
        Stock stock = getByProductId(productId);
        if (stock != null) {
            stringRedisTemplate.opsForValue().set(cacheKey, String.valueOf(stock.getAvailableStock()), 5, TimeUnit.MINUTES);
            return stock.getAvailableStock();
        }
        return 0;
    }

    @Override
    @Transactional
    public void initStock(Long productId, String productName, int totalStock) {
        Stock stock = getByProductId(productId);
        if (stock != null) {
            stock.setTotalStock(totalStock);
            stock.setAvailableStock(totalStock);
            stock.setLockedStock(0);
            updateById(stock);
        } else {
            stock = new Stock();
            stock.setProductId(productId);
            stock.setProductName(productName);
            stock.setTotalStock(totalStock);
            stock.setAvailableStock(totalStock);
            stock.setLockedStock(0);
            save(stock);
        }
        // 更新Redis
        stringRedisTemplate.opsForValue().set(RedisKey.PRODUCT_STOCK + productId, String.valueOf(totalStock));
        log.info("库存初始化完成: productId={}, stock={}", productId, totalStock);
    }
}
