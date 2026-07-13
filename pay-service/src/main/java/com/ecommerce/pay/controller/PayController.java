package com.ecommerce.pay.controller;

import cn.hutool.json.JSONUtil;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.ecommerce.common.annotation.RateLimiter;
import com.ecommerce.common.entity.Result;
import com.ecommerce.pay.entity.PayCallbackDTO;
import com.ecommerce.pay.entity.PayRecord;
import com.ecommerce.pay.service.AlipayService;
import com.ecommerce.pay.service.PayService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static com.ecommerce.common.constant.KafkaTopic.PAY_TOPIC;

@Slf4j
@RestController
@RequestMapping("/api/pay")
public class PayController {

    @Resource
    private PayService payService;

    @Resource
    private AlipayService alipayService;

    @Resource
    private KafkaTemplate<String, Object> kafkaTemplate;

    /**
     * 创建支付（内部接口）
     */
    @PostMapping("/create")
    public Result<PayRecord> createPay(@RequestParam String orderSn,
                                        @RequestParam Long userId,
                                        @RequestParam BigDecimal amount) {
        return Result.success(payService.createPay(orderSn, userId, amount));
    }

    /**
     * 发起支付宝网页支付 - 返回支付页面HTML
     */
    @PostMapping("/page-pay")
    public Result<String> pagePay(@RequestParam String orderSn,
                                   @RequestParam Long userId,
                                   @RequestParam BigDecimal amount) {
        // 1. 创建或获取支付记录
        PayRecord record = payService.createPay(orderSn, userId, amount);

        // 2. 生成支付宝支付页面
        String subject = "电商订单-" + orderSn;
        String form = alipayService.pagePay(orderSn, amount, subject);

        log.info("支付页面已生成: orderSn={}, paySn={}", orderSn, record.getPaySn());
        return Result.success(form);
    }

    /**
     * 支付宝异步通知接收（来自支付宝的POST请求）
     * 注意：此接口需要对支付宝开放，不能做登录鉴权
     */
    @PostMapping("/alipay/notify")
    public String alipayNotify(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> requestParams = request.getParameterMap();
        for (String name : requestParams.keySet()) {
            String[] values = requestParams.get(name);
            String valueStr = "";
            for (int i = 0; i < values.length; i++) {
                valueStr = (i == values.length - 1) ? valueStr + values[i] : valueStr + values[i] + ",";
            }
            params.put(name, valueStr);
        }

        log.info("收到支付宝异步通知: out_trade_no={}, trade_status={}",
                params.get("out_trade_no"), params.get("trade_status"));

        // 验证签名
        if (!alipayService.verifyNotify(params)) {
            log.error("支付宝通知验签失败");
            return "fail";
        }

        String orderSn = params.get("out_trade_no");
        String tradeStatus = params.get("trade_status");
        String transactionId = params.get("trade_no");
        String totalAmount = params.get("total_amount");

        try {
            if ("TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus)) {
                // 支付成功状态
                Integer status = 4;
                // 通过 Kafka 异步处理支付回调
                PayCallbackDTO dto = new PayCallbackDTO();
                dto.setOrderSn(orderSn);
                dto.setTransactionId(transactionId);
                dto.setStatus(status);
                dto.setPayChannel("ALIPAY");
                dto.setAmount(new BigDecimal(totalAmount));
                String jsonStr = JSONUtil.toJsonStr(dto);
                kafkaTemplate.send(PAY_TOPIC, orderSn, jsonStr);
                log.info("支付成功通知已发送Kafka: orderSn={}, transactionId={}", orderSn, transactionId);
            } else if ("TRADE_CLOSED".equals(tradeStatus)) {
                // 交易关闭
                PayCallbackDTO dto = new PayCallbackDTO();
                dto.setOrderSn(orderSn);
                dto.setTransactionId(transactionId);
                dto.setStatus(2);
                dto.setPayChannel("ALIPAY");
                String jsonStr = JSONUtil.toJsonStr(dto);
                kafkaTemplate.send(PAY_TOPIC, orderSn, jsonStr);
            }
        } catch (Exception e) {
            log.error("处理支付宝通知异常", e);
            return "fail";
        }

        return "success";
    }

    /**
     * 支付宝同步跳转（GET请求）
     */
    @GetMapping("/alipay/return")
    public void alipayReturn(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> requestParams = request.getParameterMap();
        for (String name : requestParams.keySet()) {
            String[] values = requestParams.get(name);
            String valueStr = "";
            for (int i = 0; i < values.length; i++) {
                valueStr = (i == values.length - 1) ? valueStr + values[i] : valueStr + values[i] + ",";
            }
            params.put(name, valueStr);
        }

        // 验证签名
        if (!alipayService.verifyNotify(params)) {
            response.getWriter().write("验签失败");
            return;
        }

        // 重定向到支付结果页面
        String orderSn = params.get("out_trade_no");
        response.sendRedirect("/pay-result.html?orderSn=" + orderSn);
    }

    /**
     * 模拟支付回调（测试用 - 跳过真实支付宝）
     */
    @PostMapping("/callback")
    public Result<String> payCallback(@RequestBody PayCallbackDTO dto) {
        payService.handlePayCallback(dto.getPaySn(), dto.getStatus(), dto.getTransactionId());
        return Result.success("支付回调处理成功");
    }

    /**
     * 模拟支付回调通过Kafka发消息（测试用）
     */
    @PostMapping("/callback/test")
    @RateLimiter(key = "pay-callback", limit = 1000, timeout = 1)
    public Result<String> testPayCallback(@RequestBody PayCallbackDTO dto) {
        String jsonStr = JSONUtil.toJsonStr(dto);
        kafkaTemplate.send(PAY_TOPIC, dto.getOrderSn(), jsonStr);
        log.info("模拟支付回调消息已发送Kafka: orderSn={}", dto.getOrderSn());
        return Result.success("支付回调消息已发送");
    }

    /**
     * 查询支付状态
     */
    @GetMapping("/status/{orderSn}")
    public Result<Map<String, Object>> payStatus(@PathVariable String orderSn) {
        PayRecord record = payService.getByOrderSn(orderSn);
        if (record == null) {
            return Result.error(404, "支付记录不存在");
        }

        // 同时查询支付宝侧状态
        AlipayTradeQueryResponse alipayResp = alipayService.queryOrder(orderSn);

        Map<String, Object> result = new HashMap<>();
        result.put("payRecord", record);
        if (alipayResp != null && alipayResp.isSuccess()) {
            result.put("alipayStatus", alipayResp.getTradeStatus());
            result.put("alipayBuyerLogonId", alipayResp.getBuyerLogonId());
            result.put("alipayTotalAmount", alipayResp.getTotalAmount());
        }
        return Result.success(result);
    }

    /**
     * 主动查询并更新支付结果
     */
    @PostMapping("/sync/{orderSn}")
    public Result<String> syncPayStatus(@PathVariable String orderSn) {
        AlipayTradeQueryResponse resp = alipayService.queryOrder(orderSn);
        if (alipayService.isPaySuccess(resp)) {
            // 支付成功，发送回调消息处理
            PayCallbackDTO dto = new PayCallbackDTO();
            dto.setOrderSn(orderSn);
            dto.setTransactionId(resp.getTradeNo());
            dto.setStatus(1);
            dto.setPayChannel("ALIPAY");
            dto.setAmount(new BigDecimal(resp.getTotalAmount()));
            String jsonStr = JSONUtil.toJsonStr(dto);
            kafkaTemplate.send(PAY_TOPIC, orderSn, jsonStr);
            return Result.success("支付状态已同步: 支付成功");
        }
        return Result.success("支付状态: " + (resp != null ? resp.getTradeStatus() : "未知"));
    }
}
