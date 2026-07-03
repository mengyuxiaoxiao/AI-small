package com.ecommerce.seckill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ecommerce.common.constant.KafkaTopic;
import com.ecommerce.common.constant.RedisKey;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.seckill.entity.SeckillMessage;
import com.ecommerce.seckill.entity.SeckillProduct;
import com.ecommerce.seckill.mapper.SeckillProductMapper;
import com.ecommerce.seckill.service.SeckillService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class SeckillServiceImpl extends ServiceImpl<SeckillProductMapper, SeckillProduct> implements SeckillService {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    public List<SeckillProduct> getActiveSeckillProducts() {
        LocalDateTime now = LocalDateTime.now();
        return list(new LambdaQueryWrapper<SeckillProduct>()
                .le(SeckillProduct::getStartTime, now)
                .ge(SeckillProduct::getEndTime, now)
                .eq(SeckillProduct::getStatus, 1));
    }

    @Override
    public String doSeckill(Long userId, Long seckillProductId, String requestId) {
        // 1. 重复下单校验（Redis Set NX去重）
        String repeatKey = RedisKey.SECKILL_ORDER_REPEAT + userId + ":" + seckillProductId;
        Boolean setSuccess = stringRedisTemplate.opsForValue()
                .setIfAbsent(repeatKey, "1", 60, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(setSuccess)) {
            log.warn("重复秒杀请求: userId={}, productId={}", userId, seckillProductId);
            throw new BusinessException(400, "请勿重复提交秒杀请求");
        }

        // 2. Redis预扣库存（使用 Redisson AtomicLong 原子扣减）
        String stockKey = RedisKey.SECKILL_STOCK + seckillProductId;
        org.redisson.api.RAtomicLong atomicStock = redissonClient.getAtomicLong(stockKey);
        long remainingStock = atomicStock.decrementAndGet();

        if (remainingStock < 0) {
            // 库存不足，恢复并返回
            atomicStock.incrementAndGet();
            stringRedisTemplate.delete(repeatKey);
            log.warn("库存不足: userId={}, productId={}, remaining={}", userId, seckillProductId, remainingStock);
            throw new BusinessException(400, "秒杀商品已售罄");
        }

        log.info("秒杀预扣库存成功: userId={}, productId={}, remaining={}", userId, seckillProductId, remainingStock);

        // 3. 发送Kafka异步下单消息
        SeckillMessage message = new SeckillMessage();
        message.setUserId(userId);
        message.setSeckillProductId(seckillProductId);
        message.setQuantity(1);
        message.setMessageId(UUID.randomUUID().toString());
        message.setTimestamp(System.currentTimeMillis());

        try {
            kafkaTemplate.send(KafkaTopic.SECKILL_TOPIC, String.valueOf(userId), message).get(5, TimeUnit.SECONDS);
            log.info("秒杀消息已发送: userId={}, productId={}", userId, seckillProductId);
            return "秒杀请求已接收，请等待结果";
        } catch (Exception e) {
            // 发送失败，回滚库存
            stringRedisTemplate.opsForValue().increment(stockKey, 1);
            stringRedisTemplate.delete(repeatKey);
            log.error("秒杀消息发送失败，已回滚库存", e);
            throw new BusinessException(500, "系统繁忙，请稍后重试");
        }
    }

    @Override
    public void preloadSeckillStock() {
        List<SeckillProduct> activeProducts = getActiveSeckillProducts();
        for (SeckillProduct product : activeProducts) {
            String stockKey = RedisKey.SECKILL_STOCK + product.getId();
            stringRedisTemplate.opsForValue().set(stockKey, String.valueOf(product.getStock()), 24, TimeUnit.HOURS);
            log.info("秒杀库存预加载: productId={}, stock={}", product.getId(), product.getStock());
        }
    }
}
