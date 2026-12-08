package com.crystal.vshop.service.payment;

import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundNotifyEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;

import java.util.Map;

/**
 * 支付业务服务接口（独立支付域，对齐 ruoyi pay）
 */
public interface IPaymentService {

    /**
     * 创建支付单并发起渠道预支付（merchantOrderId 幂等：重复创建返回已有单）
     *
     * @param merchantOrderId 商户单号（= 订单号）
     * @param userId          用户
     * @param amount          金额（分）
     * @param channelCode     渠道编码
     * @return 支付单模型（含 prepayInfo）
     */
    PaymentOrderModel createPaymentOrder(String merchantOrderId, String userId, int amount, String channelCode);

    /**
     * 验签并解析渠道回调报文；验签失败抛 2202
     *
     * @param channelCode 渠道编码
     * @param payload     回调原始报文
     * @param headers     回调 HTTP 头（微信 V3 验签材料；可为 null）
     */
    NotifyResultEntity parseNotify(String channelCode, String payload, Map<String, String> headers);

    /**
     * 验签并解析渠道退款异步通知（微信退款终态回推）；验签失败抛 2202，
     * 无退款异步通知的渠道（mock/alipay 同步终态）抛 2203
     *
     * @param channelCode 渠道编码
     * @param payload     回调原始报文（微信退款通知 JSON body）
     * @param headers     回调 HTTP 头（微信 V3 验签材料）
     */
    RefundNotifyEntity parseRefundNotify(String channelCode, String payload, Map<String, String> headers);

    /**
     * 支付成功流转：WAITING → SUCCESS（幂等，重复回调返回 changed=false）
     */
    PaymentOrderModel markPaymentSuccess(String merchantOrderId, String channelTradeNo);

    /**
     * 按商户单号查支付单；不存在返回 null
     */
    PaymentOrderModel queryByMerchantOrderId(String merchantOrderId);

    /**
     * 恢复收银台：按商户单号取支付单（prepayInfo 落库值），待支付状态实时重新生成
     * 跳转支付链接（payUrl 不落库，每次唤起重签）。
     * 归属校验：userId 与支付单不符按不存在处理（防越权枚举）。
     *
     * @param merchantOrderId 商户单号（= 订单号）
     * @param requestUserId   当前登录用户
     */
    PaymentOrderModel refreshCashier(String merchantOrderId, String requestUserId);

    /**
     * 渠道退款（按渠道路由策略；未装配渠道回落 Mock）
     *
     * @param refundCommand 退款指令（outRefundNo 幂等）
     */
    RefundResultEntity refund(RefundCommandEntity refundCommand);

    /**
     * 主动查询渠道交易状态（回调不可达场景：沙箱联调/漏回调补偿）；
     * 交易成功返回 success=true + 渠道交易号；未成交 success=false；渠道不支持返回 null
     */
    NotifyResultEntity queryTradeStatus(String channelCode, String outTradeNo);

}
