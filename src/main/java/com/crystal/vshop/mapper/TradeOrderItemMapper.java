package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.TradeOrderItemPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单子单 DAO
 */
@Mapper
public interface TradeOrderItemMapper {

    /** 按订单查询子单列表 */
    List<TradeOrderItemPO> queryByOrderId(@Param("orderId") Long orderId);

    /** 新增订单子单 */
    void insert(TradeOrderItemPO itemPO);

    /** 热销 SKU TOP N（已支付口径，按件数倒序，管理侧经营统计） */
    List<java.util.Map<String, Object>> statsTopSku(@Param("limit") int limit);

}
