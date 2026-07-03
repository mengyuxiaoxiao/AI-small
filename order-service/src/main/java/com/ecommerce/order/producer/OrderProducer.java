package com.ecommerce.order.producer;

import com.ecommerce.common.constant.KafkaTopic;
import com.ecommerce.order.entity.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import org.springframework.util.concurrent.ListenableFutureCallback;

import javax.annotation.Resource;

@Slf4j
@Component
public class OrderProducer {

    @Resource
    private KafkaTemplate<String, Object> kafkaTemplate;

    public void sendOrderMessage(Order order) {
        kafkaTemplate.send(KafkaTopic.ORDER_TOPIC, order.getOrderSn(), order)
                .addCallback(new ListenableFutureCallback<SendResult<String, Object>>() {
                    @Override
                    public void onSuccess(SendResult<String, Object> result) {
                        log.info("订单消息发送成功: orderSn={}, offset={}",
                                order.getOrderSn(), result.getRecordMetadata().offset());
                    }

                    @Override
                    public void onFailure(Throwable ex) {
                        log.error("订单消息发送失败: orderSn={}", order.getOrderSn(), ex);
                    }
                });
    }
}
