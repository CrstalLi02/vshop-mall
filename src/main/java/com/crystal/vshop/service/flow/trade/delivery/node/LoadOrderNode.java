package com.crystal.vshop.service.flow.trade.delivery.node;

import jakarta.annotation.Resource;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import com.crystal.vshop.service.flow.trade.delivery.AbstractDeliveryFlowSupport;
import jakarta.annotation.Resource;
import com.crystal.vshop.service.flow.trade.delivery.factory.DefaultDeliveryFlowFactory;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.trade.OrderModel;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import jakarta.annotation.Resource;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import jakarta.annotation.Resource;
import com.crystal.vshop.common.enums.ResponseCode;
import jakarta.annotation.Resource;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 装载订单节点 —— 存在性校验（状态断言在业务模型 deliver()）
 */
@Slf4j
@Service("tradeLoadOrderNode")
public class LoadOrderNode extends AbstractDeliveryFlowSupport {

    @Resource(name = "tradeExecuteDeliveryNode")
    private ExecuteDeliveryNode executeDeliveryNode;

    @Override
    protected DeliveryRecordEntity doApply(DeliveryCommandEntity requestParameter,
                                           DefaultDeliveryFlowFactory.DynamicContext dynamicContext) throws Exception {
        OrderModel order = orderService.queryByOrderNo(requestParameter.getOrderNo());
        if (order == null) {
            throw new AppException(ResponseCode.ORDER_NOT_EXIST.getCode(), ResponseCode.ORDER_NOT_EXIST.getInfo());
        }
        // 发货前置状态断言：仅 PAID 可发货（重复回调/手动补发已发货单在此被幂等拒绝，防止重复出码）
        order.assertStatus(com.crystal.vshop.model.trade.vo.OrderStatusEnumVO.PAID, "发货");
        dynamicContext.setOrder(order);
        log.info("交易发货-订单装载完成. orderNo={} status={} deliveryType={}",
                order.getOrderNo(), order.getStatus().getDesc(), order.getDeliveryType());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<DeliveryCommandEntity, DefaultDeliveryFlowFactory.DynamicContext, DeliveryRecordEntity> get(
            DeliveryCommandEntity requestParameter, DefaultDeliveryFlowFactory.DynamicContext dynamicContext) {
        return executeDeliveryNode;
    }

}
