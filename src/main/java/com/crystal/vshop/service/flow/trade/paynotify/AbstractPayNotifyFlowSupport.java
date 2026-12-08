package com.crystal.vshop.service.flow.trade.paynotify;

import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import com.crystal.vshop.service.flow.trade.paynotify.factory.DefaultPayNotifyFlowFactory;
import com.crystal.vshop.model.payment.PayNotifyCommandEntity;
import com.crystal.vshop.service.payment.IPaymentService;
import com.crystal.vshop.service.trade.IOrderService;
import jakarta.annotation.Resource;

/**
 * 支付回调流程节点抽象骨架（wrench 策略树编排）
 * <p>
 * 免登录入口：渠道回调经验签解析 → 支付单幂等流转 → 订单状态机流转 → 触发发货。
 */
public abstract class AbstractPayNotifyFlowSupport extends
        AbstractMultiThreadStrategyRouter<PayNotifyCommandEntity, DefaultPayNotifyFlowFactory.DynamicContext, com.crystal.vshop.model.payment.NotifyResultEntity> {

    /** 支付业务服务（验签解析/支付单流转，payment 域） */
    @Resource
    protected IPaymentService paymentService;

    /** 订单业务服务（支付状态流转，trade 域） */
    @Resource
    protected IOrderService orderService;

    @Override
    protected void multiThread(PayNotifyCommandEntity requestParameter,
                               DefaultPayNotifyFlowFactory.DynamicContext dynamicContext) {
        // 本流程为串行编排，无并行分支
    }

}
