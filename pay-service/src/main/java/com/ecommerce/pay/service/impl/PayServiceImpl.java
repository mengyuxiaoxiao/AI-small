package com.ecommerce.pay.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ecommerce.common.constant.KafkaTopic;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.pay.entity.PayRecord;
import com.ecommerce.pay.mapper.PayRecordMapper;
import com.ecommerce.pay.service.PayService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.UUID;

@Slf4j
@Service
public class PayServiceImpl extends ServiceImpl<PayRecordMapper, PayRecord> implements PayService {

    @Resource
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    @Transactional
    public PayRecord createPay(String orderSn, Long userId, BigDecimal amount) {
        // 幂等性检查
        PayRecord exist = getByOrderSn(orderSn);
        if (exist != null) {
            log.warn("支付记录已存在: orderSn={}", orderSn);
            return exist;
        }

        PayRecord record = new PayRecord();
        record.setPaySn(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().substring(0, 8));
        record.setOrderSn(orderSn);
        record.setUserId(userId);
        record.setAmount(amount);
        record.setStatus(0);
        record.setPayChannel("ALIPAY");
        save(record);

        log.info("支付记录创建: paySn={}, orderSn={}, amount={}", record.getPaySn(), orderSn, amount);
        return record;
    }

    @Override
    @Transactional
    public void handlePayCallback(String paySn, Integer status, String transactionId) {
        PayRecord record = getOne(new LambdaQueryWrapper<PayRecord>().eq(PayRecord::getPaySn, paySn));
        if (record == null) {
            log.error("支付记录不存在: paySn={}", paySn);
            return;
        }
        if (record.getStatus() != 0) {
            log.warn("支付已处理,幂等返回: paySn={}", paySn);
            return;
        }

        record.setStatus(status);
        record.setTransactionId(transactionId);
        record.setPayTime(LocalDateTime.now());
        updateById(record);

        // 发送支付回调消息到Kafka
        kafkaTemplate.send(KafkaTopic.PAY_TOPIC, record.getOrderSn(), record);
        log.info("支付回调处理完成: paySn={}, orderSn={}, status={}", paySn, record.getOrderSn(), status);
    }

    @Override
    public PayRecord getByOrderSn(String orderSn) {
        return getOne(new LambdaQueryWrapper<PayRecord>().eq(PayRecord::getOrderSn, orderSn));
    }
}
