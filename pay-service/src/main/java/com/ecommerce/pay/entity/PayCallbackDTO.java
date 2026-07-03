package com.ecommerce.pay.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PayCallbackDTO implements Serializable {
    private String paySn;
    private String orderSn;
    private Long userId;
    private BigDecimal amount;
    private String payChannel;
    private String transactionId;
    /** 1-成功 2-失败 */
    private Integer status;
    private LocalDateTime payTime;
}
