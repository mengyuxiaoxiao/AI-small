#!/bin/bash
# ===========================================
# Mac 本地开发环境启动脚本
# 依赖: JDK11+, Maven 3.6+, Docker Desktop(可选)
# ===========================================

set -e

PROJECT_ROOT=$(cd "$(dirname "$0")/.." && pwd)

echo "========================================="
echo "  电商平台 Mac 本地开发环境启动"
echo "========================================="

# 1. 检查环境
check_requirements() {
    echo "[检查] 环境依赖..."
    command -v java >/dev/null 2>&1 || { echo "❌ 需要Java 11+"; exit 1; }
    command -v mvn >/dev/null 2>&1 || { echo "❌ 需要Maven 3.6+"; exit 1; }
    echo "✅ Java: $(java -version 2>&1 | head -1)"
    echo "✅ Maven: $(mvn -version 2>&1 | head -1)"
}

# 2. 启动Nacos（如果本地没有运行）
start_nacos() {
    if curl -s http://127.0.0.1:8848/nacos > /dev/null 2>&1; then
        echo "✅ Nacos 已在运行: http://127.0.0.1:8848/nacos"
    else
        echo "[启动] Nacos Server..."
        # 拉取并启动
        docker ps -a | grep nacos-standalone > /dev/null 2>&1 && docker rm -f nacos-standalone
        docker run -d --name nacos-standalone \
            -e MODE=standalone \
            -p 8848:8848 -p 9848:9848 \
            nacos/nacos-server:v2.2.3
        echo "✅ Nacos 已启动: http://127.0.0.1:8848/nacos (nacos/nacos)"
        sleep 10
    fi
}

# 3. 确认MySQL和Redis
check_mysql_redis() {
    echo "[检查] MySQL..."
    if mysql -h127.0.0.1 -uroot -proot -e "SELECT 1" >/dev/null 2>&1; then
        echo "✅ MySQL 连接正常"
    else
        echo "⚠️  MySQL 未连接，请确保本地MySQL运行在3306端口"
        echo "   账号: root/root"
    fi

    echo "[检查] Redis..."
    if redis-cli -h 127.0.0.1 -p 6379 ping >/dev/null 2>&1; then
        echo "✅ Redis 连接正常"
    else
        echo "⚠️  Redis 未连接，请确保本地Redis运行在6379端口"
    fi
}

# 4. 初始化数据库
init_db() {
    echo "[数据库] 初始化..."
    if mysql -h127.0.0.1 -uroot -proot < "$PROJECT_ROOT/scripts/init-db.sql" 2>/dev/null; then
        echo "✅ 数据库初始化完成"
    else
        echo "⚠️  数据库初始化失败，请检查MySQL连接"
    fi
}

# 5. 编译并启动各服务
start_services() {
    echo "[编译] Maven编译..."
    cd "$PROJECT_ROOT"
    mvn clean package -DskipTests -T 4
    echo "✅ 编译完成"

    echo "[启动] 微服务(新终端窗口)..."

    # 启动各服务
    services=(
        "gateway:8080:gateway/target/gateway-1.0.0-SNAPSHOT.jar"
        "user-service:8081:user-service/target/user-service-1.0.0-SNAPSHOT.jar"
        "product-service:8082:product-service/target/product-service-1.0.0-SNAPSHOT.jar"
        "seckill-service:8083:seckill-service/target/seckill-service-1.0.0-SNAPSHOT.jar"
        "order-service:8084:order-service/target/order-service-1.0.0-SNAPSHOT.jar"
        "pay-service:8085:pay-service/target/pay-service-1.0.0-SNAPSHOT.jar"
        "stock-service:8086:stock-service/target/stock-service-1.0.0-SNAPSHOT.jar"
    )

    for svc in "${services[@]}"; do
        IFS=":" read -r name port jar <<< "$svc"
        echo "  启动 $name (端口: $port)..."
        osascript -e "tell app \"Terminal\" to do script \"cd $PROJECT_ROOT && java -Xms256m -Xmx512m -XX:+UseG1GC -jar $jar\"" &
        sleep 2
    done

    echo ""
    echo "========================================="
    echo "  所有服务启动中，请等待约30秒..."
    echo "========================================="
    echo ""
    echo "  接口测试:"
    echo "  curl http://localhost:8080/api/product/hot"
    echo "  curl http://localhost:8080/api/seckill/products"
    echo "  curl -X POST 'http://localhost:8080/api/user/login?username=admin&password=123456'"
    echo ""
    echo "  监控地址:"
    echo "  Nacos:    http://127.0.0.1:8848/nacos (nacos/nacos)"
    echo "  Sentinel: http://127.0.0.1:8858 (sentinel/sentinel)"
    echo "========================================="
}

# 执行
check_requirements
start_nacos
check_mysql_redis
init_db
start_services
