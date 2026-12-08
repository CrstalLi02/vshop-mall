package com.crystal.vshop.service.payment.pay.channel.impl;

import com.crystal.vshop.integration.payment.IWechatPayGatewayAdapter;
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
 * 微信渠道策略
 * <p>
 * 业务策略接口 IPayChannelStrategy 的微信实现，经 IWechatPayGatewayAdapter
 * 触达 infrastructure 封装的微信支付 V3 能力；
 * 激活条件 trade.pay.channel=wechat（渠道策略配置化，未激活不装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "wechat")
public class WechatPayChannelStrategy implements IPayChannelStrategy {

    @Resource
    private IWechatPayGatewayAdapter wechatPayGatewayAdapter;

    @Override
    public PaymentChannelEnumVO channel() {
        return PaymentChannelEnumVO.WECHAT;
    }

    @Override
    public String prepay(PaymentOrderModel paymentOrder) {
        return wechatPayGatewayAdapter.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return wechatPayGatewayAdapter.parseNotify(payload, headers);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return wechatPayGatewayAdapter.refund(refundCommand);
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers) {
        return wechatPayGatewayAdapter.parseRefundNotify(payload, headers);
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        return wechatPayGatewayAdapter.queryTradeStatus(outTradeNo);
    }
}
