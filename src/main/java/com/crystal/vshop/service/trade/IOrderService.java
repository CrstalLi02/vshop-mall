package com.crystal.vshop.service.trade;

import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.CreateOrderCommandEntity;
import com.crystal.vshop.model.trade.vo.OrderAmountVO;

import java.util.List;

/**
 * 订单业务服务接口
 */
public interface IOrderService {

    /**
     * 执行价格责任链（Spring List 注入按 order 排序），产出金额三元组
     */
    OrderAmountVO calculatePrice(String userId, int unitPrice, int count);

    /**
     * 价格责任链计算（含用券；userCouponId 为 null 等价于不带券）
     */
    OrderAmountVO calculatePrice(String userId, int unitPrice, int count, Long userCouponId);

    /**
     * 创建订单（含子单快照/流转日志/DB 权威扣库存，repository事务内完成）
     */
    OrderModel createOrder(CreateOrderCommandEntity command);

    /**
     * 支付成功流转：CREATED → PAID（幂等，重复回调返回 changed=false）
     */
    OrderModel markOrderPaid(String orderNo, String channelCode, String payMerchantOrderId, String operator);

    /**
     * 取消待支付订单（仅本人可取消，状态断言在业务模型）
     */
    OrderModel cancelOrder(String orderNo, String userId);

    /**
     * 按订单号查模型（含子单）；不存在返回 null
     */
    OrderModel queryByOrderNo(String orderNo);

    /**
     * 按订单号查模型（含归属校验）；不存在或非本人返回 null
     */
    OrderModel queryByOrderNoAndUser(String orderNo, String userId);

    /**
     * 我的订单分页
     */
    List<OrderModel> queryPageByUser(String userId, int page, int size);

    /**
     * 全量订单分页（管理侧；keyword 模糊匹配订单号/用户ID、status 精确过滤，均可空）
     */
    List<OrderModel> queryPageAll(int page, int size, String keyword, String status, String beginTime, String endTime);

    /**
     * 全量订单总数（keyword/status/时间范围口径同 queryPageAll，管理侧分页器）
     */
    long countPageAll(String keyword, String status, String beginTime, String endTime);

    /**
     * 经营统计（管理侧仪表盘）：汇总卡 + 近 N 天日序列（补零）+ 状态分布 + 热销 TOP
     */
    java.util.Map<String, Object> statistics(int dailyDays);

    /**
     * 按状态分组计数（管理侧订单页签徽章；beginTime/endTime 创建时间范围 yyyy-MM-dd，可空=全量）
     */
    java.util.List<java.util.Map<String, Object>> statusCounts(String beginTime, String endTime);

    /**
     * 超时未支付订单扫描（定时关单一致性兜底）
     */
    List<OrderModel> queryTimeoutUnpaidOrderList(int timeoutMinutes);

    /**
     * 已支付未发货订单扫描（发货补偿一致性兜底）
     */
    List<OrderModel> queryPaidUnDeliveredOrderList(int limit);

}
