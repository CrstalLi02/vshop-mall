package com.crystal.vshop.integration.impl.payment;

import com.crystal.vshop.integration.payment.IAliPayGatewayAdapter;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.integration.gateway.payment.alipay.AliPayChannelGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 支付宝渠道网关端口实现（业务 port 只在 integration 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 AliPayChannelGateway 封装的支付宝开放平台能力，不含业务逻辑；
 * 激活条件 trade.pay.channel=alipay（与业务策略、网关同条件装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "alipay")
public class AliPayGatewayAdapter implements IAliPayGatewayAdapter {

    @Resource
    private AliPayChannelGateway aliPayChannelGateway;

    @Override
    public String prepay(PaymentOrderModel paymentOrder) {
        return aliPayChannelGateway.prepay(paymentOrder);
    }

    @Override
    public String prepayPageUrl(PaymentOrderModel paymentOrder) {
        return aliPayChannelGateway.prepayPageUrl(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload) {
        return aliPayChannelGateway.parseNotify(payload);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return aliPayChannelGateway.refund(refundCommand);
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        return aliPayChannelGateway.queryTradeStatus(outTradeNo);
    }
}
