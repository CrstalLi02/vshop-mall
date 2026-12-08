package com.crystal.vshop.integration.payment;

import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;

/**
 * 支付宝渠道网关端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 支付宝开放平台能力出口（下单预支付 / 回调验签解析），
 * 由 infrastructure/integration 委托 AliPayChannelGateway 封装实现。
 */
public interface IAliPayGatewayAdapter {

    /**
     * 渠道预支付：返回预支付参数（prepay_id / 支付表单）
     */
    String prepay(PaymentOrderModel paymentOrder);

    /**
     * 跳转支付链接（alipay.trade.wap.pay）：返回完整收银台 URL（GET 模式 pageExecute 产物），
     * 浏览器/支付宝 App 点击直达支付页；与扫码（precreate）互为补充支付方式
     */
    String prepayPageUrl(PaymentOrderModel paymentOrder);

    /**
     * 验签并解析支付宝异步回调报文；验签失败抛 AppException（2202）
     */
    NotifyResultEntity parseNotify(String payload);


    /**
     * 渠道退款（outRefundNo 幂等）；渠道拒绝/异常抛出由调用方留痕
     */
    RefundResultEntity refund(RefundCommandEntity refundCommand);

    /**
     * 主动查询交易状态（alipay.trade.query）：TRADE_SUCCESS/FINISHED 返回 success=true；
     * 交易不存在等查询异常返回 success=false（不抛出，由调用方决定补偿动作）
     */
    NotifyResultEntity queryTradeStatus(String outTradeNo);
}
