package com.ecommerce.seckill.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_seckill_product")
public class SeckillProduct implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long productId;
    private String productName;
    private BigDecimal seckillPrice;
    private Integer stock;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 0-未开始 1-进行中 2-已结束 */
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
