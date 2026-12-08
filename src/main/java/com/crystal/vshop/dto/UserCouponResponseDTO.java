package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 用户优惠券响应 DTO（我的券列表，含券面信息）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserCouponResponseDTO {

    private Long userCouponId;

    private Long couponId;

    private String couponName;

    /** 抵扣金额（分） */
    private Integer deductAmount;

    /** 使用门槛（分） */
    private Integer minSpend;

    /** 状态：0未使用 1已使用 2已过期 */
    private Integer status;

    private String statusDesc;

    private Date receiveTime;

    private Date useTime;

    /** 核销订单号（优惠快照关联） */
    private String usedOrderNo;

}
