package com.crystal.vshop.integration.gateway.payment.mock;

import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock 支付渠道网关（联调用，恒常驻兜底）
 * <p>
 * prepay 产出 mockPayNo（商户单号派生）；回调报文即 mockPayNo 本身，
 * 解析成功即视为支付成功——供全链路联调。
 */
@Slf4j
@Component
public class MockPayChannelGateway {

    private static final String MOCK_PAY_NO_PREFIX = "MOCKPAY-";

    public String prepay(PaymentOrderModel paymentOrder) {
        String mockPayNo = MOCK_PAY_NO_PREFIX + paymentOrder.getMerchantOrderId();
        log.info("[Mock 支付] 预支付完成. merchantOrderId={} mockPayNo={}",
                paymentOrder.getMerchantOrderId(), mockPayNo);
        return mockPayNo;
    }

    public NotifyResultEntity parseNotify(String payload) {
        // Mock 回调报文即 mockPayNo；前缀校验替代验签
        if (payload == null || !payload.startsWith(MOCK_PAY_NO_PREFIX)) {
            throw new IllegalArgumentException("Mock 回调报文非法: " + payload);
        }
        String merchantOrderId = payload.substring(MOCK_PAY_NO_PREFIX.length());
        return NotifyResultEntity.builder()
                .channelCode("mock")
                .merchantOrderId(merchantOrderId)
                .channelTradeNo(payload)
                .success(true)
                .build();
    }

    /**
     * Mock 退款：即时受理成功（联调链路用），渠道退款单号由商户退款单号派生
     */
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        String channelRefundNo = "MOCKREFUND-" + refundCommand.getOutRefundNo();
        log.info("[Mock 支付] 退款受理成功. outRefundNo={} outTradeNo={} amount={}",
                refundCommand.getOutRefundNo(), refundCommand.getOutTradeNo(), refundCommand.getRefundAmount());
        return RefundResultEntity.builder()
                .channelCode("mock")
                .outRefundNo(refundCommand.getOutRefundNo())
                .channelRefundNo(channelRefundNo)
                .success(true)
                .build();
    }

}
