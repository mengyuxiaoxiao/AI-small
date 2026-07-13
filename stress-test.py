#!/usr/bin/env python3
"""电商平台高并发压测工具"""
import urllib.request
import time
import concurrent.futures
import json
import sys

HOST = 'http://localhost:8080'

def do_get(path):
    try:
        req = urllib.request.Request(f'{HOST}{path}')
        resp = urllib.request.urlopen(req, timeout=10)
        return resp.status
    except Exception as e:
        return str(e)

def do_post(path, data, headers=None):
    try:
        req = urllib.request.Request(f'{HOST}{path}', data=data.encode(), headers=headers or {})
        resp = urllib.request.urlopen(req, timeout=10)
        return resp.status
    except Exception as e:
        return str(e)

def stress_test(label, fn, args_list, concurrency=100):
    start = time.time()
    results = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=concurrency) as ex:
        futures = [ex.submit(fn, *args) for args in args_list]
        for f in concurrent.futures.as_completed(futures):
            results.append(f.result())
    elapsed = time.time() - start
    ok = sum(1 for r in results if r == 200)
    fail = len(results) - ok
    rps = int(len(results) / elapsed) if elapsed > 0 else 0
    print(f'  {label}: ok={ok} fail={fail} rps={rps} elapsed={elapsed:.1f}s')
    return ok, fail, rps

def main():
    print(f'=== 电商平台高并发压测 ===')
    print(f'目标: {HOST}')
    print(f'时间: {time.strftime("%H:%M:%S")}')
    print()

    # 1. 基础读
    print('--- 基础读接口 (1000次, 100并发) ---')
    stress_test('秒杀商品列表', do_get, [('/api/seckill/products',)] * 1000, 100)
    stress_test('热门商品', do_get, [('/api/product/hot',)] * 1000, 100)
    stress_test('查询库存', do_get, [('/api/stock/1001',)] * 1000, 100)

    # 2. 秒杀执行
    print()
    print('--- 秒杀执行 (200个不同用户, 50并发) ---')
    results = []
    start = time.time()
    with concurrent.futures.ThreadPoolExecutor(max_workers=50) as ex:
        futures = {}
        for i in range(1, 201):
            uid = 20000 + i
            f = ex.submit(do_post, '/api/seckill/execute', f'seckillProductId=2001', {
                'X-User-Id': str(uid),
                'Content-Type': 'application/x-www-form-urlencoded'
            })
            futures[f] = i
        for f in concurrent.futures.as_completed(futures):
            results.append(f.result())
    elapsed = time.time() - start
    ok = sum(1 for r in results if r == 200)
    print(f'  秒杀执行: ok={ok} fail={len(results)-ok} rps={int(len(results)/elapsed)} elapsed={elapsed:.1f}s')

    # 3. 幂等性
    print()
    print('--- 幂等性 (同用户100次) ---')
    results_idem = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=50) as ex:
        futures = [ex.submit(do_post, '/api/seckill/execute', 'seckillProductId=2001', {
            'X-User-Id': '88888',
            'Content-Type': 'application/x-www-form-urlencoded'
        }) for _ in range(100)]
        for f in concurrent.futures.as_completed(futures):
            results_idem.append(f.result())
    ok_idem = sum(1 for r in results_idem if r == 200)
    rejected = sum(1 for r in results_idem if r in (400, 429, 500))
    print(f'  幂等性: 成功={ok_idem} 被拒={rejected} (预期: 1成功 + 99拒绝)')

    # 4. 支付回调 (1000次)
    print()
    print('--- 支付回调 (1000次, 100并发) ---')
    pay_data = json.dumps({
        'paySn': 'STRESS_PAY_001',
        'orderSn': '20260708130454030712',
        'userId': 88, 'amount': 0.01,
        'payChannel': 'ALIPAY',
        'transactionId': 'TXN_STRESS',
        'status': 1
    })
    stress_test('支付回调', do_post,
                [('/api/pay/callback/test', pay_data, {'Content-Type': 'application/json'})] * 1000, 100)

    print()
    print(f'=== 压测完成 {time.strftime("%H:%M:%S")} ===')

if __name__ == '__main__':
    main()
