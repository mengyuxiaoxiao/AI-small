package com.ecommerce.seckill.consumer;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ecommerce.common.constant.KafkaTopic;
import com.ecommerce.common.constant.RedisKey;
import com.ecommerce.seckill.client.StockFeignClient;
import com.ecommerce.seckill.entity.SeckillMessage;
import com.ecommerce.seckill.entity.SeckillOrder;
import com.ecommerce.seckill.entity.SeckillProduct;
import com.ecommerce.seckill.mapper.SeckillOrderMapper;
import com.ecommerce.seckill.mapper.SeckillProductMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class SeckillConsumer {

    @Resource
    private SeckillProductMapper seckillProductMapper;

    @Resource
    private SeckillOrderMapper seckillOrderMapper;

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Resource
    private StockFeignClient stockFeignClient;

    @KafkaListener(topics = KafkaTopic.SECKILL_TOPIC, groupId = "seckill-service-group",
            concurrency = "5", containerFactory = "kafkaListenerContainerFactory")
    @Transactional(rollbackFor = Exception.class)
    public void onSeckillMessage(ConsumerRecord<String, String> record) {
        String value = record.value();
        SeckillMessage msg = JSONUtil.toBean(value, SeckillMessage.class);
        log.info("收到秒杀消息: userId={}, productId={}", msg.getUserId(), msg.getSeckillProductId());

        // 分布式锁防止并发重复创建订单
        String lockKey = "seckill:order:lock:" + msg.getUserId() + ":" + msg.getSeckillProductId();
        RLock lock = redissonClient.getLock(lockKey);
        try {
            if (lock.tryLock(10, 30, TimeUnit.SECONDS)) {
                try {
                    // 幂等性校验：检查是否已创建订单
                    Long existCount = seckillOrderMapper.selectCount(
                            new LambdaQueryWrapper<SeckillOrder>()
                                    .eq(SeckillOrder::getUserId, msg.getUserId())
                                    .eq(SeckillOrder::getSeckillProductId, msg.getSeckillProductId()));
                    if (existCount > 0) {
                        log.warn("订单已存在,幂等返回: userId={}, productId={}", msg.getUserId(), msg.getSeckillProductId());
                        return;
                    }

                    // 查询秒杀商品信息
                    SeckillProduct seckillProduct = seckillProductMapper.selectById(msg.getSeckillProductId());
                    if (seckillProduct == null) {
                        log.error("秒杀商品不存在: {}", msg.getSeckillProductId());
                        rollbackRedisStock(msg.getSeckillProductId());
                        return;
                    }

                    // 扣减数据库库存（Seata 管理 undo_log，失败自动回滚）
                    int updated = seckillProductMapper.update(null,
                            new UpdateWrapper<SeckillProduct>()
                                    .eq("id", seckillProduct.getId())
                                    .gt("stock", 0)
                                    .setSql("stock = stock - 1"));
                    if (updated <= 0) {
                        log.warn("数据库库存扣减失败,可能已售罄: productId={}", seckillProduct.getId());
                        rollbackRedisStock(msg.getSeckillProductId());
                        return;
                    }

                    // 创建秒杀订单
                    SeckillOrder order = new SeckillOrder();
                    order.setUserId(msg.getUserId());
                    order.setSeckillProductId(msg.getSeckillProductId());
                    order.setProductId(seckillProduct.getProductId());
                    order.setProductName(seckillProduct.getProductName());
                    order.setSeckillPrice(seckillProduct.getSeckillPrice());
                    order.setQuantity(msg.getQuantity());
                    order.setStatus(0);
                    order.setOrderSn(generateOrderSn());
                    seckillOrderMapper.insert(order);

                    log.info("秒杀订单创建成功: orderSn={}, userId={}", order.getOrderSn(), msg.getUserId());

                    // 通过 Feign 同步调用 stock-service 扣减库存（Seata 全局事务内）
                    try {
                        stockFeignClient.deductStock(seckillProduct.getProductId(), 1, "seckill", order.getOrderSn());
                        log.info("全局库存扣减成功: productId={}", seckillProduct.getProductId());
                    } catch (Exception e) {
                        log.error("全局库存扣减失败，Seata将回滚: productId={}", seckillProduct.getProductId(), e);
                        rollbackRedisStock(msg.getSeckillProductId());
                        throw new RuntimeException("库存扣减失败，事务回滚", e);
                    }

                    // 发送订单创建事件到订单Topic（JSON字符串）
                    kafkaTemplate.send(KafkaTopic.ORDER_TOPIC, order.getOrderSn(), JSONUtil.toJsonStr(order));
                } finally {
                    lock.unlock();
                }
            } else {
                log.warn("获取分布式锁失败: lockKey={}", lockKey);
                rollbackRedisStock(msg.getSeckillProductId());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("获取锁被中断", e);
            rollbackRedisStock(msg.getSeckillProductId());
        } catch (Exception e) {
            log.error("秒杀订单创建异常", e);
            rollbackRedisStock(msg.getSeckillProductId());
            throw e;
        }
    }

    /**
     * 回滚Redis秒杀库存
     */
    private void rollbackRedisStock(Long seckillProductId) {
        try {
            String stockKey = RedisKey.SECKILL_STOCK + seckillProductId;
            stringRedisTemplate.opsForValue().increment(stockKey, 1);
            log.info("Redis秒杀库存已回滚: productId={}", seckillProductId);
        } catch (Exception e) {
            log.error("Redis库存回滚失败: productId={}", seckillProductId, e);
        }
    }

    private String generateOrderSn() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%06d", new Random().nextInt(1000000));
    }
}
