package com.crystal.vshop.integration.gateway.payment.xunhupay;

import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * 虎皮椒支付渠道网关（官方 V3 HTTP 协议直连封装，OkHttp 实现）
 * <p>
 * 对接虎皮椒模型收银平台（微信/支付宝）：发起付款 payment/do.html（POST JSON，
 * 返回 PC 扫码 url_qrcode 与手机端跳转 url）、MD5 签名回调验签解析（form 表单，
 * status=OD 已支付）。签名规则：参数按 ASCII 升序、空值不参与、key=value 用 & 拼接、
 * 末尾直接拼 APPSECRET 后 MD5（32 位小写）；回调验签时 hash 参数不参与签名。
 * 激活条件 trade.pay.channel=xunhupay（渠道策略控制，未激活不装配）；
 * 凭据经环境变量注入（config/payment.yml 占位符）。
 * <p>
 * 官方文档：https://www.xunhupay.com/doc/api/pay.html
 * 申请地址：https://www.xunhupay.com/
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "xunhupay")
public class XunhuPayChannelGateway {

    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");

    /** 发起付款接口路径（拼 apiHost） */
    private static final String PAYMENT_DO_PATH = "/payment/do.html";

    /** APPID（虎皮椒商户后台「支付渠道管理 → 我的支付渠道」） */
    @Value("${trade.pay.xunhupay.app-id}")
    private String appId;

    /** APPSECRET（下单与回调 MD5 签名共享密钥，泄露等同资金风险） */
    @Value("${trade.pay.xunhupay.app-secret}")
    private String appSecret;

    /** API 根地址（默认正式环境，备用平台 api.dpweixin.com 可覆盖） */
    @Value("${trade.pay.xunhupay.api-host:https://api.xunhupay.com}")
    private String apiHost;

    /** 支付异步通知地址（必须外网可达，否则收不到回调） */
    @Value("${trade.pay.xunhupay.notify-url:}")
    private String notifyUrl;

    /** 支付成功跳转地址（可选，渠道支付完成后引导用户跳转） */
    @Value("${trade.pay.xunhupay.return-url:}")
    private String returnUrl;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 发起付款：payment/do.html POST JSON，返回 PC 端收款二维码地址（url_qrcode）
     */
    public String prepay(PaymentOrderModel paymentOrder) {
        return requestPayment(paymentOrder).urlQrcode();
    }

    /**
     * 手机端跳转支付链接：payment/do.html POST JSON，返回收银台跳转 URL（url）
     */
    public String payUrl(PaymentOrderModel paymentOrder) {
        return requestPayment(paymentOrder).payUrl();
    }

    /**
     * 异步通知验签与解析：MD5 签名验证（hash 不参与签名）→ status=OD 支付成功
     * → 提取商户单号/渠道交易号（transaction_id 为支付平台内部订单号）
     * <p>
     * 虎皮椒通知为 application/x-www-form-urlencoded 表单串；
     * 订单状态：OD 已支付 / CD 已退款 / RD 退款中 / UD 退款失败。
     */
    public NotifyResultEntity parseNotify(String payload) {
        Map<String, String> params = parseFormParams(payload);
        verifySign(params);

        String outTradeNo = params.get("trade_order_id");
        String transactionId = params.get("transaction_id");
        // 支付结果：OD 已支付为成功，其余（CD/RD/UD 及未知状态）均非支付成功
        boolean success = "OD".equals(params.get("status"));
        log.info("[虎皮椒] 回调验签通过. outTradeNo={} transactionId={} status={} success={}",
                outTradeNo, transactionId, params.get("status"), success);

        return NotifyResultEntity.builder()
                .channelCode("xunhupay")
                .merchantOrderId(outTradeNo)
                .channelTradeNo(transactionId)
                .success(success)
                .build();
    }

    /**
     * 下单公共逻辑：组参签名 → POST JSON → 校验 errcode=0/errmsg=success! → 提取双链接
     */
    private PaymentLink requestPayment(PaymentOrderModel paymentOrder) {
        try {
            Map<String, String> params = buildBaseParams();
            params.put("trade_order_id", paymentOrder.getMerchantOrderId());
            // 金额单位 分 → 元 两位小数（虎皮椒 total_fee 单位为元）
            params.put("total_fee", BigDecimal.valueOf(paymentOrder.getAmount())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP).toPlainString());
            // 订单标题（≤127 字符，不含 % 与表情；对齐蓝兔实现以商户单号代之）
            params.put("title", paymentOrder.getMerchantOrderId());
            params.put("notify_url", notifyUrl);
            if (returnUrl != null && !returnUrl.isBlank()) {
                params.put("return_url", returnUrl);
            }
            params.put("hash", sign(params));

            Request request = new Request.Builder()
                    .url(apiHost + PAYMENT_DO_PATH)
                    .post(RequestBody.create(JSON_MEDIA_TYPE, objectMapper.writeValueAsString(params)))
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                String body = response.body() == null ? null : response.body().string();
                if (!response.isSuccessful() || body == null || body.isBlank()) {
                    log.error("[虎皮椒] 预支付 HTTP 异常. merchantOrderId={} httpStatus={}",
                            paymentOrder.getMerchantOrderId(), response.code());
                    throw new IllegalStateException("虎皮椒支付预支付失败: HTTP " + response.code());
                }
                JsonNode root = objectMapper.readTree(body);
                int errcode = root.path("errcode").asInt(-1);
                String errmsg = root.path("errmsg").asText("");
                if (errcode != 0 || !"success!".equals(errmsg)) {
                    log.error("[虎皮椒] 预支付失败. merchantOrderId={} errcode={} errmsg={}",
                            paymentOrder.getMerchantOrderId(), errcode, errmsg);
                    throw new IllegalStateException("虎皮椒支付预支付失败: " + errmsg);
                }
                String urlQrcode = root.path("url_qrcode").asText(null);
                String payUrl = root.path("url").asText(null);
                if (urlQrcode == null || urlQrcode.isBlank()) {
                    log.error("[虎皮椒] 预支付响应缺失收款码. merchantOrderId={}", paymentOrder.getMerchantOrderId());
                    throw new IllegalStateException("虎皮椒支付预支付失败: 响应缺失 url_qrcode");
                }
                log.info("[虎皮椒] 预支付成功. merchantOrderId={} urlQrcodeLen={} hasPayUrl={}",
                        paymentOrder.getMerchantOrderId(), urlQrcode.length(), payUrl != null);
                return new PaymentLink(urlQrcode, payUrl);
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("[虎皮椒] 预支付请求异常. merchantOrderId={}", paymentOrder.getMerchantOrderId(), e);
            throw new IllegalStateException("虎皮椒支付预支付请求异常: " + e.getMessage(), e);
        }
    }

    /**
     * 公共必填参数：version/appid/time(秒级)/nonce_str
     */
    private Map<String, String> buildBaseParams() {
        Map<String, String> params = new HashMap<>();
        params.put("version", "1.1");
        params.put("appid", appId);
        params.put("time", String.valueOf(System.currentTimeMillis() / 1000));
        params.put("nonce_str", UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        return params;
    }

    /**
     * 签名：参数按 ASCII 升序、空值与 hash 不参与、key=value 用 & 拼接、末尾直接拼 APPSECRET、MD5 32 位小写
     */
    private String sign(Map<String, String> params) {
        TreeMap<String, String> sorted = new TreeMap<>();
        params.forEach((k, v) -> {
            if (v != null && !v.isEmpty()) {
                sorted.put(k, v);
            }
        });
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sorted.entrySet()) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        sb.append(appSecret);
        return DigestUtils.md5DigestAsHex(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 回调 MD5 签名验证：剔除 hash 后按同规则重算比对；
     * 失败直接拒绝（防伪造回调资金风险）
     */
    private void verifySign(Map<String, String> params) {
        String sign = params.get("hash");
        Map<String, String> toSign = new HashMap<>(params);
        toSign.remove("hash");
        String expected = sign(toSign);
        if (sign == null || !expected.equals(sign.toLowerCase())) {
            log.error("[虎皮椒] 回调验签失败. trade_order_id={}", params.get("trade_order_id"));
            throw new IllegalStateException("虎皮椒支付回调验签失败");
        }
    }

    /**
     * 解析 form-urlencoded 表单串为参数 Map（值做 URL 解码）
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

    /**
     * 下单响应双链接（PC 扫码 / 手机端跳转）
     */
    private record PaymentLink(String urlQrcode, String payUrl) {
    }
}
