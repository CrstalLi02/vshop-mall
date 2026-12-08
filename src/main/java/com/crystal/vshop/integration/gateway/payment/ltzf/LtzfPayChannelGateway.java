package com.crystal.vshop.integration.gateway.payment.ltzf;

import cn.bugstack.ltzf.factory.Configuration;
import cn.bugstack.ltzf.factory.defaults.DefaultPayFactory;
import cn.bugstack.ltzf.payments.nativepay.NativePayService;
import cn.bugstack.ltzf.payments.nativepay.model.PrepayRequest;
import cn.bugstack.ltzf.payments.nativepay.model.PrepayResponse;
import cn.bugstack.ltzf.payments.nativepay.model.QueryOrderByOutTradeNoRequest;
import cn.bugstack.ltzf.payments.nativepay.model.QueryOrderByOutTradeNoResponse;
import cn.bugstack.ltzf.payments.nativepay.model.RefundOrderRequest;
import cn.bugstack.ltzf.payments.nativepay.model.RefundOrderResponse;
import cn.bugstack.ltzf.utils.SignUtils;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundNotifyEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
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
import java.util.Set;

/**
 * 蓝兔支付渠道网关（ltzf-sdk-java 封装实现）
 * <p>
 * 对接蓝兔支付模型收银平台（微信/支付宝扫码）：Native 扫码预支付（api/wxpay/native，
 * 返回微信原生 code_url 收款码内容）、MD5 签名回调验签解析（code=0 支付成功）、
 * 退款受理（api/wxpay/refund_order，终态由退款异步通知确认）与订单查询补偿。
 * 激活条件 trade.pay.channel=ltzf（渠道策略控制，未激活不装配）；
 * 凭据经环境变量注入（config/payment.yml 占位符）。
 * <p>
 * 商户号/商户密钥申请地址：https://www.ltzf.cn/?invite=sawsid
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "ltzf")
public class LtzfPayChannelGateway {

    /** 开发者应用 ID（蓝兔商户后台「开发者信息」） */
    @Value("${trade.pay.ltzf.app-id}")
    private String appId;

    /** 商户号（蓝兔商户后台「商户管理」） */
    @Value("${trade.pay.ltzf.mch-id}")
    private String mchId;

    /** 商户密钥 partnerKey（回调与下单签名共享密钥，泄露等同资金风险） */
    @Value("${trade.pay.ltzf.partner-key}")
    private String partnerKey;

    @Value("${trade.pay.ltzf.api-host:https://api.ltzf.cn/}")
    private String apiHost;

    /** 支付异步通知地址（必须外网可达，否则收不到回调） */
    @Value("${trade.pay.ltzf.notify-url:}")
    private String notifyUrl;

    /** 退款结果异步通知地址（蓝兔退款终态回推 /api/v1/payment/refund-notify/ltzf） */
    @Value("${trade.pay.ltzf.refund-notify-url:}")
    private String refundNotifyUrl;

    /** SDK 工厂无状态可复用（懒加载 + 双重检查） */
    private volatile NativePayService nativePayService;

    /**
     * 预支付下单：api/wxpay/native 扫码支付，返回微信原生收款码内容（code_url）
     */
    public String prepay(PaymentOrderModel paymentOrder) {
        try {
            PrepayRequest request = new PrepayRequest();
            request.setMchid(mchId);
            request.setOutTradeNo(paymentOrder.getMerchantOrderId());
            // 金额单位 分 → 元 两位小数（蓝兔 total_fee 单位为元）
            request.setTotalFee(BigDecimal.valueOf(paymentOrder.getAmount())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP).toPlainString());
            request.setBody(paymentOrder.getMerchantOrderId());
            request.setNotifyUrl(notifyUrl);

            PrepayResponse response = nativePayService().prepay(request);
            if (response == null || response.getCode() == null || response.getCode() != 0
                    || response.getData() == null || response.getData().getCodeUrl() == null) {
                log.error("[蓝兔] 预支付失败. merchantOrderId={} code={} msg={}",
                        paymentOrder.getMerchantOrderId(),
                        response == null ? "null" : response.getCode(),
                        response == null ? "null" : response.getMsg());
                throw new IllegalStateException("蓝兔支付预支付失败: "
                        + (response == null ? "空响应" : response.getMsg()));
            }
            log.info("[蓝兔] 预支付成功. merchantOrderId={} codeUrlLen={}",
                    paymentOrder.getMerchantOrderId(), response.getData().getCodeUrl().length());
            return response.getData().getCodeUrl();
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("[蓝兔] 预支付 SDK 异常. merchantOrderId={}", paymentOrder.getMerchantOrderId(), e);
            throw new IllegalStateException("蓝兔支付预支付 SDK 异常: " + e.getMessage(), e);
        }
    }

    /**
     * 异步通知验签与解析：MD5 签名验证 → code=0 支付成功 → 提取商户单号/渠道交易号
     * <p>
     * 蓝兔通知为 application/x-www-form-urlencoded 表单串；
     * 签名参与字段不含 sign 与 pay_channel/trade_type/success_time/attach/openid。
     */
    public NotifyResultEntity parseNotify(String payload) {
        Map<String, String> params = parseFormParams(payload);
        verifySign(params, NOTIFY_SIGN_EXCLUDE);

        String outTradeNo = params.get("out_trade_no");
        String payNo = params.get("pay_no");
        // 支付结果：0 成功 / 1 失败
        boolean success = "0".equals(params.get("code"));
        log.info("[蓝兔] 回调验签通过. outTradeNo={} payNo={} success={}", outTradeNo, payNo, success);

        return NotifyResultEntity.builder()
                .channelCode("ltzf")
                .merchantOrderId(outTradeNo)
                .channelTradeNo(payNo)
                .success(success)
                .build();
    }

    /**
     * 渠道退款：api/wxpay/refund_order 受理（out_refund_no 幂等）；
     * 受理成功（code=0）后终态由蓝兔退款异步通知确认（pendingNotify=true）
     */
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        try {
            RefundOrderRequest request = new RefundOrderRequest();
            request.setMchid(mchId);
            request.setOutTradeNo(refundCommand.getOutTradeNo());
            request.setOutRefundNo(refundCommand.getOutRefundNo());
            // 金额单位 分 → 元 两位小数（蓝兔 refund_fee 单位为元）
            request.setRefundFee(BigDecimal.valueOf(refundCommand.getRefundAmount())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP).toPlainString());
            request.setRefundDesc(refundCommand.getReason() == null ? "用户退款" : refundCommand.getReason());
            request.setNotifyUrl(refundNotifyUrl);

            RefundOrderResponse response = nativePayService().refundOrder(request);
            if (response == null || response.getCode() == null || response.getCode() != 0) {
                log.error("[蓝兔] 退款受理失败. outRefundNo={} outTradeNo={} code={} msg={}",
                        refundCommand.getOutRefundNo(), refundCommand.getOutTradeNo(),
                        response == null ? "null" : response.getCode(),
                        response == null ? "null" : response.getMsg());
                throw new IllegalStateException("蓝兔支付退款失败: "
                        + (response == null ? "空响应" : response.getMsg()));
            }
            log.info("[蓝兔] 退款受理成功. outRefundNo={} outTradeNo={} orderNo={}",
                    refundCommand.getOutRefundNo(), refundCommand.getOutTradeNo(),
                    response.getData() == null ? "n/a" : response.getData().getOrderNo());
            return RefundResultEntity.builder()
                    .channelCode("ltzf")
                    .outRefundNo(refundCommand.getOutRefundNo())
                    .channelRefundNo(response.getData() == null ? null : response.getData().getPayRefundNo())
                    .success(true)
                    // 蓝兔退款受理成功后异步终态由退款回调（code=0）确认推进
                    .pendingNotify(true)
                    .build();
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("[蓝兔] 退款 SDK 异常. outRefundNo={}", refundCommand.getOutRefundNo(), e);
            throw new IllegalStateException("蓝兔支付退款 SDK 异常: " + e.getMessage(), e);
        }
    }

    /**
     * 退款异步通知验签与解析：MD5 签名验证 → code=0 退款成功终态
     * <p>
     * 退款通知签名参与字段不含 sign 与 success_time。
     */
    public RefundNotifyEntity parseRefundNotify(String payload) {
        Map<String, String> params = parseFormParams(payload);
        verifySign(params, REFUND_SIGN_EXCLUDE);

        String outRefundNo = params.get("out_refund_no");
        // 退款结果：0 成功 / 1 失败
        boolean success = "0".equals(params.get("code"));
        log.info("[蓝兔] 退款回调验签通过. outRefundNo={} refundNo={} success={}",
                outRefundNo, params.get("refund_no"), success);

        return RefundNotifyEntity.builder()
                .channelCode("ltzf")
                .outRefundNo(outRefundNo)
                .channelRefundNo(params.get("refund_no"))
                .refundStatus(success ? "SUCCESS" : "ABNORMAL")
                .success(success)
                .errorMessage(success ? null : "蓝兔退款回调 code!=0")
                .build();
    }

    /**
     * 主动查询交易状态：api/wxpay/get_pay_order（回调不可达场景主动驱动闭环）
     * <p>
     * pay_status=1（已支付）视为支付成功；未支付/订单不存在等查询异常返回
     * success=false，不抛出（查询失败不代表未支付，由调用方决定补偿动作）。
     */
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        try {
            QueryOrderByOutTradeNoRequest request = new QueryOrderByOutTradeNoRequest();
            request.setMchid(mchId);
            request.setOutTradeNo(outTradeNo);

            QueryOrderByOutTradeNoResponse response = nativePayService().queryOrderByOutTradeNo(request);
            if (response == null || response.getCode() == null || response.getCode() != 0
                    || response.getData() == null) {
                log.info("[蓝兔] 交易查询未成交/查询失败. outTradeNo={} code={} msg={}",
                        outTradeNo,
                        response == null ? "null" : response.getCode(),
                        response == null ? "null" : response.getMsg());
                return NotifyResultEntity.builder()
                        .channelCode("ltzf")
                        .merchantOrderId(outTradeNo)
                        .success(false)
                        .build();
            }
            // 支付状态：0 未支付 / 1 已支付（pay_no 当支付状态为已支付时返回）
            boolean success = response.getData().getPayStatus() != null
                    && response.getData().getPayStatus() == 1;
            log.info("[蓝兔] 交易查询成功. outTradeNo={} payNo={} payStatus={} success={}",
                    outTradeNo, response.getData().getPayNo(),
                    response.getData().getPayStatus(), success);
            return NotifyResultEntity.builder()
                    .channelCode("ltzf")
                    .merchantOrderId(outTradeNo)
                    .channelTradeNo(response.getData().getPayNo())
                    .success(success)
                    .build();
        } catch (Exception e) {
            log.error("[蓝兔] 交易查询 SDK 异常. outTradeNo={}", outTradeNo, e);
            return NotifyResultEntity.builder()
                    .channelCode("ltzf")
                    .merchantOrderId(outTradeNo)
                    .success(false)
                    .build();
        }
    }

    private NativePayService nativePayService() {
        if (nativePayService == null) {
            synchronized (this) {
                if (nativePayService == null) {
                    nativePayService = new DefaultPayFactory(
                            new Configuration(appId, mchId, partnerKey)).nativePayService();
                }
            }
        }
        return nativePayService;
    }

    /**
     * MD5 签名验证：剔除 sign 与不参与签名的字段后按 SDK SignUtils 重算比对；
     * 失败直接拒绝（防伪造回调资金风险）
     */
    private void verifySign(Map<String, String> params, Set<String> excludeKeys) {
        String sign = params.get("sign");
        Map<String, String> toSign = new HashMap<>(params);
        toSign.remove("sign");
        excludeKeys.forEach(toSign::remove);
        String expected = SignUtils.createSign(toSign, partnerKey);
        if (sign == null || !expected.equals(sign)) {
            log.error("[蓝兔] 回调验签失败. outTradeNo={}", params.get("out_trade_no"));
            throw new IllegalStateException("蓝兔支付回调验签失败");
        }
    }

    /** 支付回调不参与签名的字段（官方文档「支付通知 API」） */
    private static final Set<String> NOTIFY_SIGN_EXCLUDE = Set.of(
            "pay_channel", "trade_type", "success_time", "attach", "openid");

    /** 退款回调不参与签名的字段（官方文档「退款通知 API」） */
    private static final Set<String> REFUND_SIGN_EXCLUDE = Set.of("success_time");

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

}
