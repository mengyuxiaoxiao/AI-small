package com.ecommerce.order.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ecommerce.common.constant.KafkaTopic;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.mapper.OrderMapper;
import com.ecommerce.order.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;

@Slf4j
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    @Resource
    private KafkaTemplate<String, Object> kafkaTemplate;

    private String generateOrderSn() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + String.format("%04d", new Random().nextInt(10000));
    }

    @Override
    public Order createOrder(Order order) {
        if (order.getOrderSn() == null || order.getOrderSn().isEmpty()) {
            order.setOrderSn(generateOrderSn());
        }
        order.setStatus(0); // 待支付
        save(order);

        // 发送订单创建事件（JSON字符串避免跨服务类型问题）
        kafkaTemplate.send(KafkaTopic.ORDER_TOPIC, order.getOrderSn(), JSONUtil.toJsonStr(order));
        log.info("订单创建并发送消息: orderSn={}", order.getOrderSn());

        // 发送库存扣减事件
        String stockMsg = "{\"productId\":" + order.getProductId() + ",\"change\":-" + order.getQuantity()
                + ",\"type\":\"order\",\"orderSn\":\"" + order.getOrderSn() + "\"}";
        kafkaTemplate.send(KafkaTopic.STOCK_TOPIC, String.valueOf(order.getProductId()), stockMsg);

        return order;
    }

    @Override
    public Order getByOrderSn(String orderSn) {
        return getOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderSn, orderSn));
    }

    @Override
    public List<Order> listByUserId(Long userId, int page, int size) {
        Page<Order> p = new Page<>(page, size);
        Page<Order> result = page(p, new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .orderByDesc(Order::getCreateTime));
        return result.getRecords();
    }

    @Override
    public boolean cancelOrder(String orderSn) {
        Order order = getByOrderSn(orderSn);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (order.getStatus() != 0) {
            throw new BusinessException("仅待支付订单可取消");
        }
        order.setStatus(4);
        boolean updated = updateById(order);
        if (updated) {
            // 发送库存回滚事件
            kafkaTemplate.send(KafkaTopic.STOCK_TOPIC, String.valueOf(order.getProductId()),
                    "{\"productId\":" + order.getProductId() + ",\"change\":" + order.getQuantity()
                            + ",\"type\":\"cancel\",\"orderSn\":\"" + orderSn + "\"}");
        }
        return updated;
    }

    @Override
    public boolean updateStatus(String orderSn, Integer status) {
        Order order = getByOrderSn(orderSn);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        order.setStatus(status);
        return updateById(order);
    }
}
