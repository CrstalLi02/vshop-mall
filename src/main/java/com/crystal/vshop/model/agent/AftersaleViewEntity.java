package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 售后单视图对象（agent 域客服查询专用，跨域 port 出参）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AftersaleViewEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 售后单号 */
    private String afterSaleNo;

    /** 关联订单号 */
    private String orderNo;

    /** 售后状态描述（申请中/已退款/退款失败/已拒绝） */
    private String statusDesc;

    /** 退款金额（单位：分） */
    private Integer refundAmount;

    /** 申请原因 */
    private String reason;

    /** 失败原因（申请中为 null） */
    private String failReason;

    /** 退款时间（未退款为 null） */
    private Date refundTime;

}
