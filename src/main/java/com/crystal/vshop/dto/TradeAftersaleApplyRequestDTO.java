package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 售后申请请求 DTO（仅退款；退款额默认整单应付额）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TradeAftersaleApplyRequestDTO {

    /** 订单号 */
    private String orderNo;

    /** 退款原因 */
    private String reason;

}
