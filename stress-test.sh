#!/bin/bash
HOST="http://localhost:8080"
DURATION=300  # 5分钟
C=100        # 并发数

echo "=== 电商平台高并发压测 ==="
echo "模式: ${C}并发 × 10批 = 1000并发"
echo "时长: 5分钟"
echo "时间: $(date)"
echo ""

# 并发函数
do_concurrent() {
  local url=$1 method=${2:-GET} data=$3 headers=$4 count=${5:-1000} label=$6
  echo "=== $label ==="
  echo "  URL: $url 并发: $count 开始: $(date +%H:%M:%S)"
  
  local start=$(date +%s) success=0 fail=0
  
  # 分批并发
  for batch in $(seq 1 10); do
    for i in $(seq 1 $C); do
      (
        if [ "$method" = "POST" ]; then
          resp=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$url" $headers $data --max-time 10 2>/dev/null)
        else
          resp=$(curl -s -o /dev/null -w "%{http_code}" "$url" --max-time 10 2>/dev/null)
        fi
        [ "$resp" = "200" ] && echo "OK" >> /tmp/stress_$$.ok || echo "FAIL:$resp" >> /tmp/stress_$$.fail
      ) &
    done
    wait
    sleep 0.5  # 微间隔避免打爆
  done
  
  local ok=$(wc -l < /tmp/stress_$$.ok 2>/dev/null)
  local fl=$(wc -l < /tmp/stress_$$.fail 2>/dev/null)
  local end=$(date +%s)
  local elapsed=$((end - start))
  local rps=$(( (ok + fl) / (elapsed > 0 ? elapsed : 1) ))
  
  echo "  成功: $ok  失败: $fl  RPS: $rps  耗时: ${elapsed}s"
  echo "  结束: $(date +%H:%M:%S)"
  echo ""
  rm -f /tmp/stress_$$.ok /tmp/stress_$$.fail
}

# ===== 测试 =====

# 1. 基础读接口
do_concurrent "$HOST/api/seckill/products" "GET" "" "" 1000 "1/6 秒杀商品列表 GET"

# 2. 查询库存
do_concurrent "$HOST/api/stock/1001" "GET" "" "" 1000 "2/6 查询库存 GET"

# 3. 热门商品
do_concurrent "$HOST/api/product/hot" "GET" "" "" 1000 "3/6 热门商品 GET"

echo "=== 基础读压测完成 $(date) ==="

# 4. 秒杀执行 (写)
echo "准备秒杀压测..."
redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning SET "seckill:stock:2001" "200" > /dev/null 2>&1
redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning KEYS "seckill:order:repeat:*" | xargs -I{} redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning DEL {} > /dev/null 2>&1
echo "库存重置: 200"

do_concurrent "$HOST/api/seckill/execute" "POST" "-d seckillProductId=2001" "-H 'X-User-Id:TEST' -H 'Content-Type: application/x-www-form-urlencoded'" 1000 "4/6 秒杀执行 POST (同一用户)"

# 5. 秒杀幂等性 (同用户反复请求)
do_concurrent "$HOST/api/seckill/execute" "POST" "-d seckillProductId=2001" "-H 'X-User-Id:DUP' -H 'Content-Type: application/x-www-form-urlencoded'" 1000 "5/6 幂等性压测 POST (重复下单)"

# 6. 支付回调
do_concurrent "$HOST/api/pay/callback/test" "POST" "-d '{\"paySn\":\"TEST_001\",\"orderSn\":\"20260708130454030712\",\"userId\":88,\"amount\":0.01,\"payChannel\":\"ALIPAY\",\"transactionId\":\"STRESS_TXN\",\"status\":1}'" "-H 'Content-Type: application/json'" 1000 "6/6 支付回调 POST"

echo "=== 全部压测完成 $(date) ==="
