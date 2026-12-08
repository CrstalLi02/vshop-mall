package com.crystal.vshop.model.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 退款结果对象（渠道退款出参）
 * <p>
 * success=false 时 errorMessage 携带渠道失败原因；
 * 微信退款为异步终态：受理受理（PROCESSING）时 pendingNotify=true，
 * 售后单落「退款中」，终态由退款回调（refund-notify）确认推进。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundResultEntity {

    /** 渠道编码 */
    private String channelCode;

    /** 商户退款单号（透传指令） */
    private String outRefundNo;

    /** 渠道退款单号 */
    private String channelRefundNo;

    /** 退款受理结果 */
    private boolean success;

    /** 异步终态待确认（true=已受理但终态未达，等渠道退款回调推进；false=同步终态） */
    private boolean pendingNotify;

    /** 失败原因（success=false 时有值） */
    private String errorMessage;

}
