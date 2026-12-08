package com.crystal.vshop.service.flow.trade.delivery;

import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import com.crystal.vshop.service.flow.trade.delivery.factory.DefaultDeliveryFlowFactory;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import com.crystal.vshop.service.trade.IDeliveryService;
import com.crystal.vshop.service.trade.IOrderService;
import jakarta.annotation.Resource;

/**
 * 发货流程节点抽象骨架（wrench 策略树编排）
 * <p>
 * 支付回调树末端触发与管理侧手动补发共用一棵树，
 * 策略路由（按 deliveryType）沉淀在 trade 域 DeliveryService。
 */
public abstract class AbstractDeliveryFlowSupport extends
        AbstractMultiThreadStrategyRouter<DeliveryCommandEntity, DefaultDeliveryFlowFactory.DynamicContext, DeliveryRecordEntity> {

    /** 订单业务服务（装载/状态机流转，trade 域） */
    @Resource
    protected IOrderService orderService;

    /** 发货业务服务（策略路由执行，trade 域） */
    @Resource
    protected IDeliveryService deliveryService;

    @Override
    protected void multiThread(DeliveryCommandEntity requestParameter,
                               DefaultDeliveryFlowFactory.DynamicContext dynamicContext) {
        // 本流程为串行编排，无并行分支
    }

}
