package com.ecommerce.stock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("t_stock_log")
public class StockLog implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long productId;
    private Integer changeAmount;
    /** order-下单扣减 seckill-秒杀扣减 cancel-取消回滚 refund-退款回滚 */
    private String changeType;
    private String refOrderSn;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
