package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 订单号请求（取消/补发等按单操作）
 * <p>
 * 调试：{"orderNo":"T2026xxxx"}
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TradeOrderNoRequestDTO {

    /** 业务订单号 */
    private String orderNo;

}
