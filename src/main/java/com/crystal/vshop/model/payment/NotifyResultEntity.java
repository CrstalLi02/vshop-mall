package com.crystal.vshop.model.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 渠道回调解析结果对象（验签 + 报文解析产物）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NotifyResultEntity {

    /** 渠道编码 */
    private String channelCode;

    /** 商户单号 */
    private String merchantOrderId;

    /** 渠道交易号 */
    private String channelTradeNo;

    /** 渠道侧支付结果 */
    private boolean success;

}
