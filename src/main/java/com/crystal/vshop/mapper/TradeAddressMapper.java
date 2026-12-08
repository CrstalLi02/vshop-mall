package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.TradeAddressPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 收货地址 DAO（trade_address）
 */
@Mapper
public interface TradeAddressMapper {

    TradeAddressPO queryByAddressNoAndUser(@Param("addressNo") String addressNo, @Param("userId") String userId);

    List<TradeAddressPO> queryByUserId(@Param("userId") String userId);

    int countByUserId(@Param("userId") String userId);

    /** 管理端全量地址分页（默认地址在前；keyword 模糊匹配用户ID/收件人/电话/邮箱，可空；userId 精确过滤，可空） */
    List<TradeAddressPO> queryPageAll(@Param("offset") int offset, @Param("size") int size,
                                      @Param("keyword") String keyword, @Param("userId") String userId);

    /** 管理端全量地址总数（过滤口径与 queryPageAll 一致） */
    long countPageAll(@Param("keyword") String keyword, @Param("userId") String userId);

    int insert(TradeAddressPO po);

    int updateByAddressNoAndUser(TradeAddressPO po);

    int delete(@Param("addressNo") String addressNo, @Param("userId") String userId);

    /** 清除指定用户的其他默认地址（markDefault 互斥前置步骤） */
    int clearDefault(@Param("userId") String userId, @Param("excludeAddressNo") String excludeAddressNo);

}
