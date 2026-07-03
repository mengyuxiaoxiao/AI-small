package com.ecommerce.common.constant;

public class KafkaTopic {
    /** 测试topic */
    public static final String TEST_LOCAL = "test-local";
    /** 秒杀异步下单 */
    public static final String SECKILL_TOPIC = "seckill_topic";
    /** 订单消息 */
    public static final String ORDER_TOPIC = "order_topic";
    /** 支付回调 */
    public static final String PAY_TOPIC = "pay_topic";
    /** 库存变更 */
    public static final String STOCK_TOPIC = "stock_topic";

    private KafkaTopic() {}
}
