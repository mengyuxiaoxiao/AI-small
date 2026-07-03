#!/bin/bash
# ===========================================
# 电商平台一键Docker部署脚本
# 用法: sh docker/deploy.sh [service-name]
# ===========================================

set -e

PROJECT_ROOT=$(cd "$(dirname "$0")/.." && pwd)
DOCKER_DIR="$PROJECT_ROOT/docker"

echo "========================================="
echo "  Spring Cloud 电商平台 Docker 部署"
echo "========================================="

# 启动基础设施
start_infra() {
    echo "[1/3] 启动基础设施 (Nacos/MySQL/Redis/Sentinel)..."
    cd "$DOCKER_DIR"
    docker-compose up -d nacos mysql redis sentinel
    echo "等待服务就绪..."
    sleep 15
    echo "基础设施启动完成"
}

# 构建所有服务
build_services() {
    echo "[2/3] 编译构建所有微服务..."
    cd "$PROJECT_ROOT"
    mvn clean package -DskipTests -T 4
    echo "编译完成"
}

# 构建并启动单个服务
start_service() {
    local service=$1
    local port=$2
    echo "构建并启动: $service (端口: $port)"
    cd "$PROJECT_ROOT/$service"
    docker build -t "ecommerce/$service:latest" -f "$DOCKER_DIR/Dockerfile" .
    docker run -d \
        --name "ecommerce-$service" \
        --network host \
        -p "$port:$port" \
        -e "JAVA_OPTS=-Xms256m -Xmx512m -XX:+UseG1GC" \
        "ecommerce/$service:latest"
}

# 启动所有服务
start_all_services() {
    echo "[3/3] 启动微服务..."

    start_service "gateway" 8080
    start_service "user-service" 8081
    start_service "product-service" 8082
    start_service "seckill-service" 8083
    start_service "order-service" 8084
    start_service "pay-service" 8085
    start_service "stock-service" 8086

    echo ""
    echo "========================================="
    echo "  部署完成!"
    echo "========================================="
    echo "  Gateway:      http://localhost:8080"
    echo "  User:         http://localhost:8081"
    echo "  Product:      http://localhost:8082"
    echo "  Seckill:      http://localhost:8083"
    echo "  Order:        http://localhost:8084"
    echo "  Pay:          http://localhost:8085"
    echo "  Stock:        http://localhost:8086"
    echo "  Nacos:        http://localhost:8848/nacos"
    echo "  Sentinel:     http://localhost:8858"
    echo "========================================="
}

case "${1:-all}" in
    infra)
        start_infra
        ;;
    build)
        build_services
        ;;
    all)
        start_infra
        build_services
        start_all_services
        ;;
    *)
        echo "用法: sh deploy.sh [infra|build|all]"
        ;;
esac
