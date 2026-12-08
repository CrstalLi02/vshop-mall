package com.crystal.vshop.service.flow.trade.createorder.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.trade.createorder.AbstractTradeOrderFlowSupport;
import com.crystal.vshop.model.trade.vo.OrderCreatedVO;
import com.crystal.vshop.service.flow.trade.createorder.factory.DefaultTradeOrderFlowFactory;
import com.crystal.vshop.model.product.SkuEntity;
import com.crystal.vshop.model.trade.CreateOrderCommandEntity;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 商品校验节点（product 域）—— 装载可售 SKU 并搬运跨域快照
 */
@Slf4j
@Service("tradeCheckProductNode")
public class CheckProductNode extends AbstractTradeOrderFlowSupport {

    @Resource(name = "tradeCheckStockNode")
    private CheckStockNode checkStockNode;

    @Override
    protected OrderCreatedVO doApply(CreateOrderCommandEntity requestParameter,
                                              DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) throws Exception {
        // 上架/SKU 存在性断言收口在 product 域（2001/2002/2003）
        SkuEntity sku = productService.loadSaleableSku(requestParameter.getSkuId());
        dynamicContext.setSku(sku);
        log.info("交易下单-商品校验通过. skuId={} price={} deliveryType={}",
                sku.getId(), sku.getPrice(), sku.getDeliveryType());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderFlowFactory.DynamicContext, OrderCreatedVO> get(
            CreateOrderCommandEntity requestParameter, DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) {
        return checkStockNode;
    }

}
