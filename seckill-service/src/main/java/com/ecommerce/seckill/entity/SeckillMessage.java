package com.ecommerce.seckill.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class SeckillMessage implements Serializable {
    private Long userId;
    private Long seckillProductId;
    private Long productId;
    private String productName;
    private BigDecimal seckillPrice;
    private Integer quantity;
    private String messageId; // 去重用
    private Long timestamp;
}
