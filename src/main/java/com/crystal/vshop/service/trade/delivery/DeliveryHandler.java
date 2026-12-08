package com.crystal.vshop.service.trade.delivery;

import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.model.trade.OrderModel;

/**
 * 发货策略接口（策略模式）
 * <p>
 * 按 deliveryType 路由：新增发货方式 = 新增一个实现类 Bean，不改任何流程代码。
 */
public interface DeliveryHandler {

    /**
     * 是否命中该发货类型
     */
    boolean match(DeliveryTypeEnumVO deliveryType);

    /**
     * 执行发货
     *
     * @return 发货产物内容（兑换码/权益凭证/物流单号）
     */
    String deliver(OrderModel order);

}
