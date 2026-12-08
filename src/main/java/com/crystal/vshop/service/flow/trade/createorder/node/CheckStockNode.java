package com.crystal.vshop.service.flow.trade.createorder.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.trade.createorder.AbstractTradeOrderFlowSupport;
import com.crystal.vshop.model.trade.vo.OrderCreatedVO;
import com.crystal.vshop.service.flow.trade.createorder.factory.DefaultTradeOrderFlowFactory;
import com.crystal.vshop.integration.product.IStockDeductAdapter;
import com.crystal.vshop.model.trade.CreateOrderCommandEntity;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 库存校验节点 —— Redis 预扣库存（两级库存第一道闸）
 * <p>
 * DB 权威扣减在落单事务内兜底（IOrderRepository.saveOrder）；
 * 预扣成功打补偿标记，后续节点失败由 FlowService 统一回补。
 */
@Slf4j
@Service("tradeCheckStockNode")
public class CheckStockNode extends AbstractTradeOrderFlowSupport {

    @Resource(name = "tradeCalculatePriceNode")
    private CalculatePriceNode calculatePriceNode;

    @Resource
    private IStockDeductAdapter stockDeductAdapter;

    @Override
    protected OrderCreatedVO doApply(CreateOrderCommandEntity requestParameter,
                                              DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) throws Exception {
        boolean deducted = stockDeductAdapter.preDeduct(requestParameter.getSkuId(), requestParameter.getCount());
        if (!deducted) {
            throw new AppException(ResponseCode.STOCK_NOT_ENOUGH.getCode(), ResponseCode.STOCK_NOT_ENOUGH.getInfo());
        }
        dynamicContext.setStockPreDeducted(true);
        log.info("交易下单-Redis 预扣成功. skuId={} count={}",
                requestParameter.getSkuId(), requestParameter.getCount());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderFlowFactory.DynamicContext, OrderCreatedVO> get(
            CreateOrderCommandEntity requestParameter, DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) {
        return calculatePriceNode;
    }

}
