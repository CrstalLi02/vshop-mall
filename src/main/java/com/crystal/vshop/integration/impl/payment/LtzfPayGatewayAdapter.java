package com.crystal.vshop.integration.impl.payment;

import com.crystal.vshop.integration.payment.ILtzfPayGatewayAdapter;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundNotifyEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.integration.gateway.payment.ltzf.LtzfPayChannelGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 蓝兔渠道网关端口实现（业务 port 只在 integration 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 LtzfPayChannelGateway 封装的 ltzf-sdk-java 模型收银能力，不含业务逻辑；
 * 激活条件 trade.pay.channel=ltzf（与业务策略、网关同条件装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "ltzf")
public class LtzfPayGatewayAdapter implements ILtzfPayGatewayAdapter {

    @Resource
    private LtzfPayChannelGateway ltzfPayChannelGateway;

    @Override
    public String prepay(PaymentOrderModel paymentOrder) {
        return ltzfPayChannelGateway.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload) {
        return ltzfPayChannelGateway.parseNotify(payload);
    }

    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return ltzfPayChannelGateway.refund(refundCommand);
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String payload) {
        return ltzfPayChannelGateway.parseRefundNotify(payload);
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        return ltzfPayChannelGateway.queryTradeStatus(outTradeNo);
    }
}
