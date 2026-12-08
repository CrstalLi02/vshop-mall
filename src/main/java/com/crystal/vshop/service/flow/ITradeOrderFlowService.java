package com.crystal.vshop.service.flow;

import com.crystal.vshop.model.trade.vo.OrderCreatedVO;
import com.crystal.vshop.model.trade.CreateOrderCommandEntity;

/**
 * 交易下单流程服务接口
 */
public interface ITradeOrderFlowService {

    /**
     * 下单：商品校验 → 库存预扣 → 算价 → 落单 → 创建支付单
     */
    OrderCreatedVO createOrder(CreateOrderCommandEntity command);

    /**
     * 取消待支付订单（状态断言 + 库存回补）
     */
    void cancelOrder(String orderNo, String userId);

}
