package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 发货记录持久化对象（trade_delivery）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeDeliveryPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 订单 ID */
    private Long orderId;

    /** 发货类型 */
    private String deliveryType;

    /** 发货产物内容（兑换码/权益凭证/物流单号） */
    private String deliveryContent;

    /** 状态：SUCCESS/FAILED */
    private String status;

    /** 发货时间 */
    private Date deliverTime;

    /** 创建时间 */
    private Date createTime;

}
