package com.crystal.vshop.service.flow.trade.delivery;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.IDeliveryFlowService;
import com.crystal.vshop.service.flow.trade.delivery.factory.DefaultDeliveryFlowFactory;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 发货流程服务实现（wrench 策略树驱动）
 */
@Slf4j
@Service
public class DeliveryFlowService implements IDeliveryFlowService {

    @Resource
    private DefaultDeliveryFlowFactory deliveryFlowFactory;

    @Override
    public DeliveryRecordEntity deliver(DeliveryCommandEntity command) {
        try {
            StrategyHandler<DeliveryCommandEntity, DefaultDeliveryFlowFactory.DynamicContext, DeliveryRecordEntity> handler =
                    deliveryFlowFactory.strategyHandler();
            return handler.apply(command, DefaultDeliveryFlowFactory.DynamicContext.builder().build());
        } catch (com.crystal.vshop.common.exception.AppException e) {
            log.error("发货业务异常. orderNo={} code={}", command.getOrderNo(), e.getCode());
            throw e;
        } catch (Exception e) {
            log.error("发货未知异常. orderNo={}", command.getOrderNo(), e);
            throw new com.crystal.vshop.common.exception.AppException(
                    com.crystal.vshop.common.enums.ResponseCode.DELIVERY_FAIL.getCode(),
                    com.crystal.vshop.common.enums.ResponseCode.DELIVERY_FAIL.getInfo());
        }
    }

}
