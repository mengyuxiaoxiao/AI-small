package com.ecommerce.stock.consumer;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.ecommerce.common.constant.KafkaTopic;
import com.ecommerce.stock.service.StockService;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Slf4j
@Component
public class StockConsumer {

    @Resource
    private StockService stockService;

    /**
     * 监听库存变更Topic
     */
    @KafkaListener(topics = KafkaTopic.STOCK_TOPIC, groupId = "stock-service-group",
            concurrency = "3")
    public void onStockChange(ConsumerRecord<String, String> record) {
        log.info("收到库存变更消息: key={}, value={}", record.key(), record.value());
        try {
            JSONObject json = JSONUtil.parseObj(record.value());
            Long productId = json.getLong("productId");
            Integer change = json.getInt("change");
            String type = json.getStr("type", "unknown");
            String orderSn = json.getStr("orderSn", "");

            if (change < 0) {
                // 扣减库存
                stockService.deductStock(productId, -change, type, orderSn);
            } else if (change > 0) {
                // 回滚库存
                stockService.rollbackStock(productId, change, type, orderSn);
            }
        } catch (Exception e) {
            log.error("库存变更处理异常", e);
        }
    }
}
