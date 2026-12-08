package com.crystal.vshop.integration.impl.payment;

import com.crystal.vshop.integration.payment.IXunhuPayGatewayAdapter;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.integration.gateway.payment.xunhupay.XunhuPayChannelGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 虎皮椒渠道网关端口实现（业务 port 只在 integration 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 XunhuPayChannelGateway 封装的虎皮椒 V3 HTTP 协议收银能力，不含业务逻辑；
 * 激活条件 trade.pay.channel=xunhupay（与业务策略、网关同条件装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "xunhupay")
public class XunhuPayGatewayAdapter implements IXunhuPayGatewayAdapter {

    @Resource
    private XunhuPayChannelGateway xunhuPayChannelGateway;

    @Override
    public String prepay(PaymentOrderModel paymentOrder) {
        return xunhuPayChannelGateway.prepay(paymentOrder);
    }

    @Override
    public String payUrl(PaymentOrderModel paymentOrder) {
        return xunhuPayChannelGateway.payUrl(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload) {
        return xunhuPayChannelGateway.parseNotify(payload);
    }
}
