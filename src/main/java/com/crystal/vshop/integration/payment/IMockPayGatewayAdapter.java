package com.crystal.vshop.integration.payment;

import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;

/**
 * Mock 渠道网关端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * Mock 渠道联调协议的外部能力出口，由 infrastructure/integration 委托 gateway 封装实现。
 */
public interface IMockPayGatewayAdapter {

    /**
     * 渠道预支付：返回预支付参数（mockPayNo）
     */
    String prepay(PaymentOrderModel paymentOrder);

    /**
     * 解析 Mock 渠道回调报文
     */
    NotifyResultEntity parseNotify(String payload);


    /**
     * 渠道退款（outRefundNo 幂等）；渠道拒绝/异常抛出由调用方留痕
     */
    RefundResultEntity refund(RefundCommandEntity refundCommand);
}
