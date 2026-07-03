package com.ecommerce.order.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ecommerce.order.entity.Order;

import java.util.List;

public interface OrderService extends IService<Order> {
    Order createOrder(Order order);
    Order getByOrderSn(String orderSn);
    List<Order> listByUserId(Long userId, int page, int size);
    boolean cancelOrder(String orderSn);
    boolean updateStatus(String orderSn, Integer status);
}
