package com.ecommerce.stock.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ecommerce.stock.entity.Stock;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface StockMapper extends BaseMapper<Stock> {

    @Update("UPDATE t_stock SET available_stock = available_stock + #{delta}, version = version + 1 "
            + "WHERE product_id = #{productId} AND available_stock + #{delta} >= 0 AND version = #{version}")
    int deductStock(@Param("productId") Long productId, @Param("delta") int delta, @Param("version") int version);
}
