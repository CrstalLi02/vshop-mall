package com.crystal.vshop.service.flow.trade.delivery.factory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.trade.delivery.node.DeliveryRootNode;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 发货流程流程工厂
 * <p>
 * 流程：RootNode → LoadOrderNode → ExecuteDeliveryNode → RecordDeliveryNode
 */
@Service
public class DefaultDeliveryFlowFactory {

    @Resource(name = "tradeDeliveryRootNode")
    private DeliveryRootNode rootNode;

    /**
     * 获取流程处理器（根节点）
     */
    public StrategyHandler<DeliveryCommandEntity, DynamicContext, DeliveryRecordEntity> strategyHandler() {
        return rootNode;
    }

    /**
     * 动态上下文：承载流程执行中的中间产物
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class DynamicContext extends cn.bugstack.wrench.design.framework.tree.DynamicContext {

        /** 已装载订单模型（LoadOrderNode 产出） */
        private OrderModel order;

        /** 发货记录（ExecuteDeliveryNode 产出） */
        private DeliveryRecordEntity record;

    }

}
