package com.crystal.vshop.integration.impl.payment;

import com.crystal.vshop.integration.payment.IWechatPayGatewayAdapter;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.integration.gateway.payment.wechat.WechatPayChannelGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 微信渠道网关端口实现（业务 port 只在 integration 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 WechatPayChannelGateway 封装的微信支付 V3 能力，不含业务逻辑；
 * 激活条件 trade.pay.channel=wechat（与业务策略、网关同条件装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "wechat")
public class WechatPayGatewayAdapter implements IWechatPayGatewayAdapter {

    @Resource
    private WechatPayChannelGateway wechatPayChannelGateway;

    @Override
    public String prepay(PaymentOrderModel paymentOrder) {
        return wechatPayChannelGateway.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return wechatPayChannelGateway.parseNotify(payload, headers);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return wechatPayChannelGateway.refund(refundCommand);
    }

    @Override
    public com.crystal.vshop.model.payment.RefundNotifyEntity parseRefundNotify(
            String payload, Map<String, String> headers) {
        return wechatPayChannelGateway.parseRefundNotify(payload, headers);
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        return wechatPayChannelGateway.queryTradeStatus(outTradeNo);
    }
}
