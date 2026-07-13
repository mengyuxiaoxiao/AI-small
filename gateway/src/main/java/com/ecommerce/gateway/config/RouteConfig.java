package com.ecommerce.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RouteConfig {
////
    @Bean
    public RouteLocator customRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("user-service", r -> r.path("/api/user/**")
                        .uri("http://localhost:8081"))
                .route("product-service", r -> r.path("/api/product/**")
                        .uri("http://localhost:8082"))
                .route("seckill-service", r -> r.path("/api/seckill/**")
                        .uri("http://localhost:8083"))
                .route("order-service", r -> r.path("/api/order/**")
                        .uri("http://localhost:8084"))
                .route("pay-service", r -> r.path("/api/pay/**")
                        .uri("http://localhost:8085"))
                .route("stock-service", r -> r.path("/api/stock/**")
                        .uri("http://localhost:8086"))
                .route("cart-service", r -> r.path("/api/cart/**")
                        .uri("http://localhost:8082"))
                .build();
    }
}
