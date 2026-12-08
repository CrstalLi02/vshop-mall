package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户优惠券视图对象（agent 域客服查询专用，跨域 port 出参）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCouponViewEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 券名称 */
    private String couponName;

    /** 抵扣金额（单位：分） */
    private Integer deductAmount;

    /** 使用门槛（单位：分） */
    private Integer minSpend;

    /** 使用状态描述（未使用/已使用/已过期） */
    private String statusDesc;

    /** 领取时间 */
    private Date receiveTime;

    /** 核销时间（未使用为 null） */
    private Date useTime;

    /** 核销订单号（未使用为 null） */
    private String usedOrderNo;

}
