package com.ecommerce.pay.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_pay_record")
public class PayRecord implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String paySn;
    private String orderSn;
    private Long userId;
    private BigDecimal amount;
    /** 0-待支付 1-支付成功 2-支付失败 */
    private Integer status;
    private String payChannel;
    private String transactionId;
    private LocalDateTime payTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
