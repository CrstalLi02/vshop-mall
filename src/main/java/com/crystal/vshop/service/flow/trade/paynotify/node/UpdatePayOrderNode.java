package com.crystal.vshop.service.flow.trade.paynotify.node;

import jakarta.annotation.Resource;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import com.crystal.vshop.service.flow.trade.paynotify.AbstractPayNotifyFlowSupport;
import jakarta.annotation.Resource;
import com.crystal.vshop.service.flow.trade.paynotify.factory.DefaultPayNotifyFlowFactory;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.payment.PayNotifyCommandEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 支付单流转节点（payment 域）—— WAITING → SUCCESS（业务模型幂等断言 + repository条件更新双保险）
 */
@Slf4j
@Service("payNotifyUpdatePayOrderNode")
public class UpdatePayOrderNode extends AbstractPayNotifyFlowSupport {

    @Resource(name = "payNotifyUpdateOrderPaidNode")
    private UpdateOrderPaidNode updateOrderPaidNode;

    @Override
    protected NotifyResultEntity doApply(PayNotifyCommandEntity requestParameter,
                                         DefaultPayNotifyFlowFactory.DynamicContext dynamicContext) throws Exception {
        NotifyResultEntity notify = dynamicContext.getNotifyResult();
        PaymentOrderModel paymentOrder = paymentService.markPaymentSuccess(
                notify.getMerchantOrderId(), notify.getChannelTradeNo());
        dynamicContext.setPaymentOrder(paymentOrder);
        log.info("支付回调-支付单流转完成. merchantOrderId={}", notify.getMerchantOrderId());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<PayNotifyCommandEntity, DefaultPayNotifyFlowFactory.DynamicContext, NotifyResultEntity> get(
            PayNotifyCommandEntity requestParameter, DefaultPayNotifyFlowFactory.DynamicContext dynamicContext) {
        return updateOrderPaidNode;
    }

}
