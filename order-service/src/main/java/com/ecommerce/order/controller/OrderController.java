package com.ecommerce.order.controller;

import com.ecommerce.common.annotation.RateLimiter;
import com.ecommerce.common.entity.Result;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderCreateDTO;
import com.ecommerce.order.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/order")
public class OrderController {

    @Resource
    private OrderService orderService;

    /**
     * 创建订单 - 高并发写接口
     */
    @PostMapping("/create")
    @RateLimiter(key = "order-create", limit = 2000, timeout = 1)
    public Result<Order> createOrder(@RequestBody OrderCreateDTO dto) {
        Order order = new Order();
        BeanUtils.copyProperties(dto, order);
        return Result.success(orderService.createOrder(order));
    }

    /**
     * 查询订单详情
     */
    @GetMapping("/{orderSn}")
    public Result<Order> detail(@PathVariable String orderSn) {
        Order order = orderService.getByOrderSn(orderSn);
        if (order == null) {
            return Result.error(404, "订单不存在");
        }
        return Result.success(order);
    }

    /**
     * 查询用户订单列表
     */
    @GetMapping("/user/{userId}")
    public Result<List<Order>> userOrders(@PathVariable Long userId,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return Result.success(orderService.listByUserId(userId, page, size));
    }

    /**
     * 取消订单
     */
    @PostMapping("/cancel/{orderSn}")
    public Result<String> cancelOrder(@PathVariable String orderSn) {
        orderService.cancelOrder(orderSn);
        return Result.success("订单已取消");
    }

    /**
     * 更新订单状态 - Feign远程调用接口（参与Seata全局事务）
     */
    @PostMapping("/updateStatus/{orderSn}/{status}")
    public Result<String> updateOrderStatus(@PathVariable String orderSn,
                                            @PathVariable Integer status) {
        boolean success = orderService.updateStatus(orderSn, status);
        if (success) {
            return Result.success("订单状态已更新");
        } else {
            return Result.error("订单状态更新失败");
        }
    }
}
