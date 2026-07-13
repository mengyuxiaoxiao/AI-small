#!/bin/bash
# 同步 Redis 秒杀库存与 DB
# DB: 2001=96, 2002=198, 2003=49

REDIS_HOST="47.93.36.227"
REDIS_PORT="6379"
REDIS_PASS="7180"

echo "=== 修复 Redis 秒杀库存 ==="
redis-cli -h $REDIS_HOST -p $REDIS_PORT -a $REDIS_PASS --no-auth-warning SET "seckill:stock:2001" "96"
redis-cli -h $REDIS_HOST -p $REDIS_PORT -a $REDIS_PASS --no-auth-warning SET "seckill:stock:2002" "198"
redis-cli -h $REDIS_HOST -p $REDIS_PORT -a $REDIS_PASS --no-auth-warning SET "seckill:stock:2003" "49"

echo "=== 同步 product:stock ==="
redis-cli -h $REDIS_HOST -p $REDIS_PORT -a $REDIS_PASS --no-auth-warning SET "product:stock:1001" "998"
redis-cli -h $REDIS_HOST -p $REDIS_PORT -a $REDIS_PASS --no-auth-warning SET "product:stock:1002" "498"
redis-cli -h $REDIS_HOST -p $REDIS_PORT -a $REDIS_PASS --no-auth-warning SET "product:stock:1003" "1994"
redis-cli -h $REDIS_HOST -p $REDIS_PORT -a $REDIS_PASS --no-auth-warning SET "product:stock:1004" "299"
redis-cli -h $REDIS_HOST -p $REDIS_PORT -a $REDIS_PASS --no-auth-warning SET "product:stock:1005" "800"

echo "=== 验证 ==="
redis-cli -h $REDIS_HOST -p $REDIS_PORT -a $REDIS_PASS --no-auth-warning MGET "seckill:stock:2001" "seckill:stock:2002" "seckill:stock:2003"
redis-cli -h $REDIS_HOST -p $REDIS_PORT -a $REDIS_PASS --no-auth-warning MGET "product:stock:1001" "product:stock:1002" "product:stock:1003" "product:stock:1004" "product:stock:1005"
echo "=== 完成 ==="
