package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.PaymentOrderPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;

/**
 * 统一支付单 DAO
 */
@Mapper
public interface PaymentOrderMapper {

    /** 按支付商户单号查询 */
    PaymentOrderPO queryByMerchantOrderId(@Param("merchantOrderId") String merchantOrderId);

    /** 新增统一支付单（WAITING） */
    void insert(PaymentOrderPO orderPO);

    /** 回写预支付信息（渠道编码 + 渠道预支付凭据） */
    int updatePrepayInfo(@Param("id") Long id,
                         @Param("channelCode") String channelCode,
                         @Param("prepayInfo") String prepayInfo);

    /**
     * 状态流转条件更新（乐观幂等）：仅当前状态为 WAITING 时生效
     */
    int updateStatusToSuccess(@Param("id") Long id,
                              @Param("channelTradeNo") String channelTradeNo,
                              @Param("payTime") Date payTime);

}
