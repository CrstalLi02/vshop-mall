package com.crystal.vshop.service.payment.pay.channel.impl;

import com.crystal.vshop.integration.payment.IAliPayGatewayAdapter;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundNotifyEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO;
import com.crystal.vshop.service.payment.pay.channel.IPayChannelStrategy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 支付宝渠道策略
 * <p>
 * 业务策略接口 IPayChannelStrategy 的支付宝实现，经 IAliPayGatewayAdapter
 * 触达 infrastructure 封装的支付宝开放平台能力；
 * 激活条件 trade.pay.channel=alipay（渠道策略配置化，未激活不装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "alipay")
public class AliPayChannelStrategy implements IPayChannelStrategy {

    @Resource
    private IAliPayGatewayAdapter aliPayGatewayAdapter;

    @Override
    public PaymentChannelEnumVO channel() {
        return PaymentChannelEnumVO.ALIPAY;
    }

    @Override
    public String prepay(PaymentOrderModel paymentOrder) {
        return aliPayGatewayAdapter.prepay(paymentOrder);
    }

    @Override
    public String payUrl(PaymentOrderModel paymentOrder) {
        return aliPayGatewayAdapter.prepayPageUrl(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return aliPayGatewayAdapter.parseNotify(payload);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return aliPayGatewayAdapter.refund(refundCommand);
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers) {
        // 支付宝退款为同步受理（alipay.trade.refund 响应即终态），无异步退款回调
        throw new com.crystal.vshop.common.exception.AppException(
                com.crystal.vshop.common.enums.ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), "该渠道无退款异步通知");
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        return aliPayGatewayAdapter.queryTradeStatus(outTradeNo);
    }
}
