package com.ecommerce.product.controller;

import com.ecommerce.common.annotation.RateLimiter;
import com.ecommerce.common.entity.Result;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/product")
public class ProductController {

    @Resource
    private ProductService productService;

    /**
     * 热点商品列表 - 高并发读接口
     */
    @GetMapping("/hot")
    @RateLimiter(key = "product-hot", limit = 1000, timeout = 1)
    public Result<List<Product>> hotProducts(@RequestParam(defaultValue = "20") int limit) {
        return Result.success(productService.hotProducts(limit));
    }

    /**
     * 商品详情 - 缓存穿透保护
     */
    @GetMapping("/{id}")
    @RateLimiter(key = "product-detail", limit = 2000, timeout = 1)
    public Result<Product> detail(@PathVariable Long id) {
        Product product = productService.getProductById(id);
        if (product == null) {
            return Result.error(404, "商品不存在");
        }
        return Result.success(product);
    }

    /**
     * 按分类查询商品
     */
    @GetMapping("/list")
    @RateLimiter(key = "product-list", limit = 500, timeout = 1)
    public Result<List<Product>> list(@RequestParam String category,
                                       @RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return Result.success(productService.listByCategory(category, page, size));
    }
}
