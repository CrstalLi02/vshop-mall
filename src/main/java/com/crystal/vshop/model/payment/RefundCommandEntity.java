package com.crystal.vshop.model.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 退款指令对象（渠道退款入参，对齐 ruoyi PayRefundReqDTO）
 * <p>
 * outTradeNo 为原支付商户单号（= 订单号），outRefundNo 为商户退款单号（= 售后单号，幂等键）。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundCommandEntity {

    /** 渠道编码（mock/wechat/alipay） */
    private String channelCode;

    /** 商户退款单号（幂等键，同一退款单号重复调用渠道返回同一结果） */
    private String outRefundNo;

    /** 原支付商户订单号 */
    private String outTradeNo;

    /** 退款金额（单位：分） */
    private Integer refundAmount;

    /** 退款原因 */
    private String reason;

}
