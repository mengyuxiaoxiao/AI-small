#!/bin/bash
HOST="http://localhost:8080"
REDIS_HOST="47.93.36.227"
REDIS_PASS="7180"
DB_HOST="47.93.36.227"
DB_PASS="gj#W2z9z7khg"

echo "=============================================="
echo "  电商平台高并发压测 (${TOTAL}并发)"
echo "  时间: $(date '+%H:%M:%S')"
echo "=============================================="
echo ""

run_test() {
  local label=$1
  local cmd=$2
  
  echo "▶ $label (${TOTAL}并发)"
  
  local ok=0 fail=0
  local start=$(date +%s)
  
  for b in $(seq 1 $BATCHES); do
    for i in $(seq 1 $CONCURRENT); do
      eval "$cmd" &
    done
    wait
  done
  wait
  
  local end=$(date +%s)
  echo "  完成, 耗时: $((end - start))s"
  echo ""
}

# 清理
redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning KEYS "seckill:order:repeat:*" 2>/dev/null | while read k; do 
  redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning DEL "$k" 2>/dev/null
done
redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning SET "seckill:stock:2001" "200" 2>/dev/null
mysql -h47.93.36.227 -uroot -p'gj#W2z9z7khg' ecommerce_seckill -e "UPDATE t_seckill_product SET stock=200 WHERE id=2001" 2>/dev/null

echo "库存已充值: 200"
echo ""

# 1. 基础读
run_test "1/5 秒杀商品列表" \
  'curl -s -o /dev/null -w "%{http_code}" http://'"$HOST"'/api/seckill/products --max-time 10 2>/dev/null >> /tmp/stress_read1.log'

# 2. 查询库存
run_test "2/5 查询库存" \
  'curl -s -o /dev/null -w "%{http_code}" http://'"$HOST"'/api/stock/1001 --max-time 10 2>/dev/null >> /tmp/stress_read2.log'

# 3. 热门商品
run_test "3/5 热门商品" \
  'curl -s -o /dev/null -w "%{http_code}" http://'"$HOST"'/api/product/hot --max-time 10 2>/dev/null >> /tmp/stress_read3.log'

echo "=== 读接口完成 ==="
echo ""

# 统计读接口
for f in /tmp/stress_read1.log /tmp/stress_read2.log /tmp/stress_read3.log; do
  label=$(basename $f .log)
  count=$(wc -c < "$f" 2>/dev/null | tr -d ' ')
  echo "$label: $((count/3)) 次请求"
  rm -f "$f"
done

echo ""

# 4. 秒杀执行 (不同用户)
for i in $(seq 1 100); do echo -n "执行秒杀 $i/100..."; done  # placeholder
for i in $(seq 1 100); do
  curl -s -o /dev/null -w "%{http_code}" -X POST "http://$HOST/api/seckill/execute" \
    -d "seckillProductId=2001" \
    -H "X-User-Id:$i" \
    -H "Content-Type: application/x-www-form-urlencoded" \
    --max-time 10 2>/dev/null >> /tmp/stress_seckill.log &
  if [ $((i % 20)) -eq 0 ]; then wait; fi
done
wait

echo ""
echo "4/5 秒杀执行: $(wc -c < /tmp/stress_seckill.log 2>/dev/null | tr -d ' ' | awk '{print int($1/3)}') 次"
rm -f /tmp/stress_seckill.log

# 5. 支付回调
for i in $(seq 1 100); do
  curl -s -o /dev/null -w "%{http_code}" -X POST "http://$HOST/api/pay/callback/test" \
    -H "Content-Type: application/json" \
    -d "{\"paySn\":\"ST_$i\",\"orderSn\":\"20260708130454030712\",\"userId\":88,\"amount\":0.01,\"payChannel\":\"ALIPAY\",\"transactionId\":\"TXN_$i\",\"status\":1}" \
    --max-time 10 2>/dev/null >> /tmp/stress_pay.log &
  if [ $((i % 20)) -eq 0 ]; then wait; fi
done
wait
echo "5/5 支付回调: $(wc -c < /tmp/stress_pay.log 2>/dev/null | tr -d ' ' | awk '{print int($1/3)}') 次"
rm -f /tmp/stress_pay.log

echo ""
echo "=============================================="
echo "  压测完成 $(date '+%H:%M:%S')"
echo "=============================================="

# 查看库存
redis_stock=$(redis-cli -h 47.93.36.227 -p 6379 -a 7180 --no-auth-warning GET "seckill:stock:2001" 2>/dev/null)
echo "Redis 库存: $redis_stock (初始 200)"
