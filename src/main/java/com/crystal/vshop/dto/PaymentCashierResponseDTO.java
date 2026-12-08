package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 收银台恢复响应（待支付订单重新唤起支付面板）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PaymentCashierResponseDTO {

    /** 业务订单号（= 商户单号） */
    private String orderNo;

    /** 支付渠道编码 */
    private String channelCode;

    /** 支付单状态（payment 域：0 待支付 / 10 支付成功，注意与 trade 订单状态码不同） */
    private String status;

    /** 支付金额（分） */
    private Integer amount;

    /** 渠道预支付参数（落库值，alipay 即收款二维码串） */
    private String prepayInfo;

    /** 跳转支付链接（实时重签，仅待支付单生成；可空） */
    private String payUrl;

}
