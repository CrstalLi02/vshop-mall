package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 售后单响应 DTO（仅退款）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TradeAftersaleResponseDTO {

    private String afterSaleNo;

    private String orderNo;

    private Integer refundAmount;

    private String reason;

    /** 售后状态编码：10申请中 20已退款 30退款失败 40已拒绝 */
    private Integer status;

    private String statusDesc;

    private String refundNo;

    private String failReason;

    private Date refundTime;

    private Date createTime;

}
