package com.ecommerce.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ecommerce.pay.entity.PayRecord;

public interface PayService extends IService<PayRecord> {
    PayRecord createPay(String orderSn, Long userId, java.math.BigDecimal amount);
    void handlePayCallback(String paySn, Integer status, String transactionId);
    PayRecord getByOrderSn(String orderSn);
}
