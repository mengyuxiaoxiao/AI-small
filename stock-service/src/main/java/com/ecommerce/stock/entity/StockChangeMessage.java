package com.ecommerce.stock.entity;

import lombok.Data;

import java.io.Serializable;

@Data
public class StockChangeMessage implements Serializable {
    private Long productId;
    private Integer change;
    private String type;  // order/seckill/cancel/refund
    private String orderSn;
    private Long timestamp;
}
