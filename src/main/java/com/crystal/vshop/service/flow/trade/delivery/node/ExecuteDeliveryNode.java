package com.crystal.vshop.service.flow.trade.delivery.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.trade.delivery.AbstractDeliveryFlowSupport;
import com.crystal.vshop.service.flow.trade.delivery.factory.DefaultDeliveryFlowFactory;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 执行发货节点 —— 按 deliveryType 策略路由（虚拟码/权益/物流，路由沉淀在 trade 域）
 */
@Slf4j
@Service("tradeExecuteDeliveryNode")
public class ExecuteDeliveryNode extends AbstractDeliveryFlowSupport {

    @Resource(name = "tradeRecordDeliveryNode")
    private RecordDeliveryNode recordDeliveryNode;

    @Override
    protected DeliveryRecordEntity doApply(DeliveryCommandEntity requestParameter,
                                           DefaultDeliveryFlowFactory.DynamicContext dynamicContext) throws Exception {
        // 策略路由 + 执行（码池出码/权益开通），失败抛 2106/2107
        DeliveryRecordEntity record = deliveryService.deliver(dynamicContext.getOrder());
        dynamicContext.setRecord(record);
        log.info("交易发货-策略执行完成. orderNo={} content={}",
                dynamicContext.getOrder().getOrderNo(), record.getDeliveryContent());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<DeliveryCommandEntity, DefaultDeliveryFlowFactory.DynamicContext, DeliveryRecordEntity> get(
            DeliveryCommandEntity requestParameter, DefaultDeliveryFlowFactory.DynamicContext dynamicContext) {
        return recordDeliveryNode;
    }

}
