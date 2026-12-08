package com.crystal.vshop.service.flow.trade.paynotify.factory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.trade.paynotify.node.PayNotifyRootNode;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.PayNotifyCommandEntity;
import com.crystal.vshop.model.trade.OrderModel;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 支付回调流程流程工厂
 * <p>
 * 流程：RootNode(验签解析) → UpdatePayOrderNode → UpdateOrderPaidNode → DispatchDeliveryNode
 */
@Service
public class DefaultPayNotifyFlowFactory {

    @Resource(name = "payNotifyRootNode")
    private PayNotifyRootNode rootNode;

    /**
     * 获取流程处理器（根节点）
     */
    public StrategyHandler<PayNotifyCommandEntity, DynamicContext, NotifyResultEntity> strategyHandler() {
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

        /** 回调解析结果（RootNode 产出，payment 域） */
        private NotifyResultEntity notifyResult;

        /** 已流转支付单（UpdatePayOrderNode 产出，payment 域） */
        private PaymentOrderModel paymentOrder;

        /** 已流转订单（UpdateOrderPaidNode 产出，trade 域） */
        private OrderModel order;

    }

}
