package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 订单状态流转日志持久化对象（trade_order_log）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeOrderLogPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 订单 ID */
    private Long orderId;

    /** 前置状态（首笔为 null） */
    private Integer fromStatus;

    /** 目标状态 */
    private Integer toStatus;

    /** 操作人（用户 ID / SYSTEM / CHANNEL:xxx） */
    private String operator;

    /** 事件描述 */
    private String event;

    /** 流转时间 */
    private Date createTime;

}
