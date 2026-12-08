package com.crystal.vshop.service.flow.trade.delivery.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.trade.delivery.AbstractDeliveryFlowSupport;
import com.crystal.vshop.service.flow.trade.delivery.factory.DefaultDeliveryFlowFactory;
import com.crystal.vshop.repository.trade.IOrderRepository;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import com.crystal.vshop.model.trade.OrderLogEntity;
import com.crystal.vshop.model.trade.vo.OrderStatusEnumVO;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 发货落地节点 —— 发货记录落库 + 订单流转 DELIVERED，流程终点
 */
@Slf4j
@Service("tradeRecordDeliveryNode")
public class RecordDeliveryNode extends AbstractDeliveryFlowSupport {

    @Resource
    private IOrderRepository orderRepository;

    @Override
    protected DeliveryRecordEntity doApply(DeliveryCommandEntity requestParameter,
                                           DefaultDeliveryFlowFactory.DynamicContext dynamicContext) {
        OrderModel order = dynamicContext.getOrder();
        DeliveryRecordEntity record = dynamicContext.getRecord();

        // 订单流转 PAID → DELIVERED（业务模型幂等断言：已发货直接放行）
        if (order.deliver()) {
            // 仅流转生效才落发货记录（防重复出码落库）
            orderRepository.saveDeliveryRecord(record);
            orderRepository.updateStatus(order.getOrderNo(), OrderStatusEnumVO.PAID,
                    OrderStatusEnumVO.DELIVERED, order.getDeliveryTime());
            orderRepository.saveOrderLog(OrderLogEntity.of(order.getId(), OrderStatusEnumVO.PAID,
                    OrderStatusEnumVO.DELIVERED, "SYSTEM", "DELIVER"));
        }
        log.info("交易发货完成. orderNo={} type={}", order.getOrderNo(), record.getDeliveryType());

        return record;
    }

    @Override
    public StrategyHandler<DeliveryCommandEntity, DefaultDeliveryFlowFactory.DynamicContext, DeliveryRecordEntity> get(
            DeliveryCommandEntity requestParameter, DefaultDeliveryFlowFactory.DynamicContext dynamicContext) {
        return defaultStrategyHandler;
    }

}
