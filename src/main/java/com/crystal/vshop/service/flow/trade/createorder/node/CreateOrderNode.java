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
import com.crystal.vshop.model.trade.OrderModel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 落单节点（trade 域）—— 创建订单（repository事务内含 DB 权威扣库存），打补偿标记
 */
@Slf4j
@Service("tradeCreateOrderNode")
public class CreateOrderNode extends AbstractTradeOrderFlowSupport {

    @Resource(name = "tradeCreatePayOrderNode")
    private CreatePayOrderNode createPayOrderNode;

    @Override
    protected OrderCreatedVO doApply(CreateOrderCommandEntity requestParameter,
                                              DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) throws Exception {
        // 组装含 SKU 快照的落单命令（跨域快照由编排层搬运，trade 域不感知 product 域）
        CreateOrderCommandEntity command = CreateOrderCommandEntity.builder()
                .userId(requestParameter.getUserId())
                .skuId(requestParameter.getSkuId())
                .skuName(dynamicContext.getSku().getSkuName())
                .count(requestParameter.getCount())
                .unitPrice(dynamicContext.getSku().getPrice())
                .skuExtJson(dynamicContext.getSku().getExtJson())
                .deliveryType(dynamicContext.getSku().getDeliveryType())
                .amount(dynamicContext.getAmount())
                .userCouponId(requestParameter.getUserCouponId())
                .addressNo(requestParameter.getAddressNo())
                .email(requestParameter.getEmail())
                .remark(requestParameter.getRemark())
                .build();

        OrderModel order = orderService.createOrder(command);
        dynamicContext.setOrder(order);
        dynamicContext.setOrderCreated(true);
        log.info("交易下单-订单落库成功. orderNo={} payPrice={}",
                order.getOrderNo(), order.getAmount().getPayPrice());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderFlowFactory.DynamicContext, OrderCreatedVO> get(
            CreateOrderCommandEntity requestParameter, DefaultTradeOrderFlowFactory.DynamicContext dynamicContext) {
        return createPayOrderNode;
    }

}
