package com.crystal.vshop.integration.gateway.payment.alipay;

import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePrecreateRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.request.AlipayTradeWapPayRequest;
import com.alipay.api.response.AlipayTradePrecreateResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.alipay.api.response.AlipayTradeRefundResponse;
import com.alipay.api.response.AlipayTradeWapPayResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 支付宝渠道网关（官方 SDK 真实实现）
 * <p>
 * 对接支付宝开放平台：当面付扫码预支付（alipay.trade.precreate，返回二维码串）、
 * 手机网站跳转支付（alipay.trade.wap.pay，返回收银台跳转 URL）、
 * 与异步通知 RSA2 验签解析（out_trade_no/trade_no/trade_status）。
 * 激活条件 trade.pay.channel=alipay（渠道策略控制，未激活不装配）；
 * 凭据经环境变量注入（config/payment.yml 占位符）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "alipay")
public class AliPayChannelGateway {

    @Value("${trade.pay.alipay.app-id}")
    private String appId;

    /** 应用私钥（PKCS8，环境变量注入，换行可用 \n 转义） */
    @Value("${trade.pay.alipay.private-key}")
    private String privateKey;

    /** 支付宝公钥（验签用，非应用公钥） */
    @Value("${trade.pay.alipay.alipay-public-key}")
    private String alipayPublicKey;

    @Value("${trade.pay.alipay.gateway-url:https://openapi.alipay.com/gateway.do}")
    private String gatewayUrl;

    /** 异步通知地址（必须外网可达，否则收不到回调） */
    @Value("${trade.pay.alipay.notify-url:}")
    private String notifyUrl;

    /** SDK 客户端无状态可复用（懒加载 + 双重检查） */
    private volatile AlipayClient client;

    /**
     * 预支付下单：alipay.trade.precreate 扫码支付，返回二维码串（prepayInfo 即收款码内容）
     */
    public String prepay(PaymentOrderModel paymentOrder) {
        try {
            AlipayTradePrecreateRequest request = new AlipayTradePrecreateRequest();
            request.setNotifyUrl(notifyUrl);

            // BizContent 用 JSON 组装（SDK 对象对嵌套字段支持更繁，金额单位 分 → 元 两位小数）
            String totalAmount = BigDecimal.valueOf(paymentOrder.getAmount())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP).toPlainString();
            request.setBizContent("{" +
                    "\"out_trade_no\":\"" + paymentOrder.getMerchantOrderId() + "\"," +
                    "\"total_amount\":\"" + totalAmount + "\"," +
                    "\"subject\":\"" + paymentOrder.getMerchantOrderId() + "\"" +
                    "}");

            AlipayTradePrecreateResponse response = client().execute(request);
            if (response == null || !response.isSuccess()) {
                log.error("[支付宝] 预支付失败. merchantOrderId={} code={} msg={} subMsg={}",
                        paymentOrder.getMerchantOrderId(),
                        response == null ? "null" : response.getCode(),
                        response == null ? "null" : response.getMsg(),
                        response == null ? "null" : response.getSubMsg());
                throw new IllegalStateException("支付宝预支付失败: "
                        + (response == null ? "空响应" : response.getSubMsg()));
            }
            log.info("[支付宝] 预支付成功. merchantOrderId={} qrCodeLen={}",
                    paymentOrder.getMerchantOrderId(), response.getQrCode().length());
            return response.getQrCode();
        } catch (AlipayApiException e) {
            log.error("[支付宝] 预支付 SDK 异常. merchantOrderId={}", paymentOrder.getMerchantOrderId(), e);
            throw new IllegalStateException("支付宝预支付 SDK 异常: " + e.getMessage(), e);
        }
    }

    /**
     * 跳转支付链接：alipay.trade.wap.pay 手机网站支付（GET 模式 pageExecute 产物为完整收银台 URL）
     * <p>
     * 浏览器点击跳转支付宝收银台（移动端唤起支付宝 App，桌面端展示收银台页面），
     * 与当面付扫码（precreate）互为补充支付方式；同一 out_trade_no 双入口不冲突（同一交易）。
     */
    public String prepayPageUrl(PaymentOrderModel paymentOrder) {
        try {
            String totalAmount = BigDecimal.valueOf(paymentOrder.getAmount())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP).toPlainString();
            AlipayTradeWapPayRequest request = new AlipayTradeWapPayRequest();
            request.setNotifyUrl(notifyUrl);
            request.setBizContent("{" +
                    "\"out_trade_no\":\"" + paymentOrder.getMerchantOrderId() + "\"," +
                    "\"total_amount\":\"" + totalAmount + "\"," +
                    "\"subject\":\"" + paymentOrder.getMerchantOrderId() + "\"," +
                    "\"product_code\":\"QUICK_WAP_WAY\"" +
                    "}");

            // GET 模式：getBody() 返回签名后的完整跳转 URL（非表单 HTML）
            AlipayTradeWapPayResponse response = client().pageExecute(request, "GET");
            if (response == null || !response.isSuccess() || response.getBody() == null) {
                log.error("[支付宝] wap.pay 下单失败. merchantOrderId={} code={} msg={} subMsg={}",
                        paymentOrder.getMerchantOrderId(),
                        response == null ? "null" : response.getCode(),
                        response == null ? "null" : response.getMsg(),
                        response == null ? "null" : response.getSubMsg());
                throw new IllegalStateException("支付宝 wap.pay 下单失败: "
                        + (response == null ? "空响应" : response.getSubMsg()));
            }
            log.info("[支付宝] wap.pay 下单成功. merchantOrderId={} urlLen={}",
                    paymentOrder.getMerchantOrderId(), response.getBody().length());
            return response.getBody();
        } catch (AlipayApiException e) {
            log.error("[支付宝] wap.pay SDK 异常. merchantOrderId={}", paymentOrder.getMerchantOrderId(), e);
            throw new IllegalStateException("支付宝 wap.pay SDK 异常: " + e.getMessage(), e);
        }
    }

    /**
     * 异步通知验签与解析：RSA2 验签（支付宝公钥）→ 校验 trade_status → 提取商户单号/渠道交易号
     * <p>
     * 支付宝通知为 application/x-www-form-urlencoded 表单串（异步通知协议）。
     */
    public NotifyResultEntity parseNotify(String payload) {
        Map<String, String> params = parseFormParams(payload);
        try {
            // RSA2 验签；失败直接拒绝（防伪造回调资金风险）
            boolean signVerified = AlipaySignature.rsaCheckV1(params, alipayPublicKey, "UTF-8", "RSA2");
            if (!signVerified) {
                log.error("[支付宝] 回调验签失败. outTradeNo={}", params.get("out_trade_no"));
                throw new IllegalStateException("支付宝回调验签失败");
            }

            String outTradeNo = params.get("out_trade_no");
            String tradeNo = params.get("trade_no");
            String tradeStatus = params.get("trade_status");
            // TRADE_SUCCESS / TRADE_FINISHED 均视为支付成功（后者支持退款后终态）
            boolean success = "TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus);
            log.info("[支付宝] 回调验签通过. outTradeNo={} tradeNo={} tradeStatus={} success={}",
                    outTradeNo, tradeNo, tradeStatus, success);

            return NotifyResultEntity.builder()
                    .channelCode("alipay")
                    .merchantOrderId(outTradeNo)
                    .channelTradeNo(tradeNo)
                    .success(success)
                    .build();
        } catch (AlipayApiException e) {
            log.error("[支付宝] 回调验签 SDK 异常", e);
            throw new IllegalStateException("支付宝回调验签异常: " + e.getMessage(), e);
        }
    }

    /**
     * 渠道退款：alipay.trade.refund 同步受理（out_request_no 即商户退款单号，幂等）
     */
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        try {
            String refundAmount = BigDecimal.valueOf(refundCommand.getRefundAmount())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP).toPlainString();
            AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();
            request.setBizContent("{" +
                    "\"out_trade_no\":\"" + refundCommand.getOutTradeNo() + "\"," +
                    "\"refund_amount\":\"" + refundAmount + "\"," +
                    "\"out_request_no\":\"" + refundCommand.getOutRefundNo() + "\"," +
                    "\"refund_reason\":\"" + (refundCommand.getReason() == null ? "用户退款" : refundCommand.getReason()) + "\"" +
                    "}");

            AlipayTradeRefundResponse response = client().execute(request);
            boolean success = response != null && response.isSuccess();
            log.info("[支付宝] 退款受理. outRefundNo={} outTradeNo={} amount={} success={} fundChange={}",
                    refundCommand.getOutRefundNo(), refundCommand.getOutTradeNo(), refundAmount,
                    success, success ? response.getFundChange() : "n/a");
            if (!success) {
                throw new IllegalStateException("支付宝退款失败: "
                        + (response == null ? "空响应" : response.getSubMsg()));
            }
            return RefundResultEntity.builder()
                    .channelCode("alipay")
                    .outRefundNo(refundCommand.getOutRefundNo())
                    .channelRefundNo(response.getTradeNo())
                    .success(true)
                    .build();
        } catch (AlipayApiException e) {
            log.error("[支付宝] 退款 SDK 异常. outRefundNo={}", refundCommand.getOutRefundNo(), e);
            throw new IllegalStateException("支付宝退款 SDK 异常: " + e.getMessage(), e);
        }
    }

    /**
     * 主动查询交易状态：alipay.trade.query（沙箱联调/漏回调补偿场景主动驱动闭环）
     * <p>
     * TRADE_SUCCESS / TRADE_FINISHED 视为支付成功；交易不存在（ACQ.TRADE_NOT_EXIST）
     * 等查询异常返回 success=false，不抛出（查询失败不代表未支付，由调用方决定补偿动作）。
     */
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
        request.setBizContent("{" +
                "\"out_trade_no\":\"" + outTradeNo + "\"" +
                "}");
        try {
            AlipayTradeQueryResponse response = client().execute(request);
            if (response == null || !response.isSuccess()) {
                log.info("[支付宝] 交易查询未成交/查询失败. outTradeNo={} code={} subMsg={}",
                        outTradeNo,
                        response == null ? "null" : response.getSubCode(),
                        response == null ? "null" : response.getSubMsg());
                return NotifyResultEntity.builder()
                        .channelCode("alipay")
                        .merchantOrderId(outTradeNo)
                        .success(false)
                        .build();
            }
            String tradeStatus = response.getTradeStatus();
            boolean success = "TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus);
            log.info("[支付宝] 交易查询成功. outTradeNo={} tradeNo={} tradeStatus={} success={}",
                    outTradeNo, response.getTradeNo(), tradeStatus, success);
            return NotifyResultEntity.builder()
                    .channelCode("alipay")
                    .merchantOrderId(outTradeNo)
                    .channelTradeNo(response.getTradeNo())
                    .success(success)
                    .build();
        } catch (AlipayApiException e) {
            log.error("[支付宝] 交易查询 SDK 异常. outTradeNo={}", outTradeNo, e);
            return NotifyResultEntity.builder()
                    .channelCode("alipay")
                    .merchantOrderId(outTradeNo)
                    .success(false)
                    .build();
        }
    }

    private AlipayClient client() {
        if (client == null) {
            synchronized (this) {
                if (client == null) {
                    client = new DefaultAlipayClient(gatewayUrl, appId, privateKey, "json",
                            "UTF-8", alipayPublicKey, "RSA2");
                }
            }
        }
        return client;
    }

    /**
     * 解析 form-urlencoded 表单串为参数 Map（值做 URL 解码，验签用原文 Map）
     */
    private Map<String, String> parseFormParams(String payload) {
        Map<String, String> params = new HashMap<>();
        if (payload == null || payload.isBlank()) {
            return params;
        }
        for (String pair : payload.split("&")) {
            int idx = pair.indexOf('=');
            if (idx <= 0) {
                continue;
            }
            String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
            String value = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
            params.put(key, value);
        }
        return params;
    }

}
