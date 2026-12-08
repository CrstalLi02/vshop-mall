package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 下单响应（订单信息 + 预支付参数）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TradeOrderCreatedResponseDTO {

    /** 自增订单 ID */
    private Long orderId;

    /** 业务订单号 */
    private String orderNo;

    /** 应付金额（分） */
    private Integer payPrice;

    /** 支付商户单号（= 订单号） */
    private String merchantOrderId;

    /** 支付渠道编码 */
    private String channelCode;

    /** 渠道预支付参数（mock 渠道即 mockPayNo，可直接用于 /mock-pay） */
    private String prepayInfo;

    /** 渠道跳转支付链接（alipay wap.pay 收银台 URL，点击直达支付页；可空） */
    private String payUrl;

}
