package com.crystal.vshop.service.flow;

import com.crystal.vshop.model.trade.AftersaleEntity;

import java.util.Map;

/**
 * 售后流程服务接口（跨域编排：trade 售后单 + payment 渠道退款）
 * <p>
 * 退款模式由商品级退款策略决定（管理后台按商品配置）：
 * auto 自动退款——申请即执行渠道退款；audit 管理员审批——申请挂起「待审核」，
 * 管理员审批通过（approveRefund）后才执行渠道退款，拒绝（reject）落已拒绝。
 */
public interface IAftersaleFlowService {

    /**
     * 申请售后（策略判路）：auto 模式落单后立即执行退款链路；
     * audit 模式仅落「待审核」售后单，等管理员审批
     */
    AftersaleEntity apply(String userId, String orderNo, String reason);

    /**
     * 审批通过（管理侧）：待审核售后单执行渠道退款（按原支付渠道路由），
     * 成功/退款中/失败闭环同自动退款；仅 AUDIT 状态可审批
     */
    AftersaleEntity approveRefund(String afterSaleNo);

    /**
     * 审批拒绝（管理侧）：待审核售后单落 REJECT 并记录拒绝原因；仅 AUDIT 状态可拒绝
     */
    void reject(String afterSaleNo, String rejectReason);

    /**
     * 渠道退款异步通知编排（微信退款终态回推）：验签解析 → 按商户退款单号定位售后单
     * → SUCCESS 闭环（订单 REFUNDED）/ ABNORMAL/CLOSED 失败留痕（可重新申请）；
     * 幂等可重入（终态单跳过，重复回调安全）
     */
    void refundNotify(String channelCode, String payload, Map<String, String> headers);

}
