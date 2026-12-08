package com.crystal.vshop.service.flow;

import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;

/**
 * 发货流程服务接口（回调树末端触发 / 管理侧手动补发共用）
 */
public interface IDeliveryFlowService {

    /**
     * 发货：装载订单 → 策略路由执行 → 记录落库 + 订单流转
     */
    DeliveryRecordEntity deliver(DeliveryCommandEntity command);

}
