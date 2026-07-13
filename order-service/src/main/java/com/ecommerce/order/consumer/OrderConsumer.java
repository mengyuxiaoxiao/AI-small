package com.ecommerce.order.consumer;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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

    /**
     * 监听订单Topic：消费来自常规下单和秒杀下单的订单消息
     */
    @KafkaListener(topics = KafkaTopic.ORDER_TOPIC, groupId = "order-service-group")
    public void onOrderMessage(ConsumerRecord<String, String> record) {
        String value = record.value();
        log.info("收到订单消息: key={}, value={}", record.key(), value);
        try {
            Order order = JSONUtil.toBean(value, Order.class);
            // 幂等性检查
            if (order.getId() != null) {
                Order exist = orderMapper.selectById(order.getId());
                if (exist != null) {
                    log.info("订单已存在,跳过: orderSn={}", order.getOrderSn());
                    return;
                }
            }
            // 保存订单
            orderMapper.insert(order);
            log.info("订单持久化成功: orderSn={}, orderSn={}", order.getOrderSn());
        } catch (Exception e) {
            log.error("订单持久化异常 (可能重复): {}", e.getMessage());
        }
    }

    /**
     * 监听订单状态变更Topic：支付成功后更新订单状态
     */
    @KafkaListener(topics = KafkaTopic.ORDER_STATUS_TOPIC, groupId = "order-status-group")
    public void onOrderStatusChange(ConsumerRecord<String, String> record) {
        String value = record.value();
        log.info("收到订单状态变更消息: key={}, payload={}", record.key(), value);
        try {
            JSONObject json = JSONUtil.parseObj(value);

            String orderSn = json.getStr("orderSn");
            Integer status = json.getInt("status");

            if (orderSn == null) {
                log.warn("订单状态变更消息缺少orderSn");
                return;
            }

            // 查找订单
            Order order = orderMapper.selectOne(
                    new LambdaQueryWrapper<Order>().eq(Order::getOrderSn, orderSn));

            if (order == null) {
                log.warn("订单不存在: orderSn={}", orderSn);
                return;
            }

            // 只有待支付(0)状态才能改为已支付(1)
            if (order.getStatus() == 0) {
                order.setStatus(status);
                orderMapper.updateById(order);
                log.info("订单状态更新为已支付: orderSn={}", orderSn);
            } else {
                log.info("订单状态非待支付，跳过更新: orderSn={}, currentStatus={}", orderSn, order.getStatus());
            }
        } catch (Exception e) {
            log.error("订单状态更新异常", e);
        }
    }
}
