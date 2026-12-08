package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 售后单 PO（trade_aftersale 表）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TradeAftersalePO {

    /** 自增主键 */
    private Long id;

    /** 售后单号（幂等键） */
    private String afterSaleNo;

    /** 关联订单号 */
    private String orderNo;

    /** 申请用户 */
    private String userId;

    /** 退款金额（分） */
    private Integer refundAmount;

    /** 退款原因 */
    private String reason;

    /** 10申请中 20已退款 30退款失败 40已拒绝 */
    private Integer status;

    /** 渠道退款单号 */
    private String refundNo;

    /** 失败原因 */
    private String failReason;

    /** 退款完成时间 */
    private Date refundTime;

    /** 申请时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
