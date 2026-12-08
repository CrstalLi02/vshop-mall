package com.crystal.vshop.service.flow.trade.aftersale;

import com.crystal.vshop.service.flow.IAftersaleFlowService;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundNotifyEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.service.payment.IPaymentService;
import com.crystal.vshop.model.trade.AftersaleEntity;
import com.crystal.vshop.model.trade.vo.AftersaleStatusEnumVO;
import com.crystal.vshop.service.trade.IAftersaleService;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 售后流程编排（cases/trade/aftersale，按流程分包）
 * <p>
 * 退款模式由商品级退款策略决定（trade 域 apply 内判路）：
 * auto 自动退款——apply 落单（APPLY）后立即执行渠道退款；
 * audit 管理员审批——apply 仅落单（AUDIT 待审核），approveRefund 审批通过后才执行渠道退款，
 * reject 审批拒绝落 REJECT。
 * 编排链：apply（trade 域校验落单）→ refund（payment 域渠道退款，按原支付渠道路由）
 * → markSuccess/markFailed（trade 域闭环 + 订单 REFUNDED 流转）。
 * 退款异常收口：失败原因落售后单 failReason，不抛出中断（用户可重新申请）。
 */
@Slf4j
@Service
public class AftersaleFlowService implements IAftersaleFlowService {

    @Resource
    private IAftersaleService aftersaleService;

    @Resource
    private IPaymentService paymentService;

    @Override
    public AftersaleEntity apply(String userId, String orderNo, String reason) {
        // 1. trade 域：校验（归属/状态/防重/退款策略）+ 售后单落单（AUDIT 或 APPLY）
        AftersaleEntity aftersale = aftersaleService.apply(userId, orderNo, reason);

        // 2. audit 审批模式：挂「待审核」等管理员审批，不执行渠道退款
        if (aftersale.getStatus() == AftersaleStatusEnumVO.AUDIT) {
            log.info("售后单进入审批流，等待管理员审批. afterSaleNo={} orderNo={}", aftersale.getAfterSaleNo(), orderNo);
            return aftersale;
        }

        // 3. auto 自动模式：直接执行渠道退款
        return executeRefund(aftersale, reason);
    }

    @Override
    public AftersaleEntity approveRefund(String afterSaleNo) {
        // 1. 审批前置校验：仅「待审核」售后单可审批通过
        AftersaleEntity aftersale = requireStatus(aftersaleService.queryByAfterSaleNo(afterSaleNo), afterSaleNo);

        // 2. 审批通过：执行渠道退款（复用自动退款闭环）
        log.info("售后单审批通过，发起渠道退款. afterSaleNo={} orderNo={}", afterSaleNo, aftersale.getOrderNo());
        return executeRefund(aftersale, aftersale.getReason());
    }

    @Override
    public void reject(String afterSaleNo, String rejectReason) {
        // 审批前置校验 + 拒绝留痕（AUDIT/APPLY → REJECT）
        requireStatus(aftersaleService.queryByAfterSaleNo(afterSaleNo), afterSaleNo);
        aftersaleService.markReject(afterSaleNo,
                rejectReason == null || rejectReason.isBlank() ? "管理员审批拒绝" : rejectReason);
        log.info("售后单审批拒绝. afterSaleNo={} reason={}", afterSaleNo, rejectReason);
    }

    /**
     * 审批前置校验：售后单存在且处于「待审核」状态，否则抛 2123
     */
    private AftersaleEntity requireStatus(AftersaleEntity aftersale, String afterSaleNo) {
        if (aftersale == null) {
            throw new AppException(ResponseCode.AFTER_SALE_NOT_EXIST.getCode(), ResponseCode.AFTER_SALE_NOT_EXIST.getInfo());
        }
        if (aftersale.getStatus() != AftersaleStatusEnumVO.AUDIT) {
            throw new AppException(ResponseCode.AFTER_SALE_STATUS_ERROR.getCode(),
                    ResponseCode.AFTER_SALE_STATUS_ERROR.getInfo()
                            + "（当前: " + (aftersale.getStatus() == null ? "未知" : aftersale.getStatus().getDesc())
                            + "，操作: 审批）");
        }
        return aftersale;
    }

    /**
     * 渠道退款执行与闭环（auto 申请 / audit 审批通过共用）：
     * payment 域按原支付渠道路由退款 → 成功闭环 / 异步终态等回调 / 失败留痕
     */
    private AftersaleEntity executeRefund(AftersaleEntity aftersale, String reason) {
        String orderNo = aftersale.getOrderNo();

        // 1. payment 域：按原支付渠道发起退款（payment 单渠道优先，回落订单留痕渠道）
        String channelCode = resolveChannelCode(orderNo, aftersale.getUserId());
        RefundResultEntity result;
        try {
            result = paymentService.refund(RefundCommandEntity.builder()
                    .channelCode(channelCode)
                    .outRefundNo(aftersale.getAfterSaleNo())
                    .outTradeNo(orderNo)
                    .refundAmount(aftersale.getRefundAmount())
                    .reason(reason)
                    .build());
        } catch (Exception e) {
            // 渠道异常（网络/SDK/状态拒绝）→ 售后单 FAILED 留痕，不向用户抛内部细节
            String failReason = e.getClass().getSimpleName() + ": " + e.getMessage();
            aftersaleService.markFailed(aftersale.getAfterSaleNo(), truncate(failReason));
            log.error("售后退款渠道异常. afterSaleNo={} orderNo={} channel={}",
                    aftersale.getAfterSaleNo(), orderNo, channelCode, e);
            aftersale.setStatus(AftersaleStatusEnumVO.FAILED);
            aftersale.setFailReason(truncate(failReason));
            return aftersale;
        }

        // 2. 闭环：成功 → SUCCESS + 订单 REFUNDED；异步终态（微信 PROCESSING）→ 退款中等回调；
        // 渠道明确拒绝 → FAILED
        if (result.isSuccess()) {
            if (result.isPendingNotify()) {
                // 渠道受理成功但终态未达（微信退款），售后单 PROCESSING，退款回调推进终态
                aftersaleService.markProcessing(aftersale.getAfterSaleNo(), result.getChannelRefundNo());
            } else {
                aftersaleService.markSuccess(aftersale.getAfterSaleNo(), result.getChannelRefundNo());
            }
        } else {
            aftersaleService.markFailed(aftersale.getAfterSaleNo(),
                    truncate(result.getErrorMessage() == null ? "渠道退款失败" : result.getErrorMessage()));
        }
        return aftersaleService.queryByAfterSaleNo(aftersale.getAfterSaleNo());
    }

    @Override
    public void refundNotify(String channelCode, String payload, java.util.Map<String, String> headers) {
        // 1. payment 域：验签 + 解密退款通知（验签失败抛出，由 Trigger 收口拒绝）
        RefundNotifyEntity notify = paymentService.parseRefundNotify(channelCode, payload, headers);

        // 2. 按商户退款单号定位售后单（outRefundNo 即售后单号）；不存在留痕放行（幂等确认，渠道停止重试）
        AftersaleEntity aftersale = aftersaleService.queryByAfterSaleNo(notify.getOutRefundNo());
        if (aftersale == null) {
            log.warn("退款通知未匹配到售后单，放行. outRefundNo={} channel={}", notify.getOutRefundNo(), channelCode);
            return;
        }

        // 3. 幂等：已终态（SUCCESS/FAILED）跳过重复回调；退款单号不匹配视为脏通知跳过
        if (aftersale.getStatus() == AftersaleStatusEnumVO.SUCCESS
                || aftersale.getStatus() == AftersaleStatusEnumVO.FAILED) {
            log.info("售后单已终态，退款回调幂等跳过. afterSaleNo={} status={} notifyStatus={}",
                    aftersale.getAfterSaleNo(), aftersale.getStatus(), notify.getRefundStatus());
            return;
        }

        // 4. 终态推进：SUCCESS 闭环（售后 SUCCESS + 订单 REFUNDED）；ABNORMAL/CLOSED 失败留痕；
        // PROCESSING 继续等待渠道后续通知（不动单）
        if (notify.isSuccess()) {
            aftersaleService.markSuccess(aftersale.getAfterSaleNo(), notify.getChannelRefundNo());
            log.info("退款回调闭环成功. afterSaleNo={} orderNo={} channelRefundNo={}",
                    aftersale.getAfterSaleNo(), aftersale.getOrderNo(), notify.getChannelRefundNo());
        } else if ("PROCESSING".equals(notify.getRefundStatus())) {
            log.info("退款仍在进行中，继续等待渠道终态通知. afterSaleNo={}", aftersale.getAfterSaleNo());
        } else {
            aftersaleService.markFailed(aftersale.getAfterSaleNo(), truncate(notify.getErrorMessage()));
            log.warn("退款回调终态失败留痕. afterSaleNo={} status={} reason={}",
                    aftersale.getAfterSaleNo(), notify.getRefundStatus(), notify.getErrorMessage());
        }
    }

    /**
     * 解析退款渠道：优先原支付单渠道（回调成功时已回写），无支付单信息回落 Mock 兜底
     */
    private String resolveChannelCode(String orderNo, String userId) {
        PaymentOrderModel paymentOrder = paymentService.queryByMerchantOrderId(orderNo);
        if (paymentOrder != null && paymentOrder.getChannelCode() != null) {
            return paymentOrder.getChannelCode();
        }
        log.info("售后退款未查到原支付渠道，回落 Mock. orderNo={}", orderNo);
        return "mock";
    }

    private String truncate(String msg) {
        return msg == null ? null : msg.substring(0, Math.min(msg.length(), 500));
    }

}
