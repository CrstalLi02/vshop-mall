package com.crystal.vshop.model.trade;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 优惠券对象（满减）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CouponEntity {

    private Long id;

    /** 券名称 */
    private String couponName;

    /** 抵扣金额（分） */
    private Integer deductAmount;

    /** 使用门槛（分，0=无门槛） */
    private Integer minSpend;

    /** 发放总量 */
    private Integer totalCount;

    /** 已发放数量 */
    private Integer issuedCount;

    /** 生效时间 */
    private Date validStart;

    /** 失效时间 */
    private Date validEnd;

    /** ENABLE 发放中 / DISABLE 停发 */
    private String status;

    /** 已核销数量（管理端统计列，非 coupon 表字段） */
    private Integer usedCount;

    /** 创建时间（管理端列表） */
    private Date createTime;

}
