#!/bin/bash
# ===========================================
# API 接口测试脚本 (Mac本地)
# ===========================================

BASE_URL="http://localhost:8080"

echo "========================================="
echo "  电商平台 API 接口测试"
echo "========================================="

# 1. 用户登录
echo ""
echo ">>> [1] 用户登录"
curl -s -X POST "$BASE_URL/api/user/login?username=admin&password=123456" | python3 -m json.tool 2>/dev/null || echo "请求失败"

# 2. 获取热点商品
echo ""
echo ">>> [2] 获取热点商品"
curl -s "$BASE_URL/api/product/hot?limit=5" | python3 -m json.tool 2>/dev/null || echo "请求失败"

# 3. 获取商品详情
echo ""
echo ">>> [3] 获取商品详情"
curl -s "$BASE_URL/api/product/1001" | python3 -m json.tool 2>/dev/null || echo "请求失败"

# 4. 查询秒杀商品
echo ""
echo ">>> [4] 秒杀商品列表"
curl -s "$BASE_URL/api/seckill/products" | python3 -m json.tool 2>/dev/null || echo "请求失败"

# 5. 执行秒杀
echo ""
echo ">>> [5] 执行秒杀 (userId=1, seckillProductId=2001)"
curl -s -X POST "$BASE_URL/api/seckill/execute" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -H "X-User-Id: 1" \
  -d "seckillProductId=2001" | python3 -m json.tool 2>/dev/null || echo "请求失败"

# 6. 添加购物车
echo ""
echo ">>> [6] 添加购物车"
curl -s -X POST "$BASE_URL/api/cart/add" \
  -H "X-User-Id: 1" \
  -d "productId=1001&productName=iPhone 16 Pro Max&price=9999.00&quantity=1" | python3 -m json.tool 2>/dev/null || echo "请求失败"

# 7. 查询购物车
echo ""
echo ">>> [7] 查询购物车"
curl -s "$BASE_URL/api/cart/list" -H "X-User-Id: 1" | python3 -m json.tool 2>/dev/null || echo "请求失败"

# 8. 创建订单
echo ""
echo ">>> [8] 创建订单"
curl -s -X POST "$BASE_URL/api/order/create" \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"productId":1001,"productName":"iPhone 16 Pro Max","totalAmount":9999.00,"quantity":1}' | python3 -m json.tool 2>/dev/null || echo "请求失败"

# 9. 查询库存
echo ""
echo ">>> [9] 查询库存"
curl -s "$BASE_URL/api/stock/1001" | python3 -m json.tool 2>/dev/null || echo "请求失败"

# 10. 模拟支付回调
echo ""
echo ">>> [10] 模拟支付回调 (Kafka)"
curl -s -X POST "$BASE_URL/api/pay/callback/test" \
  -H "Content-Type: application/json" \
  -d '{"paySn":"2026070200000112345678","orderSn":"202607020000011234","userId":1,"amount":9999.00,"payChannel":"ALIPAY","transactionId":"TXN123456789","status":1}' | python3 -m json.tool 2>/dev/null || echo "请求失败"

echo ""
echo "========================================="
echo "  接口测试完成!"
echo "========================================="
