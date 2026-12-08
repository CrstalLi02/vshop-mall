package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.TradeOrderPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 交易订单 DAO
 */
@Mapper
public interface TradeOrderMapper {

    /** 按订单号查询 */
    TradeOrderPO queryByOrderNo(@Param("orderNo") String orderNo);

    /** 分页查询用户订单（按创建时间倒序） */
    List<TradeOrderPO> queryPageByUser(@Param("userId") String userId,
                                       @Param("offset") int offset, @Param("size") int size);

    /** 分页查询全量订单（管理侧，按创建时间倒序；keyword 模糊匹配订单号/用户ID、status 精确、beginTime/endTime 创建时间范围（yyyy-MM-dd，含边界），均可空） */
    List<TradeOrderPO> queryPageAll(@Param("offset") int offset, @Param("size") int size,
                                    @Param("keyword") String keyword, @Param("status") String status,
                                    @Param("beginTime") String beginTime, @Param("endTime") String endTime);

    /** 全量订单总数（keyword/status/时间范围过滤口径与 queryPageAll 一致，管理侧分页器） */
    long countPageAll(@Param("keyword") String keyword, @Param("status") String status,
                      @Param("beginTime") String beginTime, @Param("endTime") String endTime);

    /* ==================== 经营统计（管理侧仪表盘，只读模型） ==================== */

    /** 已支付口径：status IN (20,30,40) */
    String PAID_STATUS = "20,30,40";

    /** 按状态分组计数（管理侧订单页签徽章；beginTime/endTime 创建时间范围 yyyy-MM-dd 可空=全量） */
    java.util.List<java.util.Map<String, Object>> statusCountByRange(@Param("beginTime") String beginTime,
                                                                     @Param("endTime") String endTime);

    /** 累计统计：总单量/支付单量/累计实付 GMV */
    Map<String, Object> statsTotal();

    /** 今日统计：今日订单量（create_time 口径）/今日支付单量与 GMV（pay_time 口径） */
    Map<String, Object> statsToday();

    /** 近 N 天每日支付单量与 GMV（pay_time 口径，缺天由服务层补零） */
    List<Map<String, Object>> statsDailyPay(@Param("startDate") String startDate);

    /** 近 N 天每日下单量（create_time 口径） */
    List<Map<String, Object>> statsDailyCreated(@Param("startDate") String startDate);

    /** 订单状态分布 */
    List<Map<String, Object>> statsStatusDist();

    /**
     * 超时未支付订单（定时关单扫描）：CREATED 且 create_time 早于 now-timeoutMinutes（DB 端计算，规避时区转换）
     */
    List<TradeOrderPO> queryTimeoutUnpaidOrderList(@Param("timeoutMinutes") int timeoutMinutes,
                                                   @Param("size") int size);

    /**
     * 已支付未发货订单（发货补偿扫描）：PAID 且无生效发货记录
     */
    List<TradeOrderPO> queryPaidUnDeliveredOrderList(@Param("size") int size);

    /** 新增订单 */
    void insert(TradeOrderPO orderPO);

    /**
     * 状态流转条件更新（乐观幂等）：仅当前状态等于 expectStatus 时生效
     */
    int updateStatus(@Param("orderNo") String orderNo,
                     @Param("expectStatus") Integer expectStatus,
                     @Param("targetStatus") Integer targetStatus,
                     @Param("eventTime") Date eventTime);

    /**
     * 回写支付信息
     */
    int updatePayInfo(@Param("orderNo") String orderNo,
                      @Param("payChannelCode") String payChannelCode,
                      @Param("payMerchantOrderId") String payMerchantOrderId,
                      @Param("payTime") Date payTime);

}
