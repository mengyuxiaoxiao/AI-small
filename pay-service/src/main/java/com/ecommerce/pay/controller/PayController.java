package com.ecommerce.pay.controller;

import com.ecommerce.common.annotation.RateLimiter;
import com.ecommerce.common.entity.Result;
import com.ecommerce.pay.entity.PayCallbackDTO;
import com.ecommerce.pay.entity.PayRecord;
import com.ecommerce.pay.service.PayService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.math.BigDecimal;

import static com.ecommerce.common.constant.KafkaTopic.PAY_TOPIC;

@Slf4j
@RestController
@RequestMapping("/api/pay")
public class PayController {

    @Resource
    private PayService payService;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    /**
     * 创建支付
     */
    @PostMapping("/create")
    public Result<PayRecord> createPay(@RequestParam String orderSn,
                                        @RequestParam Long userId,
                                        @RequestParam BigDecimal amount) {
        return Result.success(payService.createPay(orderSn, userId, amount));
    }

    /**
     * 模拟支付回调（测试用）
     * 模拟支付宝/微信支付回调
     */
    @PostMapping("/callback")
    public Result<String> payCallback(@RequestBody PayCallbackDTO dto) {
        payService.handlePayCallback(dto.getPaySn(), dto.getStatus(), dto.getTransactionId());
        return Result.success("支付回调处理成功");
    }

    /**
     * 模拟支付回调通过Kafka发消息（测试用）
     */
    @PostMapping("/callback/test")
    @RateLimiter(key = "pay-callback", limit = 1000, timeout = 1)
    public Result<String> testPayCallback(@RequestBody PayCallbackDTO dto) {
        kafkaTemplate.send(PAY_TOPIC, dto.getOrderSn(), dto);
        log.info("模拟支付回调消息已发送Kafka: orderSn={}", dto.getOrderSn());
        return Result.success("支付回调消息已发送");
    }

    /**
     * 查询支付状态
     */
    @GetMapping("/status/{orderSn}")
    public Result<PayRecord> payStatus(@PathVariable String orderSn) {
        PayRecord record = payService.getByOrderSn(orderSn);
        if (record == null) {
            return Result.error(404, "支付记录不存在");
        }
        return Result.success(record);
    }
}
