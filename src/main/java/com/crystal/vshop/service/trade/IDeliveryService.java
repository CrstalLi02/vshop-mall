package com.crystal.vshop.service.trade;

import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import com.crystal.vshop.service.trade.delivery.DeliveryHandler;

import java.util.Date;
import java.util.List;

/**
 * 发货业务服务接口
 */
public interface IDeliveryService {

    /**
     * 按 deliveryType 路由发货策略并执行，产出发货记录（含产物内容）
     */
    DeliveryRecordEntity deliver(OrderModel order);

    /**
     * 按订单 ID 查发货记录
     */
    java.util.List<DeliveryRecordEntity> queryByOrderId(Long orderId);

}
