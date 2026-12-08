package com.crystal.vshop.service.flow.trade.paynotify.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.trade.paynotify.AbstractPayNotifyFlowSupport;
import com.crystal.vshop.service.flow.trade.paynotify.factory.DefaultPayNotifyFlowFactory;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.PayNotifyCommandEntity;
import com.crystal.vshop.model.trade.OrderModel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 订单支付流转节点（trade 域）—— CREATED → PAID（业务模型幂等断言挡重复回调）
 */
@Slf4j
@Service("payNotifyUpdateOrderPaidNode")
public class UpdateOrderPaidNode extends AbstractPayNotifyFlowSupport {

    @Resource(name = "payNotifyPublishPaySuccessEventNode")
    private PublishPaySuccessEventNode publishPaySuccessEventNode;

    @Override
    protected NotifyResultEntity doApply(PayNotifyCommandEntity requestParameter,
                                         DefaultPayNotifyFlowFactory.DynamicContext dynamicContext) throws Exception {
        var notify = dynamicContext.getNotifyResult();
        var paymentOrder = dynamicContext.getPaymentOrder();

        OrderModel order = orderService.markOrderPaid(
                paymentOrder.getMerchantOrderId(),
                paymentOrder.getChannelCode(),
                paymentOrder.getMerchantOrderId(),
                "CHANNEL:" + paymentOrder.getChannelCode());
        dynamicContext.setOrder(order);
        log.info("支付回调-订单流转完成. orderNo={} status={}", order.getOrderNo(), order.getStatus().getDesc());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<PayNotifyCommandEntity, DefaultPayNotifyFlowFactory.DynamicContext, NotifyResultEntity> get(
            PayNotifyCommandEntity requestParameter, DefaultPayNotifyFlowFactory.DynamicContext dynamicContext) {
        return publishPaySuccessEventNode;
    }

}
