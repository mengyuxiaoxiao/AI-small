package com.ecommerce.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class GlobalAuthFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        String method = request.getMethodValue();

        log.info("Gateway请求: {} {} from {}", method, path, request.getRemoteAddress());

        // 白名单路径放行
        if (path.contains("/api/user/login") || path.contains("/api/user/register")
                || path.contains("/swagger") || path.contains("/v3/api-docs")
                || path.contains("/doc.html") || path.contains("/webjars")) {
            return chain.filter(exchange);
        }

        // 简单鉴权：检查token头
        String token = request.getHeaders().getFirst("Authorization");
        if (token == null || token.isEmpty()) {
            log.warn("请求缺少token: {} {}", method, path);
        }

        // 添加请求头透传
        ServerHttpRequest newRequest = request.mutate()
                .header("X-Gateway-Time", String.valueOf(System.currentTimeMillis()))
                .build();

        return chain.filter(exchange.mutate().request(newRequest).build());
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
