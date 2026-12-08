package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 发货记录视图对象（agent 域客服查询专用，跨域 port 出参）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryRecordViewEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 发货类型描述（虚拟兑换码/权益开通/物流/渠道 API） */
    private String deliveryType;

    /** 发货产物内容（兑换码/权益凭证/物流单号） */
    private String deliveryContent;

    /** 状态描述（SUCCESS/FAILED） */
    private String status;

    /** 发货时间 */
    private Date deliverTime;

}
