package com.ecommerce.common.constant;

public class RedisKey {
    /** 商品缓存前缀 */
    public static final String PRODUCT_CACHE = "product:cache:";
    /** 商品库存前缀 */
    public static final String PRODUCT_STOCK = "product:stock:";
    /** 秒杀商品前缀 */
    public static final String SECKILL_PRODUCT = "seckill:product:";
    /** 秒杀库存前缀 */
    public static final String SECKILL_STOCK = "seckill:stock:";
    /** 秒杀分布式锁前缀 */
    public static final String SECKILL_LOCK = "seckill:lock:";
    /** 秒杀订单去重前缀（防重复下单） */
    public static final String SECKILL_ORDER_REPEAT = "seckill:order:repeat:";
    /** 购物车前缀 */
    public static final String CART_PREFIX = "cart:user:";
    /** 接口限流前缀 */
    public static final String RATE_LIMIT = "rate:limit:";
    /** 用户token前缀 */
    public static final String USER_TOKEN = "user:token:";

    private RedisKey() {}
}
