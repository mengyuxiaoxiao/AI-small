package com.ecommerce.stock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("t_stock")
public class Stock implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long productId;
    private String productName;
    private Integer totalStock;
    private Integer availableStock;
    private Integer lockedStock;
    private Integer version; // 乐观锁版本号
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
