package com.ecommerce.seckill.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_seckill_order")
public class SeckillOrder implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private Long seckillProductId;
    private Long productId;
    private String productName;
    private BigDecimal seckillPrice;
    private Integer quantity;
    /** 0-待支付 1-已支付 2-已取消 */
    private Integer status;
    private String orderSn;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
