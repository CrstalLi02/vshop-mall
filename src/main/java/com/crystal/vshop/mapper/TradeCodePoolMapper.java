package com.crystal.vshop.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 兑换码码池 DAO
 */
@Mapper
public interface TradeCodePoolMapper {

    /**
     * 原子取码：取一枚未使用码并标记占用，返回受影响行数（0 = 码池耗尽）
     */
    int takeCode(@Param("orderId") Long orderId);

    /**
     * 查询最近一次占用（配合 takeCode 拿到码值）
     */
    String queryCodeByOrderId(@Param("orderId") Long orderId);

    /**
     * 归还兑换码（发货失败补偿）
     */
    int giveBack(@Param("code") String code);

    /**
     * 码池剩余数量（管理侧监控）
     */
    int countUnused();

    /**
     * 批量导入兑换码（预导入）
     */
    void insertBatch(@Param("codes") java.util.List<String> codes);

}
