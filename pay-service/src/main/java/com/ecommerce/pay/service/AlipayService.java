package com.ecommerce.pay.service;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.ecommerce.pay.config.AlipayConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 支付宝沙箱支付服务
 */
@Slf4j
@Service
public class AlipayService {

    @Resource
    private AlipayConfig alipayConfig;

    private AlipayClient alipayClient;

    @PostConstruct
    public void init() {
        this.alipayClient = new DefaultAlipayClient(
                alipayConfig.getGatewayUrl(),
                alipayConfig.getAppId(),
                alipayConfig.getPrivateKey(),
                "json",
                "UTF-8",
                alipayConfig.getAlipayPublicKey(),
                "RSA2"
        );
        log.info("支付宝客户端初始化完成, appId={}", alipayConfig.getAppId());
    }

    /**
     * 发起PC网页支付，返回支付页面表单HTML
     */
    public String pagePay(String orderSn, BigDecimal amount, String subject) {
        AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
        request.setNotifyUrl(alipayConfig.getNotifyUrl());
        request.setReturnUrl(alipayConfig.getReturnUrl());

        String bizContent = String.format(
                "{\"out_trade_no\":\"%s\",\"total_amount\":\"%.2f\",\"subject\":\"%s\",\"product_code\":\"FAST_INSTANT_TRADE_PAY\"}",
                orderSn, amount, subject);
        request.setBizContent(bizContent);

        try {
            String form = alipayClient.pageExecute(request).getBody();
            log.info("支付页面生成成功: orderSn={}", orderSn);
            return form;
        } catch (AlipayApiException e) {
            log.error("支付宝页面支付请求失败: orderSn={}", orderSn, e);
            throw new RuntimeException("支付请求失败: " + e.getErrMsg());
        }
    }

    /**
     * 验证支付宝异步通知签名
     */
    public boolean verifyNotify(Map<String, String> params) {
        try {
            boolean verified = AlipaySignature.rsaCheckV1(
                    params,
                    alipayConfig.getAlipayPublicKey(),
                    "UTF-8",
                    "RSA2"
            );
            log.info("支付宝通知签名验证: {}", verified ? "通过" : "失败");
            return verified;
        } catch (AlipayApiException e) {
            log.error("验签异常", e);
            return false;
        }
    }

    /**
     * 查询支付结果
     */
    public AlipayTradeQueryResponse queryOrder(String orderSn) {
        AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
        request.setBizContent("{\"out_trade_no\":\"" + orderSn + "\"}");
        try {
            AlipayTradeQueryResponse response = alipayClient.execute(request);
            log.info("支付查询: orderSn={}, tradeStatus={}", orderSn, response.getTradeStatus());
            return response;
        } catch (AlipayApiException e) {
            log.error("支付查询失败: orderSn={}", orderSn, e);
            return null;
        }
    }

    /**
     * 判断支付是否成功
     */
    public boolean isPaySuccess(AlipayTradeQueryResponse response) {
        return response != null && response.isSuccess()
                && ("TRADE_SUCCESS".equals(response.getTradeStatus())
                || "TRADE_FINISHED".equals(response.getTradeStatus()));
    }
}
