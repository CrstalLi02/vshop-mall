package com.crystal.vshop.integration.gateway.payment.wechat;

import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.core.notification.RequestParam;
import com.wechat.pay.java.service.payments.model.Transaction;
import com.wechat.pay.java.service.payments.nativepay.model.Amount;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayRequest;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 微信支付渠道网关（官方 SDK V3 真实实现）
 * <p>
 * 对接微信支付 V3：Native 扫码下单（/v3/pay/transactions/native，返回 code_url）
 * 与异步通知验签（平台证书）+ AES-256-GCM 解密 resource。
 * 激活条件 trade.pay.channel=wechat（渠道策略控制，未激活不装配）；
 * 凭据经环境变量注入（config/payment.yml 占位符）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "wechat")
public class WechatPayChannelGateway {

    @Value("${trade.pay.wechat.mch-id}")
    private String mchId;

    /** 商户 API 证书序列号 */
    @Value("${trade.pay.wechat.mch-serial-no}")
    private String mchSerialNo;

    /** 商户 API 私钥（apiclient_key.pem 内容，环境变量注入，换行可用 \n 转义） */
    @Value("${trade.pay.wechat.private-key}")
    private String privateKey;

    /** APIv3 密钥（回调 resource 解密用） */
    @Value("${trade.pay.wechat.api-v3-key}")
    private String apiV3Key;

    /** 应用 AppID（公众号/小程序/开放平台，与下单商户号绑定） */
    @Value("${trade.pay.wechat.app-id}")
    private String appId;

    /** 异步通知地址（必须外网可达，否则收不到回调） */
    @Value("${trade.pay.wechat.notify-url:}")
    private String notifyUrl;

    /** 退款结果异步通知地址（微信退款终态回推；空则不传由渠道默认不通知） */
    @Value("${trade.pay.wechat.refund-notify-url:}")
    private String refundNotifyUrl;

    /** SDK 配置（含平台证书自动更新，进程内复用） */
    private volatile RSAAutoCertificateConfig config;

    /**
     * 预支付下单：Native 下单返回 code_url（prepayInfo 即二维码内容，前端生成收款码）
     */
    public String prepay(PaymentOrderModel paymentOrder) {
        PrepayRequest prepayRequest = new PrepayRequest();
        prepayRequest.setAppid(appId);
        prepayRequest.setMchid(mchId);
        prepayRequest.setDescription("订单支付-" + paymentOrder.getMerchantOrderId());
        prepayRequest.setOutTradeNo(paymentOrder.getMerchantOrderId());
        prepayRequest.setNotifyUrl(notifyUrl);

        Amount amount = new Amount();
        amount.setTotal(paymentOrder.getAmount());
        prepayRequest.setAmount(amount);

        PrepayResponse response = nativePayService().prepay(prepayRequest);
        log.info("[微信支付] Native 预支付成功. merchantOrderId={} codeUrlLen={}",
                paymentOrder.getMerchantOrderId(), response.getCodeUrl().length());
        return response.getCodeUrl();
    }

    /**
     * 异步通知验签与解析：平台证书验签（Wechatpay-Signature/Serial/Timestamp/Nonce 头）
     * + AES-256-GCM 解密 resource → Transaction（out_trade_no/transaction_id/trade_state）
     */
    public NotifyResultEntity parseNotify(String payload, java.util.Map<String, String> headers) {
        if (headers == null
                || isBlank(headers.get("Wechatpay-Timestamp"))
                || isBlank(headers.get("Wechatpay-Nonce"))
                || isBlank(headers.get("Wechatpay-Signature"))
                || isBlank(headers.get("Wechatpay-Serial"))) {
            log.error("[微信支付] 回调缺少验签必需头. hasHeaders={}", headers != null);
            throw new IllegalStateException("微信支付回调缺少 Wechatpay-* 验签头");
        }

        RequestParam requestParam = new RequestParam.Builder()
                .serialNumber(headers.get("Wechatpay-Serial"))
                .nonce(headers.get("Wechatpay-Nonce"))
                .signature(headers.get("Wechatpay-Signature"))
                .timestamp(headers.get("Wechatpay-Timestamp"))
                .body(payload)
                .build();

        // 验签失败/解密失败抛 ServiceException 或 IllegalArgumentException，由 Trigger 收口拒绝
        Transaction transaction = notificationParser().parse(requestParam, Transaction.class);

        String outTradeNo = transaction.getOutTradeNo();
        String transactionId = transaction.getTransactionId();
        boolean success = transaction.getTradeState() == Transaction.TradeStateEnum.SUCCESS;
        log.info("[微信支付] 回调验签解密通过. outTradeNo={} transactionId={} tradeState={}",
                outTradeNo, transactionId, transaction.getTradeState());

        return NotifyResultEntity.builder()
                .channelCode("wechat")
                .merchantOrderId(outTradeNo)
                .channelTradeNo(transactionId)
                .success(success)
                .build();
    }

    private com.wechat.pay.java.service.payments.nativepay.NativePayService nativePayService() {
        return new com.wechat.pay.java.service.payments.nativepay.NativePayService.Builder()
                .config(config())
                .build();
    }

    /**
     * 渠道退款：/v3/refund/domestic/refunds 受理（out_refund_no 幂等）；
     * 微信退款为异步终态，受理成功即返回（ABNORMAL/CLOSED 状态按失败抛出，由调用方留痕重试）
     */
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        com.wechat.pay.java.service.refund.model.CreateRequest createRequest =
                new com.wechat.pay.java.service.refund.model.CreateRequest();
        createRequest.setOutTradeNo(refundCommand.getOutTradeNo());
        createRequest.setOutRefundNo(refundCommand.getOutRefundNo());
        createRequest.setReason(refundCommand.getReason() == null ? "用户退款" : refundCommand.getReason());

        com.wechat.pay.java.service.refund.model.AmountReq amountReq =
                new com.wechat.pay.java.service.refund.model.AmountReq();
        amountReq.setRefund(refundCommand.getRefundAmount().longValue());
        amountReq.setTotal(refundCommand.getRefundAmount().longValue());
        amountReq.setCurrency("CNY");
        createRequest.setAmount(amountReq);
        // 退款终态异步通知：受理（PROCESSING）后由渠道回推 REFUND.SUCCESS/ABNORMAL/CLOSED
        if (refundNotifyUrl != null && !refundNotifyUrl.isBlank()) {
            createRequest.setNotifyUrl(refundNotifyUrl);
        }

        try {
            com.wechat.pay.java.service.refund.model.Refund refund =
                    refundService().create(createRequest);
            String status = String.valueOf(refund.getStatus());
            // SUCCESS/PROCESSING 视为受理成功；PROCESSING 为异步终态未达，等退款回调推进
            boolean accepted = "SUCCESS".equals(status) || "PROCESSING".equals(status);
            boolean pendingNotify = accepted && "PROCESSING".equals(status);
            log.info("[微信支付] 退款受理. outRefundNo={} outTradeNo={} amount={} status={} refundId={} pendingNotify={}",
                    refundCommand.getOutRefundNo(), refundCommand.getOutTradeNo(),
                    refundCommand.getRefundAmount(), status, refund.getRefundId(), pendingNotify);
            if (!accepted) {
                throw new IllegalStateException("微信退款受理未通过: status=" + status);
            }
            return RefundResultEntity.builder()
                    .channelCode("wechat")
                    .outRefundNo(refundCommand.getOutRefundNo())
                    .channelRefundNo(refund.getRefundId())
                    .success(true)
                    .pendingNotify(pendingNotify)
                    .build();
        } catch (com.wechat.pay.java.core.exception.ServiceException e) {
            log.error("[微信支付] 退款被拒绝. outRefundNo={} code={} message={}",
                    refundCommand.getOutRefundNo(), e.getErrorCode(), e.getErrorMessage());
            throw new IllegalStateException("微信退款被拒绝: " + e.getErrorMessage(), e);
        }
    }

    /**
     * 退款异步通知验签与解析：平台证书验签（Wechatpay-* 头）+ AES-GCM 解密 resource
     * → Refund（out_refund_no/refund_id/refund_status）。
     * refund_status：SUCCESS=退款到账；ABNORMAL/CLOSED=退款失败（可重新申请）；PROCESSING=退款中。
     */
    public com.crystal.vshop.model.payment.RefundNotifyEntity parseRefundNotify(
            String payload, java.util.Map<String, String> headers) {
        if (headers == null
                || isBlank(headers.get("Wechatpay-Timestamp"))
                || isBlank(headers.get("Wechatpay-Nonce"))
                || isBlank(headers.get("Wechatpay-Signature"))
                || isBlank(headers.get("Wechatpay-Serial"))) {
            log.error("[微信支付] 退款回调缺少验签必需头. hasHeaders={}", headers != null);
            throw new IllegalStateException("微信退款回调缺少 Wechatpay-* 验签头");
        }

        RequestParam requestParam = new RequestParam.Builder()
                .serialNumber(headers.get("Wechatpay-Serial"))
                .nonce(headers.get("Wechatpay-Nonce"))
                .signature(headers.get("Wechatpay-Signature"))
                .timestamp(headers.get("Wechatpay-Timestamp"))
                .body(payload)
                .build();

        // resource 类型 REFUND → 退款通知模型（同平台证书验签体系）
        com.wechat.pay.java.service.refund.model.Refund refund =
                notificationParser().parse(requestParam, com.wechat.pay.java.service.refund.model.Refund.class);

        String outRefundNo = refund.getOutRefundNo();
        String refundStatus = String.valueOf(refund.getStatus());
        boolean success = "SUCCESS".equals(refundStatus);
        log.info("[微信支付] 退款回调验签解密通过. outRefundNo={} refundId={} refundStatus={}",
                outRefundNo, refund.getRefundId(), refundStatus);

        return com.crystal.vshop.model.payment.RefundNotifyEntity.builder()
                .channelCode("wechat")
                .outRefundNo(outRefundNo)
                .channelRefundNo(refund.getRefundId())
                .refundStatus(refundStatus)
                .success(success)
                .errorMessage(success ? null : "微信退款终态失败: " + refundStatus)
                .build();
    }

    private com.wechat.pay.java.service.refund.RefundService refundService() {
        return new com.wechat.pay.java.service.refund.RefundService.Builder()
                .config(config())
                .build();
    }

    /**
     * 主动查询交易状态：/v3/pay/transactions/out-trade-no/{outTradeNo}（漏回调补偿场景主动驱动闭环）
     * <p>
     * SUCCESS 视为支付成功；订单不存在（NOT_FOUND）等异常返回 success=false，不抛出。
     */
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        com.wechat.pay.java.service.payments.nativepay.model.QueryOrderByOutTradeNoRequest queryRequest =
                new com.wechat.pay.java.service.payments.nativepay.model.QueryOrderByOutTradeNoRequest();
        queryRequest.setMchid(mchId);
        queryRequest.setOutTradeNo(outTradeNo);
        try {
            com.wechat.pay.java.service.payments.model.Transaction transaction =
                    nativePayService().queryOrderByOutTradeNo(queryRequest);
            boolean success = transaction.getTradeState() == Transaction.TradeStateEnum.SUCCESS;
            log.info("[微信支付] 交易查询. outTradeNo={} transactionId={} tradeState={}",
                    outTradeNo, transaction.getTransactionId(), transaction.getTradeState());
            return NotifyResultEntity.builder()
                    .channelCode("wechat")
                    .merchantOrderId(outTradeNo)
                    .channelTradeNo(transaction.getTransactionId())
                    .success(success)
                    .build();
        } catch (com.wechat.pay.java.core.exception.ServiceException e) {
            log.info("[微信支付] 交易查询未成交/查询失败. outTradeNo={} code={}", outTradeNo, e.getErrorCode());
            return NotifyResultEntity.builder()
                    .channelCode("wechat")
                    .merchantOrderId(outTradeNo)
                    .success(false)
                    .build();
        }
    }

    private NotificationParser notificationParser() {
        return new NotificationParser(config());
    }

    private RSAAutoCertificateConfig config() {
        if (config == null) {
            synchronized (this) {
                if (config == null) {
                    config = new RSAAutoCertificateConfig.Builder()
                            .merchantId(mchId)
                            // PEM 内容注入（环境变量换行 \n 转义）；本地文件场景可用 privateKeyFromPath
                            .privateKey(privateKey)
                            .merchantSerialNumber(mchSerialNo)
                            .apiV3Key(apiV3Key)
                            .build();
                }
            }
        }
        return config;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

}
