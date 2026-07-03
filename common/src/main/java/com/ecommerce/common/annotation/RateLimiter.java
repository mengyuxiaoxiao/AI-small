package com.ecommerce.common.annotation;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimiter {
    /** 限流key */
    String key() default "";
    /** 限流时间内允许的请求数 */
    long limit() default 100;
    /** 限流时间 */
    long timeout() default 1;
    /** 时间单位 */
    TimeUnit timeUnit() default TimeUnit.SECONDS;
}
