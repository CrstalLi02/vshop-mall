package com.crystal.vshop.service.payment.pay.channel.impl;

import com.crystal.vshop.integration.payment.ILtzfPayGatewayAdapter;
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
 * 蓝兔支付渠道策略
 * <p>
 * 业务策略接口 IPayChannelStrategy 的蓝兔支付实现，经 ILtzfPayGatewayAdapter
 * 触达 infrastructure 封装的 ltzf-sdk-java 模型收银能力（微信/支付宝扫码）；
 * 激活条件 trade.pay.channel=ltzf（渠道策略配置化，未激活不装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "ltzf")
public class LtzfPayChannelStrategy implements IPayChannelStrategy {

    @Resource
    private ILtzfPayGatewayAdapter ltzfPayGatewayAdapter;

    @Override
    public PaymentChannelEnumVO channel() {
        return PaymentChannelEnumVO.LTZF;
    }

    @Override
    public String prepay(PaymentOrderModel paymentOrder) {
        return ltzfPayGatewayAdapter.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return ltzfPayGatewayAdapter.parseNotify(payload);
    }

    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return ltzfPayGatewayAdapter.refund(refundCommand);
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers) {
        return ltzfPayGatewayAdapter.parseRefundNotify(payload);
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        return ltzfPayGatewayAdapter.queryTradeStatus(outTradeNo);
    }
}
