package com.ecommerce.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_order")
public class Order implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String orderSn;
    private Long userId;
    private Long productId;
    private String productName;
    private BigDecimal totalAmount;
    private Integer quantity;
    /** 0-待支付 1-已支付 2-已发货 3-已完成 4-已取消 */
    private Integer status;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
