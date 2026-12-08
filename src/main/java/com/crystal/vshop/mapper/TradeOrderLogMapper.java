package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.TradeOrderLogPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单流转日志 DAO
 */
@Mapper
public interface TradeOrderLogMapper {

    /** 写入订单状态流转日志 */
    void insert(TradeOrderLogPO logPO);

}
