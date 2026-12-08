package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 用户优惠券 PO（user_coupon 表；列表展示联表装配券面信息）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserCouponPO {

    /** 用户券 ID */
    private Long id;

    /** 持有人 */
    private String userId;

    /** 券 ID（coupon.id） */
    private Long couponId;

    /** 0未使用 1已使用 2已过期 */
    private Integer status;

    /** 领取时间 */
    private Date receiveTime;

    /** 核销时间 */
    private Date useTime;

    /** 核销订单号（优惠快照关联） */
    private String usedOrderNo;

    // ---------- 联表券面信息 ----------

    /** 券名称 */
    private String couponName;

    /** 抵扣金额（分） */
    private Integer deductAmount;

    /** 使用门槛（分，0=无门槛） */
    private Integer minSpend;

}
