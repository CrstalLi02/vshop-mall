package com.crystal.vshop.service.flow.trade.createorder.node;

import jakarta.annotation.Resource;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import com.crystal.vshop.service.flow.trade.createorder.AbstractTradeOrderFlowSupport;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.trade.vo.OrderCreatedVO;
import jakarta.annotation.Resource;
import com.crystal.vshop.service.flow.trade.createorder.factory.DefaultTradeOrderFlowFactory;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.trade.CreateOrderCommandEntity;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.trade.vo.OrderAmountVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 算价节点（trade 域）—— 执行价格责任链，产出金额三元组
 */
@Slf4j
@Service("tradeCalculatePriceNode")
public class CalculatePriceNode extends AbstractTradeOrderFlowSupport {

    @Resource(name = "tradeCreateOrderNode")
    private CreateOrderNode createOrderNode;

    @Override
    protected OrderCreatedVO doApply(CreateOrderCommandEntity requestParameter,
                                              DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) throws Exception {
        // 价格责任链收口在 trade 域（原价 → 会员折扣 → 优惠券 → 运费，按 order 排序）
        OrderAmountVO amount = orderService.calculatePrice(
                requestParameter.getUserId(),
                dynamicContext.getSku().getPrice(),
                requestParameter.getCount(),
                requestParameter.getUserCouponId());
        dynamicContext.setAmount(amount);
        log.info("交易下单-算价完成. totalPrice={} discount={} payPrice={} couponId={} couponAmount={}",
                amount.getTotalPrice(), amount.getDiscountPrice(), amount.getPayPrice(),
                amount.getCouponId(), amount.getCouponAmount());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderFlowFactory.DynamicContext, OrderCreatedVO> get(
            CreateOrderCommandEntity requestParameter, DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) {
        return createOrderNode;
    }

}
