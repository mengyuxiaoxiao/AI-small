package com.ecommerce.pay.consumer;

import cn.hutool.json.JSONUtil;
import com.ecommerce.common.constant.KafkaTopic;
import com.ecommerce.pay.entity.PayCallbackDTO;
import com.ecommerce.pay.service.PayService;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Slf4j
@Component
public class PayConsumer {

    @Resource
    private PayService payService;

    /**
     * 监听支付回调Topic
     */
    @KafkaListener(topics = KafkaTopic.PAY_TOPIC, groupId = "pay-service-group")
    public void onPayCallback(ConsumerRecord<String, String> record) {
        log.info("收到支付回调消息: key={}, value={}", record.key(), record.value());
        try {
            PayCallbackDTO dto = JSONUtil.toBean(record.value(), PayCallbackDTO.class);
            payService.handlePayCallback(dto.getPaySn(), dto.getStatus(), dto.getTransactionId());
        } catch (Exception e) {
            log.error("支付回调处理异常", e);
        }
    }
}
