package com.ecommerce.order.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class OrderCreateDTO implements Serializable {
    private Long userId;
    private Long productId;
    private String productName;
    private BigDecimal totalAmount;
    private Integer quantity;
    private String remark;
}
