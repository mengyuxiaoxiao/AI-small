package com.ecommerce.product.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ecommerce.product.entity.Product;

import java.util.List;

public interface ProductService extends IService<Product> {
    List<Product> hotProducts(int limit);
    Product getProductById(Long id);
    List<Product> listByCategory(String category, int page, int size);
}
