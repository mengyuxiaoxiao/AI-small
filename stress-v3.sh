#!/bin/bash
HOST="http://localhost:8080"
BATCH=5
C=20  # 每批20个 → 总共100个

echo "=== 电商平台高并发压测 v3 ==="
echo "模式: ${C}并发 × ${BATCH}批 = 100并发"
echo "时长: 每场景约1分钟"
echo "开始: $(date '+%H:%M:%S')"
echo ""

do_test() {
  local label=$1 method=${2:-GET} url=$3 data=$4 uid_prefix=$5
  echo "=== $label ==="
  
  local ok_file=$(mktemp /tmp/stress_ok_XXXX)
  local fail_file=$(mktemp /tmp/stress_fail_XXXX)
  local start=$(date +%s)
  
  for batch in $(seq 1 $BATCH); do
    for i in $(seq 1 $C); do
      local uid="${uid_prefix}_${i}"
      (
        if [ "$method" = "POST" ]; then
          resp=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$url" \
            $data -H "X-User-Id:$uid" --max-time 15 2>/dev/null)
        else
          resp=$(curl -s -o /dev/null -w "%{http_code}" "$url" --max-time 15 2>/dev/null)
        fi
        if [ "$resp" = "200" ]; then
          echo "." >> "$ok_file"
        else
          echo "$resp" >> "$fail_file"
        fi
      ) &
    done
    wait
  done
  
  local ok=$(wc -l < "$ok_file" 2>/dev/null | tr -d ' ')
  local fl=$(wc -l < "$fail_file" 2>/dev/null | tr -d ' ')
  local end=$(date +%s)
  local elapsed=$((end - start))
  local total=$((ok + fl))
  local rps=$(( total / (elapsed > 0 ? elapsed : 1) ))
  
  echo "  成功: $ok  失败: $fl  RPS: $rps  耗时: ${elapsed}s"
  
  if [ "$fl" -gt 0 ]; then
    echo "  失败码: $(sort "$fail_file" 2>/dev/null | uniq -c | sort -rn | head -5 | tr '\n' ' ')"
    echo ""
  fi
  rm -f "$ok_file" "$fail_file"
}

# ===== 开始 =====

# 1
do_test "1/6 秒杀商品列表 GET" "GET" "$HOST/api/seckill/products" "" ""

# 2
do_test "2/6 查询库存 GET" "GET" "$HOST/api/stock/1001" "" ""

# 3
do_test "3/6 热门商品 GET" "GET" "$HOST/api/product/hot" "" ""

echo "=== 基础读完成 $(date '+%H:%M:%S') ==="

# 充值
redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning KEYS "seckill:order:repeat:*" 2>/dev/null | while read k; do redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning DEL "$k" 2>/dev/null; done
redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning SET "seckill:stock:2001" "200" 2>/dev/null
mysql -h47.93.36.227 -uroot -p'gj#W2z9z7khg' ecommerce_seckill -e "UPDATE t_seckill_product SET stock=200 WHERE id=2001" 2>/dev/null
echo "库存充值: 200"

# 4
do_test "4/6 秒杀执行 POST (100不同用户)" "POST" "$HOST/api/seckill/execute" "-d seckillProductId=2001 -H 'Content-Type: application/x-www-form-urlencoded'" "PERF"

# 5
do_test "5/6 幂等性 POST (同一用户反复)" "POST" "$HOST/api/seckill/execute" "-d seckillProductId=2001 -H 'Content-Type: application/x-www-form-urlencoded'" "DUP"

# 6
do_test "6/6 支付回调 POST" "POST" "$HOST/api/pay/callback/test" "-d '{\"paySn\":\"ST_001\",\"orderSn\":\"20260708130454030712\",\"userId\":88,\"amount\":0.01,\"payChannel\":\"ALIPAY\",\"transactionId\":\"ST_TXN\",\"status\":1}' -H 'Content-Type: application/json'" ""

echo "=== 全部压测完成 $(date '+%H:%M:%S') ==="

# 查库存
sleep 5
r=$(redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning GET "seckill:stock:2001" 2>/dev/null)
d=$(mysql -h47.93.36.227 -uroot -p'gj#W2z9z7khg' ecommerce_seckill -N -e "SELECT stock FROM t_seckill_product WHERE id=2001" 2>/dev/null)
echo "最终库存: Redis=$r DB=$d"
