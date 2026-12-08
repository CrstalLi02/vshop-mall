package com.crystal.vshop.integration.impl.agent;

import com.crystal.vshop.integration.agent.IPaymentQueryAdapter;
import com.crystal.vshop.model.agent.PaymentViewEntity;
import com.crystal.vshop.repository.payment.IPaymentOrderRepository;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 支付查询 Port 实现（agent 域客服工具 → payment 域repository）
 * <p>
 * 委托 payment 域repository 接口查询并转换为 agent 域视图对象；
 * 归属校验由调用方（先查订单归属取 merchantOrderId）保证。
 */
@Component
public class PaymentQueryAdapter implements IPaymentQueryAdapter {

    @Resource
    private IPaymentOrderRepository paymentOrderRepository;

    @Override
    public PaymentViewEntity queryByMerchantOrderId(String merchantOrderId) {
        PaymentOrderModel payment = paymentOrderRepository.queryByMerchantOrderId(merchantOrderId);
        if (null == payment) {
            return null;
        }
        return PaymentViewEntity.builder()
                .merchantOrderId(payment.getMerchantOrderId())
                .statusDesc(payment.getStatus() == null ? "未知" : payment.getStatus().getDesc())
                .channelCode(payment.getChannelCode())
                .amount(payment.getAmount())
                .payTime(payment.getPayTime())
                .build();
    }

}
