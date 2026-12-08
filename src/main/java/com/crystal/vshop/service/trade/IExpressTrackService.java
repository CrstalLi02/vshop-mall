package com.crystal.vshop.service.trade;

import com.crystal.vshop.model.trade.ExpressTrackEntity;

import java.util.List;

/**
 * 物流轨迹业务服务接口（实物发货）
 * <p>
 * 按订单号查轨迹：订单归属校验 → 发货记录取运单号 → 渠道轨迹查询（经 IExpressTrackAdapter）。
 */
public interface IExpressTrackService {

    /**
     * 按订单号查询物流轨迹（订单归属校验防越权；非快递交付返回空列表）
     */
    List<ExpressTrackEntity> queryByOrderNo(String userId, String orderNo);

}
