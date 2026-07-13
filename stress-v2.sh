#!/bin/bash
HOST="http://localhost:8080"
DURATION=300
C=100
BATCH=10

PID=$$  # 用脚本PID来隔离临时文件

echo "=== 电商平台高并发压测 v2 ==="
echo "模式: ${C}并发 × ${BATCH}批 = 1000并发"
echo "开始: $(date '+%H:%M:%S')"
echo ""

do_concurrent() {
  local url=$1 method=${2:-GET} data=$3 headers=$4 label=$5
  echo "=== $label ==="
  echo "  开始: $(date '+%H:%M:%S')"
  
  local ok_file=$(mktemp /tmp/stress_ok_XXXX)
  local fail_file=$(mktemp /tmp/stress_fail_XXXX)
  local start=$(date +%s)
  
  for batch in $(seq 1 $BATCH); do
    for i in $(seq 1 $C); do
      (
        if [ "$method" = "POST" ]; then
          resp=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$url" $headers $data --max-time 15 2>/dev/null)
        else
          resp=$(curl -s -o /dev/null -w "%{http_code}" "$url" --max-time 15 2>/dev/null)
        fi
        [ "$resp" = "200" ] && echo "." >> "$ok_file" || echo "$resp" >> "$fail_file"
      ) &
    done
    wait
  done
  
  local ok=$(wc -c < "$ok_file" 2>/dev/null | tr -d ' ')
  local fl=$(wc -c < "$fail_file" 2>/dev/null | tr -d ' ')
  local end=$(date +%s)
  local elapsed=$((end - start))
  local total=$((ok + fl))
  local rps=$(( total / (elapsed > 0 ? elapsed : 1) ))
  
  echo "  成功: $ok  失败: $fl  总请求: $total  RPS: $rps  耗时: ${elapsed}s"
  echo "  结束: $(date '+%H:%M:%S')"
  echo ""
  
  # 显示部分失败详情
  if [ "$fl" -gt 0 ]; then
    echo "  失败HTTP码分布:"
    sort "$fail_file" 2>/dev/null | uniq -c | sort -rn | head -5
  fi
  
  rm -f "$ok_file" "$fail_file"
}

# ============ 开始压测 ============

# 1
do_concurrent "$HOST/api/seckill/products" "GET" "" "" "1/6 秒杀商品列表"

# 2
do_concurrent "$HOST/api/stock/1001" "GET" "" "" "2/6 查询库存"

# 3
do_concurrent "$HOST/api/product/hot" "GET" "" "" "3/6 热门商品"

echo "=== 基础读完成 $(date '+%H:%M:%S') ==="
echo ""

# 4 秒杀
echo "=== 充值库存 ==="
redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning SET "seckill:stock:2001" "200" > /dev/null 2>&1
mysql -h47.93.36.227 -uroot -p'gj#W2z9z7khg' ecommerce_seckill -e "UPDATE t_seckill_product SET stock=200 WHERE id=2001;" 2>/dev/null
echo "OK"

do_concurrent "$HOST/api/seckill/execute" "POST" "-d seckillProductId=2001" "-H 'X-User-Id:STRESS_USER_1' -H 'Content-Type: application/x-www-form-urlencoded'" "4/6 秒杀执行(同用户)"

# 5 幂等
do_concurrent "$HOST/api/seckill/execute" "POST" "-d seckillProductId=2001" "-H 'X-User-Id:DUP_USER' -H 'Content-Type: application/x-www-form-urlencoded'" "5/6 幂等性(重复下单)"

# 6 支付
do_concurrent "$HOST/api/pay/callback/test" "POST" "-d '{\"paySn\":\"STRESS_PAY_001\",\"orderSn\":\"20260708130454030712\",\"userId\":88,\"amount\":0.01,\"payChannel\":\"ALIPAY\",\"transactionId\":\"STRESS_TXN_001\",\"status\":1}'" "-H 'Content-Type: application/json'" "6/6 支付回调"

echo "=== 全部压测完成 $(date '+%H:%M:%S') ==="
