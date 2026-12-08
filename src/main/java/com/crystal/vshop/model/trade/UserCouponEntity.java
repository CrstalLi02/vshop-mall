package com.crystal.vshop.model.trade;

import com.crystal.vshop.model.trade.vo.UserCouponStatusEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 用户优惠券对象（含券面信息快照，列表展示用）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserCouponEntity {

    /** 用户券 ID */
    private Long id;

    /** 持有人 */
    private String userId;

    /** 券 ID */
    private Long couponId;

    /** 券状态 */
    private UserCouponStatusEnumVO status;

    /** 领取时间 */
    private Date receiveTime;

    /** 核销时间 */
    private Date useTime;

    /** 核销订单号 */
    private String usedOrderNo;

    // ---------- 券面信息（查询装配，落库只存 coupon_id） ----------

    private String couponName;

    /** 抵扣金额（分） */
    private Integer deductAmount;

    /** 使用门槛（分） */
    private Integer minSpend;

}
