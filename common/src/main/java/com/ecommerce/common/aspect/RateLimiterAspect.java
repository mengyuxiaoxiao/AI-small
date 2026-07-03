package com.ecommerce.common.aspect;

import com.ecommerce.common.annotation.RateLimiter;
import com.ecommerce.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

@Slf4j
@Aspect
@Component
public class RateLimiterAspect {

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Around("@annotation(com.ecommerce.common.annotation.RateLimiter)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        RateLimiter rateLimiter = method.getAnnotation(RateLimiter.class);

        String key = rateLimiter.key();
        if (key.isEmpty()) {
            key = method.getDeclaringClass().getName() + "." + method.getName();
        }
        String redisKey = "rate:limit:" + key;

        long limit = rateLimiter.limit();
        long timeout = rateLimiter.timeout();
        TimeUnit unit = rateLimiter.timeUnit();

        Long count = redisTemplate.opsForValue().increment(redisKey, 1);
        if (count != null && count == 1) {
            redisTemplate.expire(redisKey, timeout, unit);
        }

        if (count != null && count > limit) {
            log.warn("接口限流触发: key={}, limit={}, count={}", key, limit, count);
            throw new BusinessException(429, "请求过于频繁，请稍后重试");
        }

        return joinPoint.proceed();
    }
}
