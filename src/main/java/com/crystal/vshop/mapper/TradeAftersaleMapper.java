package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.TradeAftersalePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 售后单 DAO
 */
@Mapper
public interface TradeAftersaleMapper {

    /** 新增售后单 */
    void insert(TradeAftersalePO aftersalePO);

    /** 按售后单号查询 */
    TradeAftersalePO queryByAfterSaleNo(@Param("afterSaleNo") String afterSaleNo);

    /** 订单的处理中售后单（status=10），不存在返回 null */
    TradeAftersalePO queryApplyingByOrderNo(@Param("orderNo") String orderNo);

    /** 按用户查询售后单列表（倒序，限时条数） */
    List<TradeAftersalePO> queryByUserId(@Param("userId") String userId, @Param("limit") int limit);

    /** 全量售后单列表（管理侧，倒序，限时条数） */
    List<TradeAftersalePO> queryAll(@Param("limit") int limit);

    /** 全量售后单分页（管理侧；keyword 模糊匹配售后单号/订单号，status/beginTime/endTime（yyyy-MM-dd，含边界）可空=不过滤） */
    List<TradeAftersalePO> queryPageAll(@Param("offset") int offset, @Param("size") int size,
                                        @Param("keyword") String keyword, @Param("status") Integer status,
                                        @Param("beginTime") String beginTime, @Param("endTime") String endTime);

    /** 全量售后单总数（keyword/status/时间范围口径与 queryPageAll 一致） */
    long countPageAll(@Param("keyword") String keyword, @Param("status") Integer status,
                      @Param("beginTime") String beginTime, @Param("endTime") String endTime);

    /** 标记退款成功（状态 20，回写渠道退款单号） */
    int markSuccess(@Param("afterSaleNo") String afterSaleNo, @Param("refundNo") String refundNo);

    /** 标记退款中（状态 15，记录渠道退款单号；终态由退款回调推进） */
    int markProcessing(@Param("afterSaleNo") String afterSaleNo, @Param("refundNo") String refundNo);

    /** 标记退款失败（状态 30，记录失败原因；允许从申请中/退款中流转） */
    int markFailed(@Param("afterSaleNo") String afterSaleNo, @Param("failReason") String failReason);

    /** 标记已拒绝（状态 40，记录拒绝原因） */
    int markReject(@Param("afterSaleNo") String afterSaleNo, @Param("failReason") String failReason);

}
