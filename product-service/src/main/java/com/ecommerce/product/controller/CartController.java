package com.ecommerce.product.controller;

import com.ecommerce.common.constant.RedisKey;
import com.ecommerce.common.entity.Result;
import com.ecommerce.common.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/cart")
public class CartController {

    @Resource
    private RedisUtil redisUtil;

    /**
     * 添加商品到购物车
     * Hash结构: cart:user:{userId} -> {productId} -> {quantity, price, name, addTime}
     */
    @PostMapping("/add")
    public Result<Map<String, Object>> addToCart(@RequestHeader("X-User-Id") Long userId,
                                                  @RequestParam Long productId,
                                                  @RequestParam String productName,
                                                  @RequestParam BigDecimal price,
                                                  @RequestParam(defaultValue = "1") Integer quantity) {
        String cartKey = RedisKey.CART_PREFIX + userId;
        String productKey = String.valueOf(productId);

        // 检查是否已在购物车中
        Object existing = redisUtil.hGet(cartKey, productKey);
        if (existing != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> item = (Map<String, Object>) existing;
            item.put("quantity", (Integer) item.get("quantity") + quantity);
            item.put("updateTime", System.currentTimeMillis());
            redisUtil.hSet(cartKey, productKey, item);
        } else {
            Map<String, Object> item = new HashMap<>();
            item.put("productId", productId);
            item.put("productName", productName);
            item.put("price", price);
            item.put("quantity", quantity);
            item.put("addTime", System.currentTimeMillis());
            redisUtil.hSet(cartKey, productKey, item);
        }

        Map<Object, Object> cart = redisUtil.hGetAll(cartKey);
        Map<String, Object> result = new HashMap<>();
        result.put("cartSize", cart == null ? 0 : cart.size());
        result.put("items", cart == null ? Collections.emptyList() : cart.values());
        return Result.success(result);
    }

    /**
     * 获取购物车
     */
    @GetMapping("/list")
    public Result<List<Object>> cartList(@RequestHeader("X-User-Id") Long userId) {
        String cartKey = RedisKey.CART_PREFIX + userId;
        Map<Object, Object> cart = redisUtil.hGetAll(cartKey);
        if (cart == null || cart.isEmpty()) {
            return Result.success(Collections.emptyList());
        }
        return Result.success(new ArrayList<>(cart.values()));
    }

    /**
     * 更新购物车商品数量
     */
    @PutMapping("/update")
    public Result<String> updateQuantity(@RequestHeader("X-User-Id") Long userId,
                                          @RequestParam Long productId,
                                          @RequestParam Integer quantity) {
        String cartKey = RedisKey.CART_PREFIX + userId;
        String productKey = String.valueOf(productId);

        Object existing = redisUtil.hGet(cartKey, productKey);
        if (existing == null) {
            return Result.error("商品不在购物车中");
        }
        if (quantity <= 0) {
            redisUtil.hDelete(cartKey, productKey);
            return Result.success("已移除商品");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> item = (Map<String, Object>) existing;
        item.put("quantity", quantity);
        item.put("updateTime", System.currentTimeMillis());
        redisUtil.hSet(cartKey, productKey, item);
        return Result.success("更新成功");
    }

    /**
     * 从购物车移除商品
     */
    @DeleteMapping("/remove")
    public Result<String> removeFromCart(@RequestHeader("X-User-Id") Long userId,
                                          @RequestParam Long productId) {
        String cartKey = RedisKey.CART_PREFIX + userId;
        redisUtil.hDelete(cartKey, String.valueOf(productId));
        return Result.success("移除成功");
    }

    /**
     * 清空购物车
     */
    @DeleteMapping("/clear")
    public Result<String> clearCart(@RequestHeader("X-User-Id") Long userId) {
        redisUtil.delete(RedisKey.CART_PREFIX + userId);
        return Result.success("购物车已清空");
    }
}
