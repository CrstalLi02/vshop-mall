package com.crystal.vshop.repository.trade;

import com.crystal.vshop.model.trade.AftersaleEntity;
import com.crystal.vshop.model.trade.vo.AftersaleStatusEnumVO;

import java.util.List;

/**
 * 售后单repository 接口（domain 定义，infrastructure 适配 trade_aftersale 表）
 */
public interface IAftersaleRepository {

    /**
     * 保存售后单（新申请，APPLY 状态）
     */
    AftersaleEntity save(AftersaleEntity aftersale);

    /**
     * 按售后单号查询
     */
    AftersaleEntity queryByAfterSaleNo(String afterSaleNo);

    /**
     * 查询订单的处理中售后单（APPLY 状态，防重复申请）；不存在返回 null
     */
    AftersaleEntity queryApplyingByOrderNo(String orderNo);

    /**
     * 查询用户的售后单列表（按申请时间倒序）
     */
    List<AftersaleEntity> queryByUserId(String userId, int limit);

    /**
     * 全量售后单列表（管理侧，按申请时间倒序）
     */
    /**
     * 全量售后单分页（管理侧；keyword 模糊匹配售后单号/订单号，status/beginTime/endTime 可空=不过滤）
     */
    List<AftersaleEntity> queryPageAll(int page, int size, String keyword, Integer status, String beginTime, String endTime);

    /**
     * 全量售后单总数（keyword/status/时间范围口径与 queryPageAll 一致）
     */
    long countPageAll(String keyword, Integer status, String beginTime, String endTime);

    /**
     * 标记退款成功
     */
    void markSuccess(String afterSaleNo, String refundNo);

    /**
     * 标记退款中（APPLY → PROCESSING，记录渠道退款单号；终态由退款回调推进）
     */
    void markProcessing(String afterSaleNo, String refundNo);

    /**
     * 标记退款失败（可重新申请）
     */
    void markFailed(String afterSaleNo, String failReason);

    /**
     * 标记拒绝（审批拒绝，记录原因；仅 AUDIT/APPLY 状态可流转，不满足 affected=0）
     */
    int markReject(String afterSaleNo, String failReason);

}
