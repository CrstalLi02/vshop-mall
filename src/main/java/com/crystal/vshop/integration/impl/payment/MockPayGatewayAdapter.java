package com.crystal.vshop.integration.impl.payment;

import com.crystal.vshop.integration.payment.IMockPayGatewayAdapter;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.integration.gateway.payment.mock.MockPayChannelGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock 渠道网关端口实现（业务 port 只在 integration 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 MockPayChannelGateway 封装的联调协议，不含业务逻辑。
 */
@Slf4j
@Component
public class MockPayGatewayAdapter implements IMockPayGatewayAdapter {

    @Resource
    private MockPayChannelGateway mockPayChannelGateway;

    @Override
    public String prepay(PaymentOrderModel paymentOrder) {
        return mockPayChannelGateway.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload) {
        return mockPayChannelGateway.parseNotify(payload);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return mockPayChannelGateway.refund(refundCommand);
    }
}
