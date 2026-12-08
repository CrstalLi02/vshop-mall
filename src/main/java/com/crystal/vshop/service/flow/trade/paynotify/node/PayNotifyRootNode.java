package com.crystal.vshop.service.flow.trade.paynotify.node;

import jakarta.annotation.Resource;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import com.crystal.vshop.service.flow.trade.paynotify.AbstractPayNotifyFlowSupport;
import jakarta.annotation.Resource;
import com.crystal.vshop.service.flow.trade.paynotify.factory.DefaultPayNotifyFlowFactory;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.payment.PayNotifyCommandEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 支付回调根节点 —— 验签并解析渠道报文（验签收口 payment 域/gateway）
 */
@Slf4j
@Service("payNotifyRootNode")
public class PayNotifyRootNode extends AbstractPayNotifyFlowSupport {

    @Resource(name = "payNotifyUpdatePayOrderNode")
    private UpdatePayOrderNode updatePayOrderNode;

    @Override
    protected NotifyResultEntity doApply(PayNotifyCommandEntity requestParameter,
                                         DefaultPayNotifyFlowFactory.DynamicContext dynamicContext) throws Exception {
        // 验签 + 报文解析（失败抛 2202 由 Trigger 统一收口，渠道会重试）
        NotifyResultEntity result = paymentService.parseNotify(requestParameter.getChannelCode(),
                requestParameter.getPayload(), requestParameter.getHeaders());
        dynamicContext.setNotifyResult(result);
        log.info("支付回调-验签解析通过. channel={} merchantOrderId={}",
                requestParameter.getChannelCode(), result.getMerchantOrderId());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<PayNotifyCommandEntity, DefaultPayNotifyFlowFactory.DynamicContext, NotifyResultEntity> get(
            PayNotifyCommandEntity requestParameter, DefaultPayNotifyFlowFactory.DynamicContext dynamicContext) {
        return updatePayOrderNode;
    }

}
