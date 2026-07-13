package com.ecommerce.seckill.service.impl;

import cn.hutool.json.JSONUtil;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class SeckillServiceImpl extends ServiceImpl<SeckillProductMapper, SeckillProduct> implements SeckillService {

    /** 本地内存缓存 — 防重复秒杀（兜底），避免Redis超时绕过幂等检查 */
    private static final ConcurrentHashMap<String, Long> localRepeatCache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 30_000L; // 30秒自动过期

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
        // 1. 重复下单校验（本地缓存 + Redis双防刷）
        String repeatKey = RedisKey.SECKILL_ORDER_REPEAT + userId + ":" + seckillProductId;

        // 本地缓存快速拦截（纳秒级，不受Redis超时影响）
        Long cachedTime = localRepeatCache.get(repeatKey);
        if (cachedTime != null && (System.currentTimeMillis() - cachedTime) < CACHE_TTL_MS) {
            log.warn("本地缓存拦截重复秒杀: userId={}, productId={}", userId, seckillProductId);
            throw new BusinessException(400, "请勿重复提交秒杀请求");
        }

        Boolean setSuccess = stringRedisTemplate.opsForValue()
                .setIfAbsent(repeatKey, "1", 60, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(setSuccess)) {
            log.warn("Redis拦截重复秒杀: userId={}, productId={}", userId, seckillProductId);
            throw new BusinessException(400, "请勿重复提交秒杀请求");
        }

        // 写入本地缓存
        localRepeatCache.put(repeatKey, System.currentTimeMillis());

        // 2. Redis预扣库存（使用 Redisson AtomicLong 原子扣减）
        String stockKey = RedisKey.SECKILL_STOCK + seckillProductId;
        org.redisson.api.RAtomicLong atomicStock = redissonClient.getAtomicLong(stockKey);
        long remainingStock = atomicStock.decrementAndGet();

        if (remainingStock < 0) {
            // 库存不足，恢复并返回
            atomicStock.incrementAndGet();
            // 清除重复标记，让用户下次可以重试（售罄时可选择不清除）
            stringRedisTemplate.delete(repeatKey);
            localRepeatCache.remove(repeatKey);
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
            kafkaTemplate.send(KafkaTopic.SECKILL_TOPIC, String.valueOf(userId), JSONUtil.toJsonStr(message)).get(5, TimeUnit.SECONDS);
            log.info("秒杀消息已发送: userId={}, productId={}", userId, seckillProductId);
            return "秒杀请求已接收，请等待结果";
        } catch (Exception e) {
            // 发送失败，回滚库存
            stringRedisTemplate.opsForValue().increment(stockKey, 1);
            stringRedisTemplate.delete(repeatKey);
            localRepeatCache.remove(repeatKey);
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
