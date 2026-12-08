package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.TradeDeliveryPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 发货记录 DAO
 */
@Mapper
public interface TradeDeliveryMapper {

    /** 按订单查询发货记录 */
    List<TradeDeliveryPO> queryByOrderId(@Param("orderId") Long orderId);

    /** 新增发货记录 */
    void insert(TradeDeliveryPO deliveryPO);

}
