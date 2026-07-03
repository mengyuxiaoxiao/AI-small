package com.ecommerce.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ecommerce.common.constant.RedisKey;
import com.ecommerce.common.util.RedisUtil;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.mapper.ProductMapper;
import com.ecommerce.product.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {

    @Resource
    private RedisUtil redisUtil;

    @Override
    public List<Product> hotProducts(int limit) {
        String cacheKey = RedisKey.PRODUCT_CACHE + "hot:" + limit;
        @SuppressWarnings("unchecked")
        List<Product> cached = (List<Product>) redisUtil.get(cacheKey);
        if (cached != null) {
            log.debug("热点商品缓存命中");
            return cached;
        }
        List<Product> list = list(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getSalesVolume)
                .last("LIMIT " + limit));
        redisUtil.set(cacheKey, list, 10, TimeUnit.MINUTES);
        return list;
    }

    @Override
    public Product getProductById(Long id) {
        String cacheKey = RedisKey.PRODUCT_CACHE + id;
        Product cached = (Product) redisUtil.get(cacheKey);
        if (cached != null) {
            log.debug("商品缓存命中: id={}", id);
            return cached;
        }
        Product product = getById(id);
        if (product != null) {
            redisUtil.set(cacheKey, product, 30, TimeUnit.MINUTES);
        }
        return product;
    }

    @Override
    public List<Product> listByCategory(String category, int page, int size) {
        Page<Product> p = new Page<>(page, size);
        Page<Product> result = page(p, new LambdaQueryWrapper<Product>()
                .eq(Product::getCategory, category)
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getCreateTime));
        return result.getRecords();
    }
}
