package com.ecommerce.seckill.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ecommerce.seckill.entity.SeckillProduct;

import java.util.List;

public interface SeckillService extends IService<SeckillProduct> {
    /** 获取所有进行中的秒杀商品 */
    List<SeckillProduct> getActiveSeckillProducts();
    /** 执行秒杀（Redis分布式锁 + 库存预扣） */
    String doSeckill(Long userId, Long seckillProductId, String requestId);
    /** 预加载秒杀库存到Redis */
    void preloadSeckillStock();
}
