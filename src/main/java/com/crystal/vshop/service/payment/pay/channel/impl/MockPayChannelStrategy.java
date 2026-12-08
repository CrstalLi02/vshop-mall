package com.crystal.vshop.service.payment.pay.channel.impl;

import com.crystal.vshop.integration.payment.IMockPayGatewayAdapter;
import com.crystal.vshop.repository.payment.IPaymentOrderRepository;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundNotifyEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO;
import com.crystal.vshop.model.payment.vo.PaymentStatusEnumVO;
import com.crystal.vshop.service.payment.pay.channel.IPayChannelStrategy;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Mock 渠道策略（联调常驻兜底）
 * <p>
 * 业务策略接口 IPayChannelStrategy 的 Mock 实现，经 IMockPayGatewayAdapter
 * 触达 infrastructure 封装的联调协议；未配置真实渠道的环境（dev/test）
 * 由业务服务路由回落至此。
 */
@Slf4j
@Component
public class MockPayChannelStrategy implements IPayChannelStrategy {

    @Resource
    private IMockPayGatewayAdapter mockPayGatewayAdapter;

    @Resource
    private IPaymentOrderRepository paymentOrderRepository;

    @Override
    public PaymentChannelEnumVO channel() {
        return PaymentChannelEnumVO.MOCK;
    }

    @Override
    public String prepay(PaymentOrderModel paymentOrder) {
        return mockPayGatewayAdapter.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return mockPayGatewayAdapter.parseNotify(payload);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return mockPayGatewayAdapter.refund(refundCommand);
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers) {
        // Mock 退款为同步即时终态，无异步退款回调
        throw new AppException(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), "该渠道无退款异步通知");
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        // Mock 渠道无外部交易可查，改为查本地支付单状态：
        // 补偿「mock-pay 已成功但回调树中断」的场景（幂等可重入）；支付单不存在返回 null 表示不支持
        PaymentOrderModel payOrder = paymentOrderRepository.queryByMerchantOrderId(outTradeNo);
        if (payOrder == null) {
            return null;
        }
        return NotifyResultEntity.builder()
                .channelCode(PaymentChannelEnumVO.MOCK.getCode())
                .merchantOrderId(payOrder.getMerchantOrderId())
                .channelTradeNo(payOrder.getChannelTradeNo())
                .success(payOrder.getStatus() == PaymentStatusEnumVO.SUCCESS)
                .build();
    }
}
