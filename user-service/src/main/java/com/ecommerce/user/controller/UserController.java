package com.ecommerce.user.controller;

import com.ecommerce.common.entity.Result;
import com.ecommerce.user.entity.User;
import com.ecommerce.user.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@Slf4j
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Resource
    private UserService userService;

    @PostMapping("/register")
    public Result<User> register(@RequestBody User user) {
        return Result.success(userService.register(user));
    }

    @PostMapping("/login")
    public Result<User> login(@RequestParam String username, @RequestParam String password) {
        return Result.success(userService.login(username, password));
    }

    @GetMapping("/info/{id}")
    public Result<User> info(@PathVariable Long id) {
        return Result.success(userService.getById(id));
    }
}
