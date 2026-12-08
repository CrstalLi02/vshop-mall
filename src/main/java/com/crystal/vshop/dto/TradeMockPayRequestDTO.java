package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * mock 渠道支付请求（联调用）
 * <p>
 * 调试：{"mockPayNo":"MOCKPAY-T2026xxxx..."}（取下单响应的 prepayInfo）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TradeMockPayRequestDTO {

    /** mockPayNo（下单响应 prepayInfo） */
    private String mockPayNo;

}
