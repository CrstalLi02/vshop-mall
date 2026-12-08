package com.crystal.vshop.service.trade.delivery.handler;

import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.integration.trade.ICodePoolAdapter;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.service.trade.delivery.DeliveryHandler;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 虚拟兑换码发货策略
 * <p>
 * 从码池原子取码（ICodePoolAdapter），码池耗尽抛 2107 由编排层感知告警。
 */
@Slf4j
@Component
public class VirtualCodeDeliveryHandler implements DeliveryHandler {

    @Resource
    private ICodePoolAdapter codePoolAdapter;

    @Override
    public boolean match(DeliveryTypeEnumVO deliveryType) {
        return deliveryType == DeliveryTypeEnumVO.VIRTUAL_CODE;
    }

    @Override
    public String deliver(OrderModel order) {
        String code = codePoolAdapter.takeCode(order.getId());
        if (code == null) {
            log.error("兑换码码池耗尽. orderId={}", order.getId());
            throw new AppException(ResponseCode.CODE_POOL_EMPTY.getCode(), ResponseCode.CODE_POOL_EMPTY.getInfo());
        }
        log.info("虚拟兑换码出码成功. orderId={}", order.getId());
        return code;
    }

}
