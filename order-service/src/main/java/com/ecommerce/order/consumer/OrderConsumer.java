package com.ecommerce.order.consumer;

import com.ecommerce.common.constant.KafkaTopic;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.mapper.OrderMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Slf4j
@Component
public class OrderConsumer {

    @Resource
    private OrderMapper orderMapper;

    @KafkaListener(topics = KafkaTopic.ORDER_TOPIC, groupId = "order-service-group")
    public void onOrderMessage(ConsumerRecord<String, Order> record) {
        Order order = record.value();
        log.info("收到订单消息: orderSn={}, userId={}, amount={}", order.getOrderSn(), order.getUserId(), order.getTotalAmount());

        // 幂等性检查
        if (order.getId() != null) {
            Order exist = orderMapper.selectById(order.getId());
            if (exist != null) {
                log.info("订单已存在,跳过: orderSn={}", order.getOrderSn());
                return;
            }
        }

        // 如果消息中的订单未持久化，则保存
        try {
            if (order.getId() == null) {
                orderMapper.insert(order);
                log.info("订单持久化成功: orderSn={}", order.getOrderSn());
            }
        } catch (Exception e) {
            log.error("订单持久化异常 (可能重复): {}", e.getMessage());
        }
    }
}
