package com.crystal.vshop.service.flow.trade.paynotify.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.IDeliveryFlowService;
import com.crystal.vshop.service.flow.trade.paynotify.AbstractPayNotifyFlowSupport;
import com.crystal.vshop.service.flow.trade.paynotify.factory.DefaultPayNotifyFlowFactory;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.PayNotifyCommandEntity;
import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.integration.trade.IOrderEventAdapter;
import com.crystal.vshop.repository.trade.IOrderRepository;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import com.crystal.vshop.model.trade.vo.OrderStatusEnumVO;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 支付成功事件分发节点 —— 流程终点
 * <p>
 * MQ 启用且投递成功：事件由 trigger/listener 异步消费触发发货（削峰解耦）；
 * MQ 未启用或投递失败：同步兜底直调发货树（虚拟商品），保证链路不断；
 * 物流商品无需自动发货（标记待发货走线下履约）；
 * 渠道重复回调撞上手动确认/异步事件已完成发货时，按幂等成功处理（不打告警，状态机兜底）。
 */
@Slf4j
@Service("payNotifyPublishPaySuccessEventNode")
public class PublishPaySuccessEventNode extends AbstractPayNotifyFlowSupport {

    @Resource
    private IOrderEventAdapter orderEventAdapter;

    @Resource
    private IDeliveryFlowService deliveryFlowService;

    @Resource
    private IOrderRepository orderRepository;

    @Override
    protected NotifyResultEntity doApply(PayNotifyCommandEntity requestParameter,
                                         DefaultPayNotifyFlowFactory.DynamicContext dynamicContext) throws Exception {
        OrderModel order = dynamicContext.getOrder();
        var notify = dynamicContext.getNotifyResult();

        // 1. 物流商品无需自动发货（线下履约），直接应答渠道
        if (DeliveryTypeEnumVO.EXPRESS.getCode().equals(order.getDeliveryType())) {
            log.info("支付回调-物流订单待发货. orderNo={}", order.getOrderNo());
            return notify;
        }

        // 2. 发布支付成功事件（MQ 未启用/投递失败返回 false，转同步兜底）
        boolean published = orderEventAdapter.publishPaySuccess(
                order.getOrderNo(), order.getPayMerchantOrderId(), order.getUserId());
        if (published) {
            log.info("支付回调-支付成功事件已投递MQ，由监听器异步触发发货. orderNo={}", order.getOrderNo());
            return notify;
        }

        // 3. 同步兜底：直调发货树（幂等；失败不阻断回调应答，告警待人工补发）
        try {
            deliveryFlowService.deliver(DeliveryCommandEntity.builder().orderNo(order.getOrderNo()).build());
        } catch (AppException e) {
            // 渠道重复回调撞上手动确认/异步事件已完成发货：状态机断言 2103，查实已发货按幂等成功处理
            if (isOrderAlreadyDelivered(order.getOrderNo())) {
                log.info("支付回调-订单已完成发货，重复回调幂等跳过. orderNo={}", order.getOrderNo());
            } else {
                log.error("支付回调同步发货失败（告警待人工补发）. orderNo={} code={}", order.getOrderNo(), e.getCode(), e);
            }
        }

        // 流程终点：返回解析结果供渠道应答
        return notify;
    }

    /**
     * 订单是否已完成发货（DELIVERED/COMPLETED 均视为交付闭环，重复回调无需补发）
     */
    private boolean isOrderAlreadyDelivered(String orderNo) {
        try {
            OrderModel current = orderRepository.queryByOrderNo(orderNo);
            var status = current == null ? null : current.getStatus();
            return status == OrderStatusEnumVO.DELIVERED || status == OrderStatusEnumVO.COMPLETED;
        } catch (Exception e) {
            // 状态查询失败按未发货处理，保留告警语义
            return false;
        }
    }

    @Override
    public StrategyHandler<PayNotifyCommandEntity, DefaultPayNotifyFlowFactory.DynamicContext, NotifyResultEntity> get(
            PayNotifyCommandEntity requestParameter, DefaultPayNotifyFlowFactory.DynamicContext dynamicContext) {
        return defaultStrategyHandler;
    }

}
