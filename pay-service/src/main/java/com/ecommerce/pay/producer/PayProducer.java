package com.ecommerce.pay.producer;

import com.ecommerce.common.constant.KafkaTopic;
import com.ecommerce.pay.entity.PayRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Slf4j
@Component
public class PayProducer {

    @Resource
    private KafkaTemplate<String, Object> kafkaTemplate;

    public void sendPayEvent(PayRecord record) {
        kafkaTemplate.send(KafkaTopic.PAY_TOPIC, record.getOrderSn(), record)
                .addCallback(
                        result -> log.info("支付事件发送成功: orderSn={}", record.getOrderSn()),
                        ex -> log.error("支付事件发送失败: orderSn={}", record.getOrderSn(), ex));
    }
}
