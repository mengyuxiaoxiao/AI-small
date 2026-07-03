package com.ecommerce.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ecommerce.user.entity.User;

public interface UserService extends IService<User> {
    User login(String username, String password);
    User register(User user);
    User getByUsername(String username);
}
