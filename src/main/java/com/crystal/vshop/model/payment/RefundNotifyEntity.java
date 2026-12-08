package com.crystal.vshop.model.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 退款异步通知对象（渠道退款回调出参，验签解密后）
 * <p>
 * 微信退款为异步终态：受理成功（PROCESSING）后由渠道回推
 * REFUND.SUCCESS / REFUND.ABNORMAL / REFUND.CLOSED 事件；
 * 商户退款单号 outRefundNo 即售后单号（售后域幂等定位键）。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundNotifyEntity {

    /** 渠道编码 */
    private String channelCode;

    /** 商户退款单号（= 售后单号，幂等定位键） */
    private String outRefundNo;

    /** 渠道退款单号 */
    private String channelRefundNo;

    /** 渠道退款状态原文（SUCCESS/CLOSED/PROCESSING/ABNORMAL） */
    private String refundStatus;

    /**
     * 终态判定：SUCCESS=true（退款到账）；ABNORMAL/CLOSED=false（退款失败，可重新申请）；
     * PROCESSING=false（仍在退款中，继续等待渠道后续通知，不属于终态）
     */
    private boolean success;

    /** 失败原因（success=false 且为终态失败时有值） */
    private String errorMessage;

}
