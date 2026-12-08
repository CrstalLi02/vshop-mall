package com.crystal.vshop.service.flow.trade.createorder.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.trade.createorder.AbstractTradeOrderFlowSupport;
import com.crystal.vshop.model.trade.vo.OrderCreatedVO;
import com.crystal.vshop.service.flow.trade.createorder.factory.DefaultTradeOrderFlowFactory;
import com.crystal.vshop.model.trade.CreateOrderCommandEntity;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 下单树根节点 —— 初始化上下文，路由到商品校验
 */
@Slf4j
@Service("tradeCreateRootNode")
public class RootNode extends AbstractTradeOrderFlowSupport {

    @Resource(name = "tradeCheckProductNode")
    private CheckProductNode checkProductNode;

    @Override
    protected OrderCreatedVO doApply(CreateOrderCommandEntity requestParameter,
                                              DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) throws Exception {
        log.info("交易下单-RootNode. userId={} skuId={} count={}",
                requestParameter.getUserId(), requestParameter.getSkuId(), requestParameter.getCount());
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderFlowFactory.DynamicContext, OrderCreatedVO> get(
            CreateOrderCommandEntity requestParameter, DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) {
        return checkProductNode;
    }

}
