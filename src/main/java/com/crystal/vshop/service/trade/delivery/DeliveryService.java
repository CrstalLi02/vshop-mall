package com.crystal.vshop.service.trade.delivery;

import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.service.trade.IDeliveryService;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;

import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 发货业务服务实现（策略路由）
 * <p>
 * Spring List 注入全部 DeliveryHandler，按 match(deliveryType) 路由——
 * 新增发货方式 = 新增一个 Handler Bean，零改动。
 */
@Slf4j
@Service
public class DeliveryService implements IDeliveryService {

    @Resource
    private List<DeliveryHandler> deliveryHandlers;

    @Resource
    private com.crystal.vshop.repository.trade.IOrderRepository orderRepository;

    @Override
    public DeliveryRecordEntity deliver(OrderModel order) {
        DeliveryTypeEnumVO deliveryType = DeliveryTypeEnumVO.matches(order.getDeliveryType());
        if (deliveryType == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "发货类型非法: " + order.getDeliveryType());
        }

        DeliveryHandler handler = deliveryHandlers.stream()
                .filter(h -> h.match(deliveryType))
                .findFirst()
                .orElseThrow(() -> new AppException(ResponseCode.DELIVERY_FAIL.getCode(),
                        "未找到发货策略: " + deliveryType.getCode()));

        String content = handler.deliver(order);
        log.info("发货策略执行完成. orderId={} type={}", order.getId(), deliveryType.getCode());

        return DeliveryRecordEntity.builder()
                .orderId(order.getId())
                .deliveryType(deliveryType.getCode())
                .deliveryContent(content)
                .status("SUCCESS")
                .deliverTime(new Date())
                .build();
    }

    @Override
    public List<DeliveryRecordEntity> queryByOrderId(Long orderId) {
        return orderRepository.queryDeliveryRecords(orderId);
    }

}
