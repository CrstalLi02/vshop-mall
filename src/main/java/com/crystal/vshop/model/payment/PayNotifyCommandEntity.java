package com.crystal.vshop.model.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 支付回调命令对象（渠道回调入口）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PayNotifyCommandEntity {

    /** 渠道编码（PaymentChannelEnumVO.code） */
    private String channelCode;

    /** 渠道回调原始报文（Mock 渠道即 mockPayNo） */
    private String payload;

    /**
     * 渠道回调 HTTP 头（验签材料；微信 V3 需 Wechatpay-Timestamp/Nonce/Signature/Serial）
     * Mock/支付宝表单回调可为 null
     */
    private Map<String, String> headers;

}
