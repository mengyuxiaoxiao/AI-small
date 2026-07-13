package com.ecommerce.pay.client;

import com.ecommerce.common.entity.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 调用 order-service 更新订单状态（在 Seata 全局事务内）
 */
@FeignClient(name = "order-service", url = "http://localhost:8084")
public interface OrderFeignClient {

    @PostMapping("/api/order/updateStatus/{orderSn}/{status}")
    Result<String> updateOrderStatus(@PathVariable("orderSn") String orderSn,
                                     @PathVariable("status") Integer status);
}
