package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.payment.IPaymentOrderRepository;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.vo.PaymentStatusEnumVO;
import com.crystal.vshop.mapper.PaymentOrderMapper;
import com.crystal.vshop.entity.PaymentOrderPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

/**
 * 统一支付单repository 实现（PO ↔ Entity 手写 builder 转换）
 */
@Slf4j
@Repository
public class PaymentOrderRepository implements IPaymentOrderRepository {

    @Resource
    private PaymentOrderMapper paymentOrderMapper;

    @Override
    public PaymentOrderModel saveOrder(PaymentOrderModel order) {
        try {
            paymentOrderMapper.insert(PaymentOrderPO.builder()
                    .merchantOrderId(order.getMerchantOrderId())
                    .userId(order.getUserId())
                    .amount(order.getAmount())
                    .channelCode(order.getChannelCode())
                    .status(order.getStatus().getCode())
                    .build());
        } catch (DuplicateKeyException e) {
            // merchantOrderId 唯一约束冲突：并发重复创建，幂等返回已有单
            log.info("支付单并发重复创建，幂等返回. merchantOrderId={}", order.getMerchantOrderId());
        }
        return queryByMerchantOrderId(order.getMerchantOrderId());
    }

    @Override
    public PaymentOrderModel queryByMerchantOrderId(String merchantOrderId) {
        return toModel(paymentOrderMapper.queryByMerchantOrderId(merchantOrderId));
    }

    @Override
    public void updatePrepayInfo(Long id, String channelCode, String prepayInfo) {
        paymentOrderMapper.updatePrepayInfo(id, channelCode, prepayInfo);
    }

    @Override
    public boolean updateStatusToSuccess(Long id, String channelTradeNo, java.util.Date payTime) {
        return paymentOrderMapper.updateStatusToSuccess(id, channelTradeNo, payTime) == 1;
    }

    // ---------------- 内部转换 ----------------

    private PaymentOrderModel toModel(PaymentOrderPO orderPO) {
        if (orderPO == null) {
            return null;
        }
        return PaymentOrderModel.builder()
                .id(orderPO.getId())
                .merchantOrderId(orderPO.getMerchantOrderId())
                .userId(orderPO.getUserId())
                .amount(orderPO.getAmount())
                .channelCode(orderPO.getChannelCode())
                .status(PaymentStatusEnumVO.valueOfCode(orderPO.getStatus()))
                .channelTradeNo(orderPO.getChannelTradeNo())
                .prepayInfo(orderPO.getPrepayInfo())
                .expireTime(orderPO.getExpireTime())
                .payTime(orderPO.getPayTime())
                .build();
    }

}
