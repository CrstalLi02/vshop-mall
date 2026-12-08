package com.crystal.vshop.service.flow.trade.delivery.node;

import jakarta.annotation.Resource;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import com.crystal.vshop.service.flow.trade.delivery.AbstractDeliveryFlowSupport;
import jakarta.annotation.Resource;
import com.crystal.vshop.service.flow.trade.delivery.factory.DefaultDeliveryFlowFactory;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 发货树根节点
 */
@Slf4j
@Service("tradeDeliveryRootNode")
public class DeliveryRootNode extends AbstractDeliveryFlowSupport {

    @Resource(name = "tradeLoadOrderNode")
    private LoadOrderNode loadOrderNode;

    @Override
    protected DeliveryRecordEntity doApply(DeliveryCommandEntity requestParameter,
                                           DefaultDeliveryFlowFactory.DynamicContext dynamicContext) throws Exception {
        log.info("交易发货-RootNode. orderNo={}", requestParameter.getOrderNo());
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<DeliveryCommandEntity, DefaultDeliveryFlowFactory.DynamicContext, DeliveryRecordEntity> get(
            DeliveryCommandEntity requestParameter, DefaultDeliveryFlowFactory.DynamicContext dynamicContext) {
        return loadOrderNode;
    }

}
