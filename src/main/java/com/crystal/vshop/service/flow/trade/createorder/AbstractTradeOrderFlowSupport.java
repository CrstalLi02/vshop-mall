package com.crystal.vshop.service.flow.trade.createorder;

import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import com.crystal.vshop.model.trade.vo.OrderCreatedVO;
import com.crystal.vshop.service.flow.trade.createorder.factory.DefaultTradeOrderFlowFactory;
import com.crystal.vshop.service.payment.IPaymentService;
import com.crystal.vshop.service.product.IProductService;
import com.crystal.vshop.model.trade.CreateOrderCommandEntity;
import com.crystal.vshop.service.trade.IOrderService;
import jakarta.annotation.Resource;

/**
 * 交易下单流程节点抽象骨架（wrench 策略树编排）
 * <p>
 * 统一持有跨域编排所需业务服务（product 校验 / trade 落单 / payment 收银），
 * 节点只做搬运与顺序编排，业务规则全部沉淀在service 层。
 */
public abstract class AbstractTradeOrderFlowSupport extends
        AbstractMultiThreadStrategyRouter<CreateOrderCommandEntity, DefaultTradeOrderFlowFactory.DynamicContext, OrderCreatedVO> {

    /** 商品业务服务（上架/SKU 校验，product 域） */
    @Resource
    protected IProductService productService;

    /** 订单业务服务（价格责任链/落单/状态机，trade 域） */
    @Resource
    protected IOrderService orderService;

    /** 支付业务服务（创建支付单/预支付，payment 域） */
    @Resource
    protected IPaymentService paymentService;

    @Override
    protected void multiThread(CreateOrderCommandEntity requestParameter,
                               DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) {
        // 本流程为串行编排，无并行分支
    }

}
