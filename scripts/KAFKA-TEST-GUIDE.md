# Kafka Offset Explorer 测试说明

## 连接配置

1. 打开 Offset Explorer (原名 Kafka Tool)
2. 添加新集群连接:
   - **Cluster Name**: `ecommerce-47.93.36.227`
   - **Kafka Cluster**: `47.93.36.227:9092`
   - **Zookeeper Host**: 留空(新版Kafka不需要)
   - **Kafka Cluster Version**: `2.8+`
3. 点击 "Add" 添加配置，然后 "Connect"

## Topics 验证

连接成功后可看到以下Topic:

| Topic | 分区数 | 说明 |
|-------|--------|------|
| test-local | 3 | 测试topic，任意发送消息测试连通性 |
| seckill_topic | 6 | 秒杀异步下单消息 |
| order_topic | 3 | 订单创建/状态变更消息 |
| pay_topic | 3 | 支付回调消息 |
| stock_topic | 3 | 库存变更消息 |

## 测试收发消息

### 1. 在Offset Explorer中生产测试消息

选择 `test-local` topic → "Produce Message":
- Key: `test-key-1`
- Value:
```json
{"message": "hello ecommerce", "timestamp": 1750000000000}
```
点击发送，查看消息出现在分区中。

### 2. 在Offset Explorer中消费消息

选择任意topic → "Data" 标签页:
- 选择分区
- 点击刷新按钮查看最新消息
- 可搜索特定Key或Offset

### 3. 通过API测试Kafka消息

```bash
# 执行秒杀 -> 自动发送seckill_topic消息
curl -X POST 'http://localhost:8080/api/seckill/execute' \
  -H 'X-User-Id: 1' \
  -d 'seckillProductId=2001'

# 创建订单 -> 自动发送order_topic和stock_topic消息
curl -X POST 'http://localhost:8080/api/order/create' \
  -H 'Content-Type: application/json' \
  -d '{"userId":1,"productId":1001,"productName":"iPhone","totalAmount":9999,"quantity":1}'

# 模拟支付回调 -> 自动发送pay_topic消息
curl -X POST 'http://localhost:8080/api/pay/callback/test' \
  -H 'Content-Type: application/json' \
  -d '{"paySn":"PAY001","orderSn":"ORD001","userId":1,"amount":9999,"payChannel":"ALIPAY","transactionId":"TXN001","status":1}'
```

### 4. 预期消息流转

```
用户秒杀请求 → SeckillController
  → Redis Lua脚本库存预扣
  → Kafka seckill_topic (SeckillMessage)
  → SeckillConsumer 消费 → 创建SeckillOrder
  → Kafka order_topic (Order)
  → OrderConsumer 消费 → 持久化Order
  → Kafka stock_topic (库存扣减)
  → StockConsumer 消费 → 更新库存

支付请求 → PayController
  → Kafka pay_topic (PayRecord)
  → PayConsumer 消费 → 更新支付状态
  → 通知订单服务更新订单状态
```

## 注意事项

- Kafka服务器地址: `47.93.36.227:9092`
- 确保本地能访问该地址: `telnet 47.93.36.227 9092`
- 如果连接不通，检查网络和防火墙
- 消费者组ID在各服务application.yml中配置
- 消息使用JSON序列化，Key为String类型
