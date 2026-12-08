package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 优惠券响应 DTO（可领列表 / 管理端列表）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CouponResponseDTO {

    private Long couponId;

    private String couponName;

    /** 抵扣金额（分） */
    private Integer deductAmount;

    /** 使用门槛（分，0=无门槛） */
    private Integer minSpend;

    private Integer totalCount;

    private Integer issuedCount;

    private Date validStart;

    private Date validEnd;

    /** 已核销数量（管理端统计列） */
    private Integer usedCount;

    /** ENABLE 发放中 / DISABLE 停发（管理端列表） */
    private String status;

    /** 创建时间（管理端列表） */
    private Date createTime;

}
