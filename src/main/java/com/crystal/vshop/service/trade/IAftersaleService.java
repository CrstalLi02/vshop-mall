package com.crystal.vshop.service.trade;

import com.crystal.vshop.model.trade.AftersaleEntity;

import java.util.List;

/**
 * 售后业务服务接口（仅退款）
 * <p>
 * 职责：售后单申请校验与落单、退款结果闭环（含订单 REFUNDED 流转）；
 * 渠道退款执行（payment 域）由 case 编排协调，本服务不做跨域调用。
 */
public interface IAftersaleService {

    /**
     * 申请售后（仅退款，退款额 = 订单应付额）
     * 校验：订单归属、状态（PAID/DELIVERED 可退）、无处理中售后单（防重复）、
     * 商品退款策略（refundable 可退 / refund_days 时限）；
     * 落单状态由策略决定：audit 审批模式 → AUDIT 待审核；auto 自动模式 → APPLY
     *
     * @return 售后单对象（AUDIT 或 APPLY 状态）
     */
    AftersaleEntity apply(String userId, String orderNo, String reason);

    /**
     * 退款成功闭环：售后单 SUCCESS + 订单 PAID/DELIVERED → REFUNDED（幂等）
     */
    void markSuccess(String afterSaleNo, String refundNo);

    /**
     * 退款中：渠道受理成功但终态未达（微信 PROCESSING），记录渠道退款单号；
     * 终态由渠道退款回调推进（markSuccess/markFailed），幂等可重入
     */
    void markProcessing(String afterSaleNo, String refundNo);

    /**
     * 退款失败留痕（售后单 FAILED，可重新申请）
     */
    void markFailed(String afterSaleNo, String failReason);

    /**
     * 审批拒绝（售后单 REJECT，记录拒绝原因；仅 AUDIT/APPLY 状态可流转）
     */
    void markReject(String afterSaleNo, String rejectReason);

    /**
     * 按售后单号查询
     */
    AftersaleEntity queryByAfterSaleNo(String afterSaleNo);

    /**
     * 查询用户售后单列表（申请时间倒序）
     */
    List<AftersaleEntity> queryByUserId(String userId, int limit);

    /**
     * 全量售后单列表（管理侧，申请时间倒序）
     */
    /**
     * 全量售后单分页（管理侧；keyword 模糊匹配售后单号/订单号，status/beginTime/endTime 可空=不过滤）
     */
    List<AftersaleEntity> queryPageAll(int page, int size, String keyword, Integer status, String beginTime, String endTime);

    /**
     * 全量售后单总数（管理侧分页器）
     */
    long countPageAll(String keyword, Integer status, String beginTime, String endTime);

}
