package com.crystal.vshop.service.flow.trade.createorder.factory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.model.trade.vo.OrderCreatedVO;
import com.crystal.vshop.service.flow.trade.createorder.node.RootNode;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.product.SkuEntity;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.vo.OrderAmountVO;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 交易下单流程流程工厂
 * <p>
 * 流程：RootNode → CheckProductNode → CheckStockNode → CalculatePriceNode
 *       → CreateOrderNode → CreatePayOrderNode
 */
@Service
public class DefaultTradeOrderFlowFactory {

    @Resource(name = "tradeCreateRootNode")
    private RootNode rootNode;

    /**
     * 获取流程处理器（根节点）
     */
    public StrategyHandler<com.crystal.vshop.model.trade.CreateOrderCommandEntity, DynamicContext, OrderCreatedVO> strategyHandler() {
        return rootNode;
    }

    /**
     * 动态上下文：承载流程执行中的跨域中间产物
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class DynamicContext extends cn.bugstack.wrench.design.framework.tree.DynamicContext {

        /** 可售 SKU 快照（CheckProductNode 产出，product 域） */
        private SkuEntity sku;

        /** 金额三元组（CalculatePriceNode 价格责任链产出，trade 域） */
        private OrderAmountVO amount;

        /** 已创建订单模型（CreateOrderNode 产出，trade 域） */
        private OrderModel order;

        /** 已创建支付单（CreatePayOrderNode 产出，payment 域） */
        private PaymentOrderModel paymentOrder;

        /** 补偿标记：Redis 库存已预扣（异常补偿判断依据） */
        private boolean stockPreDeducted;

        /** 补偿标记：订单已落库（异常补偿判断依据） */
        private boolean orderCreated;

    }

}
