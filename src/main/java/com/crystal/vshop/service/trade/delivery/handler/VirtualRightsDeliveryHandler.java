package com.crystal.vshop.service.trade.delivery.handler;

import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.integration.trade.IMemberRightsAdapter;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.service.trade.delivery.DeliveryHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 虚拟权益开通发货策略
 * <p>
 * 经 IMemberRightsAdapter 适配层开通权益（当前外部集成为模拟实现），
 * 未来对接 member 域时仅替换 Port 实现。
 */
@Slf4j
@Component
public class VirtualRightsDeliveryHandler implements DeliveryHandler {

    /** 默认权益时长（天） */
    private static final int DEFAULT_RIGHTS_DAYS = 365;

    @Resource
    private IMemberRightsAdapter memberRightsAdapter;

    @Override
    public boolean match(DeliveryTypeEnumVO deliveryType) {
        return deliveryType == DeliveryTypeEnumVO.VIRTUAL_RIGHTS;
    }

    @Override
    public String deliver(OrderModel order) {
        String credential = memberRightsAdapter.grantRights(order.getUserId(), order.getId(), DEFAULT_RIGHTS_DAYS);
        log.info("虚拟权益开通成功. orderId={}", order.getId());
        return credential;
    }

}
