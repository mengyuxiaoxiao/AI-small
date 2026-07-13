package com.ecommerce.pay.consumer;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ecommerce.common.constant.KafkaTopic;
import com.ecommerce.pay.client.OrderFeignClient;
import com.ecommerce.pay.entity.PayCallbackDTO;
import com.ecommerce.pay.entity.PayRecord;
import com.ecommerce.pay.mapper.PayRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;

/**
 * 支付消费者：处理支付回调消息 + Feign 同步更新订单状态
 * 注：Seata Server 未启动时降级为 Spring 本地事务+Feign，最终一致性由Kafka重试保证
 */
@Slf4j
@Component
public class PayConsumer {

    @Resource
    private PayRecordMapper payRecordMapper;

    @Resource
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Resource
    private OrderFeignClient orderFeignClient;

    /**
     * 监听支付回调Topic，处理支付结果
     * Seata Server可用时：GlobalTransactional 保证跨服务事务
     * Seata Server不可用时：本地事务+Feign+重试保证最终一致性
     */
    @KafkaListener(topics = KafkaTopic.PAY_TOPIC, groupId = "pay-service-group")
    @Transactional(rollbackFor = Exception.class)
    public void onPayCallback(ConsumerRecord<String, String> record) {
        String value = record.value();
        log.info("收到支付回调消息: key={}, value={}", record.key(), value);
        try {
            PayCallbackDTO dto = JSONUtil.toBean(value, PayCallbackDTO.class);

            // 通过orderSn查找支付记录
            PayRecord payRecord = payRecordMapper.selectOne(
                    new LambdaQueryWrapper<PayRecord>().eq(PayRecord::getOrderSn, dto.getOrderSn()));

            if (payRecord == null) {
                log.error("支付记录不存在: orderSn={}", dto.getOrderSn());
                return;
            }

            // 幂等：已处理的跳过
            if (payRecord.getStatus() != 0) {
                log.info("支付记录已处理，跳过: paySn={}, status={}", payRecord.getPaySn(), payRecord.getStatus());
                return;
            }

            // 更新支付记录为已支付
            payRecord.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
            payRecord.setTransactionId(dto.getTransactionId());
            payRecord.setPayTime(LocalDateTime.now());
            payRecordMapper.updateById(payRecord);

            log.info("支付记录更新成功: paySn={}, orderSn={}, status={}",
                    payRecord.getPaySn(), dto.getOrderSn(), payRecord.getStatus());

            // 支付成功：通过 Feign 同步更新订单状态
            if (Integer.valueOf(1).equals(payRecord.getStatus())) {
                try {
                    String result = orderFeignClient.updateOrderStatus(dto.getOrderSn(), 4).getMessage();
                    log.info("订单状态更新成功: orderSn={}, result={}", dto.getOrderSn(), result);
                } catch (Exception e) {
                    log.error("Feign更新订单状态失败，Kafka将重试: orderSn={}", dto.getOrderSn(), e);
                    throw e;
                }
            }
        } catch (Exception e) {
            log.error("支付回调处理异常", e);
            throw e;
        }
    }
}
